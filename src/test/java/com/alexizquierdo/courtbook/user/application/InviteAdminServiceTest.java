package com.alexizquierdo.courtbook.user.application;

import com.alexizquierdo.courtbook.shared.application.port.out.ClockPort;
import com.alexizquierdo.courtbook.user.application.port.in.InviteAdminCommand;
import com.alexizquierdo.courtbook.user.application.usecase.InviteAdminService;
import com.alexizquierdo.courtbook.user.domain.exception.AdminRequiredException;
import com.alexizquierdo.courtbook.user.domain.exception.EmailAlreadyRegisteredException;
import com.alexizquierdo.courtbook.user.domain.exception.UserNotFoundException;
import com.alexizquierdo.courtbook.user.domain.model.AdminInvitation;
import com.alexizquierdo.courtbook.user.domain.model.InvitationStatus;
import com.alexizquierdo.courtbook.user.domain.model.User;
import com.alexizquierdo.courtbook.user.domain.valueobject.Email;
import com.alexizquierdo.courtbook.user.domain.valueobject.PasswordHash;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

class InviteAdminServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 3, 10, 0);
    private static final Duration TTL = Duration.ofHours(72);
    private static final String INVITED = "new.admin@x.com";
    private static final PasswordHash HASH = new PasswordHash("hashed:existing-user");

    private final InMemoryUserRepository users = new InMemoryUserRepository();
    private final InMemoryAdminInvitationRepository invitations = new InMemoryAdminInvitationRepository();
    private final FakeInvitationTokenGenerator tokens = new FakeInvitationTokenGenerator();
    private final SpyInvitationNotifier notifier = new SpyInvitationNotifier();
    private final ClockPort clock = () -> NOW;
    private final InviteAdminService service =
            new InviteAdminService(users, invitations, tokens, notifier, clock, TTL);

    private final User admin = users.save(User.createAdmin("Root", "Admin", Email.of("root@x.com"), HASH));

    private AdminInvitation invite(UserId requester, String email) {
        return service.inviteAdmin(new InviteAdminCommand(requester, email));
    }

    @Test
    void createsAPendingInvitationThatExpiresAfterTheTtl() {
        AdminInvitation invitation = invite(admin.getId(), INVITED);

        assertThat(invitation.getStatus()).isEqualTo(InvitationStatus.PENDING);
        assertThat(invitation.getEmail()).isEqualTo(Email.of(INVITED));
        assertThat(invitation.getInvitedBy()).isEqualTo(admin.getId());
        assertThat(invitation.getCreatedAt()).isEqualTo(NOW);
        assertThat(invitation.getExpiresAt()).isEqualTo(NOW.plusHours(72));
    }

    @Test
    void notifiesThePlainTokenOnceAndStoresOnlyItsHash() {
        invite(admin.getId(), INVITED);

        assertThat(notifier.sent()).singleElement().satisfies(sent -> {
            assertThat(sent.email()).isEqualTo(Email.of(INVITED));
            assertThat(sent.expiresAt()).isEqualTo(NOW.plusHours(72));
            assertThat(invitations.findAll()).singleElement().satisfies(stored -> {
                assertThat(stored.getTokenHash()).isEqualTo(tokens.hash(sent.token()));
                assertThat(stored.getTokenHash().value()).doesNotContain(sent.token());
            });
        });
    }

    @Test
    void aPlayerCannotInvite() {
        User player = users.save(User.create("Ana", "López", Email.of("ana@x.com"), HASH));

        assertThatThrownBy(() -> invite(player.getId(), INVITED))
                .isInstanceOf(AdminRequiredException.class);
        assertThat(invitations.findAll()).isEmpty();
        assertThat(notifier.sent()).isEmpty();
    }

    // The role is checked first: a PLAYER must not learn which emails are registered.
    @Test
    void aPlayerGetsAdminRequiredEvenForARegisteredEmail() {
        User player = users.save(User.create("Ana", "López", Email.of("ana@x.com"), HASH));

        assertThatThrownBy(() -> invite(player.getId(), "root@x.com"))
                .isInstanceOf(AdminRequiredException.class);
    }

    @Test
    void anUnknownRequesterIsNotFound() {
        assertThatThrownBy(() -> invite(UserId.generate(), INVITED))
                .isInstanceOf(UserNotFoundException.class);
        assertThat(notifier.sent()).isEmpty();
    }

    @Test
    void cannotInviteAnAlreadyRegisteredEmailEvenWithDifferentCase() {
        users.save(User.create("Ana", "López", Email.of("ana@x.com"), HASH));

        assertThatThrownBy(() -> invite(admin.getId(), "ANA@X.com"))
                .isInstanceOf(EmailAlreadyRegisteredException.class);
        assertThat(invitations.findAll()).isEmpty();
        assertThat(notifier.sent()).isEmpty();
    }

    @Test
    void invitingTheSameEmailAgainRevokesThePendingOne() {
        AdminInvitation first = invite(admin.getId(), INVITED);
        AdminInvitation second = invite(admin.getId(), INVITED.toUpperCase());

        assertThat(invitations.findAll())
                .extracting(AdminInvitation::getId, AdminInvitation::getStatus)
                .containsExactlyInAnyOrder(
                        tuple(first.getId(), InvitationStatus.REVOKED),
                        tuple(second.getId(), InvitationStatus.PENDING));
        assertThat(notifier.sent()).extracting(SpyInvitationNotifier.Sent::token).doesNotHaveDuplicates();
    }
}
