package com.alexizquierdo.courtbook.reservation.infrastructure.persistence;

import com.alexizquierdo.courtbook.TestcontainersConfiguration;
import com.alexizquierdo.courtbook.club.domain.model.Club;
import com.alexizquierdo.courtbook.club.domain.model.Court;
import com.alexizquierdo.courtbook.club.domain.model.Sport;
import com.alexizquierdo.courtbook.club.domain.valueobject.ClubId;
import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;
import com.alexizquierdo.courtbook.club.domain.valueobject.CourtPricing;
import com.alexizquierdo.courtbook.club.domain.valueobject.OpeningHours;
import com.alexizquierdo.courtbook.club.domain.valueobject.TimeSlot;
import com.alexizquierdo.courtbook.club.infrastructure.persistence.ClubPersistenceAdapter;
import com.alexizquierdo.courtbook.club.infrastructure.persistence.CourtPersistenceAdapter;
import com.alexizquierdo.courtbook.reservation.domain.exception.SlotAlreadyBookedException;
import com.alexizquierdo.courtbook.reservation.domain.model.Reservation;
import com.alexizquierdo.courtbook.reservation.domain.service.CancellationPolicy;
import com.alexizquierdo.courtbook.reservation.domain.valueobject.BookingRules;
import com.alexizquierdo.courtbook.reservation.domain.valueobject.ReservationId;
import com.alexizquierdo.courtbook.shared.domain.ConcurrentModificationException;
import com.alexizquierdo.courtbook.shared.domain.Money;
import com.alexizquierdo.courtbook.shared.infrastructure.config.SharedConfiguration;
import com.alexizquierdo.courtbook.user.domain.model.User;
import com.alexizquierdo.courtbook.user.domain.valueobject.Email;
import com.alexizquierdo.courtbook.user.domain.valueobject.PasswordHash;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;
import com.alexizquierdo.courtbook.user.infrastructure.persistence.UserPersistenceAdapter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

// Same @Import as BookingQuotaLockAdapterTest, so both share one context and one MySQL container.
@DataJpaTest
@Import({TestcontainersConfiguration.class, SharedConfiguration.class, UserPersistenceAdapter.class,
        ClubPersistenceAdapter.class, CourtPersistenceAdapter.class, ReservationPersistenceAdapter.class,
        BookingQuotaLockAdapter.class})
class ReservationPersistenceAdapterTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 17, 10, 0);
    private static final LocalDateTime TOMORROW = LocalDateTime.of(2026, 11, 18, 11, 0);
    private static final Money PRICE = Money.euros(new BigDecimal("18.50"));
    private static final CancellationPolicy POLICY =
            new CancellationPolicy(new BookingRules(3, 14, Duration.ofHours(24), 50));

    @Autowired
    private ReservationPersistenceAdapter adapter;

    @Autowired
    private UserPersistenceAdapter users;

    @Autowired
    private ClubPersistenceAdapter clubs;

    @Autowired
    private CourtPersistenceAdapter courts;

    @Autowired
    private TestEntityManager entityManager;

    private UserId player;
    private UserId otherPlayer;
    private CourtId court;
    private CourtId otherCourt;

    @BeforeEach
    void storeTheUsersAndTheCourts() {
        player = user("ana@x.com");
        otherPlayer = user("eva@x.com");
        ClubId club = clubs.save(Club.create("Norte", "C/ Mayor 1",
                new OpeningHours(LocalTime.of(8, 0), LocalTime.of(23, 0)), List.of())).getId();
        court = court(club, "Pista 1");
        otherCourt = court(club, "Pista 2");
    }

    private UserId user(String email) {
        return users.save(User.create("Ana", "López", Email.of(email), new PasswordHash("hashed:user"))).getId();
    }

    private CourtId court(ClubId club, String name) {
        return courts.save(Court.create(
                club, name, Sport.PADEL, Duration.ofMinutes(90), new CourtPricing(PRICE, PRICE))).getId();
    }

    private static Reservation reservation(UserId user, CourtId court, LocalDateTime start) {
        return Reservation.create(court, user, new TimeSlot(start, start.plusMinutes(90)), PRICE, NOW.minusDays(1));
    }

    private Reservation book(UserId user, CourtId court, LocalDateTime start) {
        return adapter.save(reservation(user, court, start));
    }

    private Reservation bookAndCancel(UserId user, CourtId court, LocalDateTime start) {
        Reservation reservation = book(user, court, start);
        reservation.cancel(NOW, POLICY);
        return adapter.save(reservation);
    }

    private void execute(String sql) {
        entityManager.getEntityManager().createNativeQuery(sql).executeUpdate();
    }

    // Flush and clear so the next read hits MySQL, not the persistence context cache.
    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void savesAndFindsByIdWithEveryField() {
        Reservation reservation = book(player, court, TOMORROW);
        flushAndClear();

        assertThat(adapter.findById(reservation.getId()).orElseThrow())
                .usingRecursiveComparison().isEqualTo(reservation);
        assertThat(adapter.findById(ReservationId.generate())).isEmpty();
    }

    @Test
    void savingACancellationUpdatesItsRow() {
        Reservation cancelled = bookAndCancel(player, court, NOW.plusHours(2));
        flushAndClear();

        Reservation stored = adapter.findById(cancelled.getId()).orElseThrow();

        assertThat(stored).usingRecursiveComparison().isEqualTo(cancelled);
        assertThat(stored.getPenalty()).isEqualTo(Money.euros(new BigDecimal("9.25")));
        assertThat(stored.getCancelledAt()).isEqualTo(NOW);
    }

    // R2: the last word is the unique key's, whatever the use case checked before
    @Test
    void twoConfirmedReservationsOfOneSlotCollide() {
        book(player, court, TOMORROW);
        book(otherPlayer, otherCourt, TOMORROW);
        book(otherPlayer, court, TOMORROW.plusMinutes(90));

        assertThatThrownBy(() -> book(otherPlayer, court, TOMORROW))
                .isInstanceOf(SlotAlreadyBookedException.class)
                .hasFieldOrPropertyWithValue("code", "SLOT_ALREADY_BOOKED");
    }

    // The clock skips 02:00 that night. Only a JVM in Madrid time could mix it up with 03:00 (see ReservationEntity).
    @Test
    void theHourSkippedByTheClockChangeIsStoredAsItIs() {
        LocalDateTime skipped = LocalDateTime.of(2027, 3, 28, 2, 0);
        Reservation reservation = book(player, court, skipped);
        book(otherPlayer, court, skipped.plusHours(1));
        flushAndClear();

        assertThat(adapter.findById(reservation.getId()).orElseThrow().getSlot()).isEqualTo(reservation.getSlot());
    }

    // An unknown court breaks the foreign key, which has nothing to do with the slot
    @Test
    void anotherFailureIsNotASlotAlreadyBooked() {
        assertThatThrownBy(() -> book(player, CourtId.generate(), TOMORROW))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void aSlotCanBeBookedAgainEveryTimeItIsCancelled() {
        bookAndCancel(player, court, TOMORROW);
        bookAndCancel(player, court, TOMORROW);

        Reservation last = book(otherPlayer, court, TOMORROW);

        assertThat(adapter.findConfirmedByCourtAndDay(court, TOMORROW.toLocalDate())).containsExactly(last);
    }

    // R5 (D8): the reservation holds its own price
    @Test
    void changingThePriceOfTheCourtDoesNotChangeItsReservations() {
        Reservation reservation = book(player, court, TOMORROW);
        flushAndClear();

        execute("UPDATE court SET off_peak_price = 99, peak_price = 99");

        assertThat(courts.findById(court).orElseThrow().getPricing().offPeak())
                .isEqualTo(Money.euros(new BigDecimal("99.00")));
        assertThat(adapter.findById(reservation.getId()).orElseThrow().getPrice()).isEqualTo(PRICE);
    }

    // Two cancellations at once (doc 03). The row changes under the hood, so the check relies on the UPDATE itself,
    // as in the real race, not on Hibernate's in-memory version check.
    @Test
    void savingAStaleCopyThrowsConcurrentModification() {
        ReservationId id = book(player, court, TOMORROW).getId();
        flushAndClear();
        Reservation stale = adapter.findById(id).orElseThrow();
        execute("UPDATE reservation SET version = version + 1");

        stale.cancel(NOW, POLICY);

        assertThatThrownBy(() -> adapter.save(stale)).isInstanceOf(ConcurrentModificationException.class);
    }

    // Mocked: with real bookings it only happens now and then (see ReservationPersistenceAdapter.save)
    @Test
    void losingARaceInADeadlockThrowsConcurrentModification() {
        SpringDataReservationRepository deadlocked = mock();
        when(deadlocked.saveAndFlush(any())).thenThrow(new CannotAcquireLockException("Deadlock found"));
        Reservation reservation = reservation(player, court, TOMORROW);

        assertThatThrownBy(() -> new ReservationPersistenceAdapter(deadlocked).save(reservation))
                .isInstanceOf(ConcurrentModificationException.class);
    }

    @Test
    void findsTheConfirmedOnesThatStartOnThatDay() {
        LocalDate day = TOMORROW.toLocalDate();
        book(player, court, day.minusDays(1).atTime(23, 0));
        Reservation first = book(player, court, day.atStartOfDay());
        Reservation last = book(player, court, day.atTime(23, 0));
        book(player, court, day.plusDays(1).atStartOfDay());
        book(player, otherCourt, TOMORROW);
        bookAndCancel(player, court, TOMORROW);
        flushAndClear();

        assertThat(adapter.findConfirmedByCourtAndDay(court, day)).containsExactlyInAnyOrder(first, last);
    }

    // R4: confirmed and not started; one that starts right now no longer counts
    @Test
    void countsTheActiveReservationsOfTheUser() {
        book(player, court, NOW);
        book(player, court, NOW.plusMinutes(90));
        book(player, court, TOMORROW);
        bookAndCancel(player, court, TOMORROW.plusDays(1));
        book(otherPlayer, court, TOMORROW.plusDays(2));

        assertThat(adapter.countActiveByUser(player, NOW)).isEqualTo(2);
        assertThat(adapter.countActiveByUser(player, NOW.minusSeconds(1))).isEqualTo(3);
    }

    @Test
    void findsEveryReservationOfTheUser() {
        Reservation past = book(player, court, NOW.minusDays(1));
        Reservation cancelled = bookAndCancel(player, court, TOMORROW);
        book(otherPlayer, court, TOMORROW);
        flushAndClear();

        assertThat(adapter.findByUser(player)).containsExactlyInAnyOrder(past, cancelled);
    }
}
