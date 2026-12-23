package com.alexizquierdo.courtbook.user.application;

import com.alexizquierdo.courtbook.shared.application.port.out.ClockPort;
import com.alexizquierdo.courtbook.user.application.port.in.AcceptInvitationCommand;
import com.alexizquierdo.courtbook.user.application.port.in.InviteAdminCommand;
import com.alexizquierdo.courtbook.user.application.usecase.AcceptAdminInvitationService;
import com.alexizquierdo.courtbook.user.application.usecase.InviteAdminService;
import com.alexizquierdo.courtbook.user.domain.exception.EmailAlreadyRegisteredException;
import com.alexizquierdo.courtbook.user.domain.exception.InvalidPasswordException;
import com.alexizquierdo.courtbook.user.domain.exception.InvitationExpiredException;
import com.alexizquierdo.courtbook.user.domain.exception.InvitationNotFoundException;
import com.alexizquierdo.courtbook.user.domain.exception.InvitationNotPendingException;
import com.alexizquierdo.courtbook.user.domain.model.AdminInvitation;
import com.alexizquierdo.courtbook.user.domain.model.InvitationStatus;
import com.alexizquierdo.courtbook.user.domain.model.User;
import com.alexizquierdo.courtbook.user.domain.valueobject.Email;
import com.alexizquierdo.courtbook.user.domain.valueobject.PasswordHash;
import com.alexizquierdo.courtbook.user.domain.valueobject.PlainPassword;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AcceptAdminInvitationServiceTest {

    private static final LocalDateTime INVITED_AT = LocalDateTime.of(2026, 12, 3, 10, 0);
    private static final Duration TTL = Duration.ofHours(72);
    private static final String INVITED = "new.admin@x.com";
    private static final PasswordHash HASH = new PasswordHash("hashed:existing-user");
    // Generated, not hardcoded: no password literal for secret scanners (GitGuardian) to flag.
    // "Aa1!" satisfies PlainPassword's character rules; the UUID adds length.
    private static final String PASSWORD = "Aa1!" + UUID.randomUUID();

    private LocalDateTime now = INVITED_AT;
    private final ClockPort clock = () -> now;

    private final InMemoryUserRepository users = new InMemoryUserRepository();
    private final InMemoryAdminInvitationRepository invitations = new InMemoryAdminInvitationRepository();
    private final FakeInvitationTokenGenerator tokens = new FakeInvitationTokenGenerator();
    private final SpyInvitationNotifier notifier = new SpyInvitationNotifier();
    private final FakePasswordHasher hasher = new FakePasswordHasher();
    private final InviteAdminService inviteService =
            new InviteAdminService(users, invitations, tokens, notifier, clock, TTL);
    private final AcceptAdminInvitationService service =
            new AcceptAdminInvitationService(users, invitations, tokens, hasher, clock);

    private final User admin = users.save(User.createAdmin("Root", "Admin", Email.of("root@x.com"), HASH));

    // Returns the plain token, read from the notifier as the invited person would.
    private String invite() {
        inviteService.inviteAdmin(new InviteAdminCommand(admin.getId(), INVITED));
        return notifier.lastToken();
    }

    private User accept(String token) {
        return service.acceptInvitation(new AcceptInvitationCommand(token, "Eva", "Martín", PASSWORD));
    }

    private AdminInvitation stored(String token) {
        return invitations.findByTokenHash(tokens.hash(token)).orElseThrow();
    }

    @Test
    void acceptingAValidTokenCreatesAnAdminWithTheInvitationEmail() {
        String token = invite();
        now = INVITED_AT.plusHours(1);

        User created = accept(token);

        assertThat(created.isAdmin()).isTrue();
        assertThat(created.getEmail()).isEqualTo(Email.of(INVITED));
        assertThat(created.getFirstName()).isEqualTo("Eva");
        assertThat(created.getLastName()).isEqualTo("Martín");
        assertThat(hasher.matches(new PlainPassword(PASSWORD), created.getPasswordHash())).isTrue();
        assertThat(users.findById(created.getId())).contains(created);

        AdminInvitation invitation = stored(token);
        assertThat(invitation.getStatus()).isEqualTo(InvitationStatus.ACCEPTED);
        assertThat(invitation.getAcceptedAt()).isEqualTo(now);
    }

    @Test
    void acceptingOneMinuteBeforeExpiryWorks() {
        String token = invite();
        now = INVITED_AT.plusHours(71).plusMinutes(59);

        assertThat(accept(token).isAdmin()).isTrue();
    }

    @Test
    void acceptingExactlyAtExpiryFails() {
        String token = invite();
        now = INVITED_AT.plusHours(72);

        assertThatThrownBy(() -> accept(token)).isInstanceOf(InvitationExpiredException.class);
        assertThat(users.count()).isEqualTo(1);
        assertThat(stored(token).getStatus()).isEqualTo(InvitationStatus.PENDING);
    }

    @Test
    void theSameTokenCannotBeAcceptedTwice() {
        String token = invite();
        accept(token);

        assertThatThrownBy(() -> accept(token)).isInstanceOf(InvitationNotPendingException.class);
        assertThat(users.count()).isEqualTo(2);
    }

    @Test
    void aRevokedTokenFailsAndOnlyTheNewOneWorks() {
        String revoked = invite();
        String current = invite();

        assertThatThrownBy(() -> accept(revoked)).isInstanceOf(InvitationNotPendingException.class);
        assertThat(accept(current).getEmail()).isEqualTo(Email.of(INVITED));
    }

    @Test
    void anInventedTokenIsNotFound() {
        invite();

        assertThatThrownBy(() -> accept("invented-token"))
                .isInstanceOf(InvitationNotFoundException.class)
                .hasFieldOrPropertyWithValue("code", "INVITATION_NOT_FOUND");
        assertThat(users.count()).isEqualTo(1);
    }

    // Promoting an existing PLAYER is out of scope (R9).
    @Test
    void failsWhenTheEmailWasRegisteredAsPlayerAfterTheInvitation() {
        String token = invite();
        users.save(User.create("Eva", "Martín", Email.of(INVITED), HASH));

        assertThatThrownBy(() -> accept(token)).isInstanceOf(EmailAlreadyRegisteredException.class);
        assertThat(users.findByEmail(Email.of(INVITED))).get().extracting(User::isAdmin).isEqualTo(false);
        assertThat(stored(token).getStatus()).isEqualTo(InvitationStatus.PENDING);
    }

    @Test
    void anInvalidPasswordLeavesTheInvitationPending() {
        String token = invite();

        assertThatThrownBy(() -> service.acceptInvitation(new AcceptInvitationCommand(token, "Eva", "Martín", "short")))
                .isInstanceOf(InvalidPasswordException.class);
        assertThat(users.count()).isEqualTo(1);
        assertThat(stored(token).getStatus()).isEqualTo(InvitationStatus.PENDING);
    }

    @Test
    void commandToStringHidesTheTokenAndThePassword() {
        String text = new AcceptInvitationCommand("token-1", "Eva", "Martín", PASSWORD).toString();

        assertThat(text).doesNotContain("token-1").doesNotContain(PASSWORD);
    }
}
