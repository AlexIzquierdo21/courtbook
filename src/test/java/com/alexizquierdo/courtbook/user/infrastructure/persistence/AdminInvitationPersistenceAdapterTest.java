package com.alexizquierdo.courtbook.user.infrastructure.persistence;

import com.alexizquierdo.courtbook.TestcontainersConfiguration;
import com.alexizquierdo.courtbook.shared.application.port.out.ClockPort;
import com.alexizquierdo.courtbook.shared.domain.ConcurrentModificationException;
import com.alexizquierdo.courtbook.user.domain.model.AdminInvitation;
import com.alexizquierdo.courtbook.user.domain.model.InvitationStatus;
import com.alexizquierdo.courtbook.user.domain.model.User;
import com.alexizquierdo.courtbook.user.domain.valueobject.Email;
import com.alexizquierdo.courtbook.user.domain.valueobject.InvitationTokenHash;
import com.alexizquierdo.courtbook.user.domain.valueobject.PasswordHash;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

import java.time.Duration;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@Import({TestcontainersConfiguration.class, AdminInvitationPersistenceAdapter.class, UserPersistenceAdapter.class,
        AdminInvitationPersistenceAdapterTest.FixedClock.class})
class AdminInvitationPersistenceAdapterTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 3, 10, 0, 0, 123_456_000);
    private static final Duration TTL = Duration.ofHours(72);
    private static final Email EMAIL = Email.of("new.admin@x.com");
    private static final InvitationTokenHash HASH = hash('a');

    @TestConfiguration
    static class FixedClock {
        @Bean
        ClockPort clockPort() {
            return () -> NOW;
        }
    }

    @Autowired
    private AdminInvitationPersistenceAdapter adapter;

    @Autowired
    private UserPersistenceAdapter users;

    @Autowired
    private TestEntityManager entityManager;

    private User inviter;

    private static InvitationTokenHash hash(char c) {
        return new InvitationTokenHash(String.valueOf(c).repeat(64));
    }

    @BeforeEach
    void storeTheInviter() {
        inviter = users.save(User.createAdmin("Root", "Admin", Email.of("root@x.com"),
                new PasswordHash("$2a$10$abcdefghijklmnopqrstuv")));
    }

    private AdminInvitation issue(InvitationTokenHash hash) {
        return AdminInvitation.issue(EMAIL, hash, inviter.getId(), NOW, TTL);
    }

    // Flush and clear so the next read hits MySQL, not the persistence context cache.
    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void savesAndFindsByTokenHashWithEveryField() {
        AdminInvitation invitation = issue(HASH);

        adapter.save(invitation);
        flushAndClear();

        AdminInvitation found = adapter.findByTokenHash(HASH).orElseThrow();
        assertThat(found.getId()).isEqualTo(invitation.getId());
        assertThat(found.getEmail()).isEqualTo(EMAIL);
        assertThat(found.getTokenHash()).isEqualTo(HASH);
        assertThat(found.getInvitedBy()).isEqualTo(inviter.getId());
        assertThat(found.getStatus()).isEqualTo(InvitationStatus.PENDING);
        assertThat(found.getCreatedAt()).isEqualTo(NOW);
        assertThat(found.getExpiresAt()).isEqualTo(NOW.plus(TTL));
        assertThat(found.getAcceptedAt()).isNull();
        assertThat(found.getVersion()).isZero();
        assertThat(adapter.findByTokenHash(hash('b'))).isEmpty();
    }

    @Test
    void updatesTheStatusOfAStoredInvitation() {
        adapter.save(issue(HASH));
        flushAndClear();

        AdminInvitation stored = adapter.findByTokenHash(HASH).orElseThrow();
        stored.accept(NOW.plusHours(1));
        adapter.save(stored);
        flushAndClear();

        AdminInvitation found = adapter.findByTokenHash(HASH).orElseThrow();
        assertThat(found.getStatus()).isEqualTo(InvitationStatus.ACCEPTED);
        assertThat(found.getAcceptedAt()).isEqualTo(NOW.plusHours(1));
        assertThat(found.getVersion()).isEqualTo(1);
    }

    @Test
    void findPendingByEmailIgnoresAcceptedAndRevokedOnes() {
        AdminInvitation revoked = issue(hash('b'));
        revoked.revoke();
        adapter.save(revoked);
        AdminInvitation pending = adapter.save(issue(HASH));
        flushAndClear();

        assertThat(adapter.findPendingByEmail(EMAIL)).get()
                .extracting(AdminInvitation::getId).isEqualTo(pending.getId());
        assertThat(adapter.findPendingByEmail(Email.of("other@x.com"))).isEmpty();
    }

    // Another transaction accepted it in the meantime: the row is at version 1 and this copy still says 0.
    // The native UPDATE skips the persistence context, so the save fails on UPDATE ... WHERE version = 0,
    // as in the real race, not on Hibernate's in-memory version check.
    @Test
    void savingAStaleCopyThrowsConcurrentModification() {
        adapter.save(issue(HASH));
        flushAndClear();
        AdminInvitation stale = adapter.findByTokenHash(HASH).orElseThrow();
        entityManager.getEntityManager()
                .createNativeQuery("UPDATE admin_invitation SET version = version + 1")
                .executeUpdate();

        stale.accept(NOW.plusHours(1));

        assertThatThrownBy(() -> adapter.save(stale)).isInstanceOf(ConcurrentModificationException.class);
    }

    // Two first invitations to one email at once: neither finds a PENDING one to revoke, the unique key decides.
    @Test
    void aSecondPendingInvitationForTheSameEmailThrowsConcurrentModification() {
        adapter.save(issue(HASH));

        assertThatThrownBy(() -> adapter.save(issue(hash('b'))))
                .isInstanceOf(ConcurrentModificationException.class);
    }
}
