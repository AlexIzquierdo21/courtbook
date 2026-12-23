package com.alexizquierdo.courtbook.reservation.infrastructure.persistence;

import com.alexizquierdo.courtbook.TestcontainersConfiguration;
import com.alexizquierdo.courtbook.club.infrastructure.persistence.ClubPersistenceAdapter;
import com.alexizquierdo.courtbook.club.infrastructure.persistence.CourtPersistenceAdapter;
import com.alexizquierdo.courtbook.shared.domain.ConcurrentModificationException;
import com.alexizquierdo.courtbook.shared.infrastructure.config.SharedConfiguration;
import com.alexizquierdo.courtbook.user.domain.model.User;
import com.alexizquierdo.courtbook.user.domain.valueobject.Email;
import com.alexizquierdo.courtbook.user.domain.valueobject.PasswordHash;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;
import com.alexizquierdo.courtbook.user.infrastructure.persistence.UserPersistenceAdapter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

// Same @Import as ReservationPersistenceAdapterTest, so both share one context and one MySQL container.
@DataJpaTest
@Import({TestcontainersConfiguration.class, SharedConfiguration.class, UserPersistenceAdapter.class,
        ClubPersistenceAdapter.class, CourtPersistenceAdapter.class, ReservationPersistenceAdapter.class,
        BookingQuotaLockAdapter.class})
class BookingQuotaLockAdapterTest {

    @Autowired
    private BookingQuotaLockAdapter lock;

    @Autowired
    private UserPersistenceAdapter users;

    // Commits on its own, like another request. The transaction of the test is the request under test.
    private TransactionTemplate anotherRequest;
    private UserId player;

    @BeforeEach
    void storeTheUser(@Autowired PlatformTransactionManager transactionManager) {
        anotherRequest = new TransactionTemplate(transactionManager);
        anotherRequest.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        player = newUser();
    }

    private UserId newUser() {
        Email email = Email.of(UUID.randomUUID() + "@x.com");
        return anotherRequest.execute(
                status -> users.save(User.create("Ana", "López", email, new PasswordHash("hashed:user"))).getId());
    }

    private void bookInAnotherRequest(UserId user) {
        anotherRequest.executeWithoutResult(status -> lock.acquire(user));
    }

    // Both requests have read before either of them writes. The first time the row is created, later it is updated.
    @ParameterizedTest(name = "with {0} earlier bookings")
    @ValueSource(ints = {0, 1, 2})
    void failsWhenAnotherBookingOfTheUserFinishesMeanwhile(int earlierBookings) {
        for (int i = 0; i < earlierBookings; i++) {
            bookInAnotherRequest(player);
        }
        users.findById(player);
        bookInAnotherRequest(player);

        assertThatThrownBy(() -> lock.acquire(player)).isInstanceOf(ConcurrentModificationException.class);
    }

    @Test
    void bookingsOneAfterAnotherAndOfOtherUsersDoNotCollide() {
        UserId otherPlayer = newUser();
        bookInAnotherRequest(player);
        users.findById(player);
        bookInAnotherRequest(otherPlayer);

        assertThatCode(() -> lock.acquire(player)).doesNotThrowAnyException();
    }

    // Mocked: it needs several first bookings of one user at once, and the first of them to fail
    @Test
    void losingARaceInADeadlockThrowsConcurrentModification() {
        SpringDataBookingQuotaRepository deadlocked = mock();
        when(deadlocked.saveAndFlush(any())).thenThrow(new CannotAcquireLockException("Deadlock found"));

        assertThatThrownBy(() -> new BookingQuotaLockAdapter(deadlocked).acquire(player))
                .isInstanceOf(ConcurrentModificationException.class);
    }

    // An unknown user breaks the foreign key: trying again would not help
    @Test
    void anotherFailureIsNotAConcurrentModification() {
        assertThatThrownBy(() -> lock.acquire(UserId.generate())).isInstanceOf(DataIntegrityViolationException.class);
    }
}
