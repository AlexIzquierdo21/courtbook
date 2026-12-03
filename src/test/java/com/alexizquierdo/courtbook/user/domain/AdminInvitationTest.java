package com.alexizquierdo.courtbook.user.domain;

import com.alexizquierdo.courtbook.user.domain.exception.InvitationExpiredException;
import com.alexizquierdo.courtbook.user.domain.exception.InvitationNotPendingException;
import com.alexizquierdo.courtbook.user.domain.exception.UserDomainException;
import com.alexizquierdo.courtbook.user.domain.model.AdminInvitation;
import com.alexizquierdo.courtbook.user.domain.model.InvitationStatus;
import com.alexizquierdo.courtbook.user.domain.valueobject.Email;
import com.alexizquierdo.courtbook.user.domain.valueobject.InvitationId;
import com.alexizquierdo.courtbook.user.domain.valueobject.InvitationTokenHash;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AdminInvitationTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 20, 10, 0);
    private static final Duration TTL = Duration.ofHours(72);
    private static final LocalDateTime EXPIRY = NOW.plus(TTL);
    private static final Email EMAIL = Email.of("new.admin@x.com");
    // SHA-256 of the empty string.
    private static final InvitationTokenHash HASH =
            new InvitationTokenHash("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855");
    private static final UserId INVITER = UserId.generate();

    private static AdminInvitation pending() {
        return AdminInvitation.issue(EMAIL, HASH, INVITER, NOW, TTL);
    }

    @Test
    void issueCreatesAPendingInvitationThatExpiresAfterTheTtl() {
        AdminInvitation invitation = pending();

        assertThat(invitation.getId()).isNotNull();
        assertThat(invitation.getEmail()).isEqualTo(EMAIL);
        assertThat(invitation.getTokenHash()).isEqualTo(HASH);
        assertThat(invitation.getInvitedBy()).isEqualTo(INVITER);
        assertThat(invitation.getStatus()).isEqualTo(InvitationStatus.PENDING);
        assertThat(invitation.getCreatedAt()).isEqualTo(NOW);
        assertThat(invitation.getExpiresAt()).isEqualTo(NOW.plusHours(72));
        assertThat(invitation.getAcceptedAt()).isNull();
        assertThat(invitation.getVersion()).isNull();
    }

    @Test
    void issueGeneratesDistinctIds() {
        assertThat(pending().getId()).isNotEqualTo(pending().getId());
    }

    @Test
    void acceptAt71h59mMarksItAccepted() {
        AdminInvitation invitation = pending();
        LocalDateTime when = NOW.plusHours(71).plusMinutes(59);

        invitation.accept(when);

        assertThat(invitation.getStatus()).isEqualTo(InvitationStatus.ACCEPTED);
        assertThat(invitation.getAcceptedAt()).isEqualTo(when);
    }

    @Test
    void acceptAtExactly72hThrowsExpiredAndChangesNothing() {
        AdminInvitation invitation = pending();

        assertThatThrownBy(() -> invitation.accept(EXPIRY))
                .isInstanceOf(InvitationExpiredException.class)
                .hasFieldOrPropertyWithValue("code", "INVITATION_EXPIRED");
        assertThat(invitation.getStatus()).isEqualTo(InvitationStatus.PENDING);
        assertThat(invitation.getAcceptedAt()).isNull();
    }

    @Test
    void acceptingTwiceThrowsNotPending() {
        AdminInvitation invitation = pending();
        invitation.accept(NOW.plusHours(1));

        assertThatThrownBy(() -> invitation.accept(NOW.plusHours(2)))
                .isInstanceOf(InvitationNotPendingException.class)
                .hasFieldOrPropertyWithValue("code", "INVITATION_NOT_PENDING");
        assertThat(invitation.getAcceptedAt()).isEqualTo(NOW.plusHours(1));
    }

    @Test
    void acceptingARevokedInvitationThrowsNotPending() {
        AdminInvitation invitation = pending();
        invitation.revoke();

        assertThatThrownBy(() -> invitation.accept(NOW.plusHours(1)))
                .isInstanceOf(InvitationNotPendingException.class);
        assertThat(invitation.getStatus()).isEqualTo(InvitationStatus.REVOKED);
    }

    // Status is checked before expiry, so a used invitation keeps answering NOT_PENDING.
    @Test
    void acceptingAnAcceptedInvitationAfterExpiryStillThrowsNotPending() {
        AdminInvitation invitation = pending();
        invitation.accept(NOW.plusHours(1));

        assertThatThrownBy(() -> invitation.accept(EXPIRY.plusDays(1)))
                .isInstanceOf(InvitationNotPendingException.class);
    }

    @Test
    void revokeMarksItRevoked() {
        AdminInvitation invitation = pending();

        invitation.revoke();

        assertThat(invitation.getStatus()).isEqualTo(InvitationStatus.REVOKED);
        assertThat(invitation.getAcceptedAt()).isNull();
    }

    @Test
    void anAcceptedInvitationCannotBeRevoked() {
        AdminInvitation invitation = pending();
        invitation.accept(NOW.plusHours(1));

        assertThatThrownBy(invitation::revoke)
                .isInstanceOf(InvitationNotPendingException.class);
        assertThat(invitation.getStatus()).isEqualTo(InvitationStatus.ACCEPTED);
    }

    @Test
    void isExpiredFromExpiresAtOn() {
        AdminInvitation invitation = pending();

        assertThat(invitation.isExpired(EXPIRY.minusNanos(1))).isFalse();
        assertThat(invitation.isExpired(EXPIRY)).isTrue();
    }

    // The TTL is configurable (R9): expiry follows expiresAt, not a hard-coded 72 h.
    @Test
    void expiryFollowsTheGivenTtl() {
        AdminInvitation invitation = AdminInvitation.issue(EMAIL, HASH, INVITER, NOW, Duration.ofHours(24));
        LocalDateTime expiry = NOW.plusHours(24);

        assertThat(invitation.getExpiresAt()).isEqualTo(expiry);
        assertThat(invitation.isExpired(expiry.minusNanos(1))).isFalse();
        assertThatThrownBy(() -> invitation.accept(expiry))
                .isInstanceOf(InvitationExpiredException.class);
    }

    @Test
    void restoreKeepsEveryField() {
        InvitationId id = InvitationId.generate();
        LocalDateTime acceptedAt = NOW.plusHours(5);

        AdminInvitation invitation = AdminInvitation.restore(
                id, EMAIL, HASH, INVITER, NOW, EXPIRY, InvitationStatus.ACCEPTED, acceptedAt, 3L);

        assertThat(invitation.getId()).isEqualTo(id);
        assertThat(invitation.getEmail()).isEqualTo(EMAIL);
        assertThat(invitation.getTokenHash()).isEqualTo(HASH);
        assertThat(invitation.getInvitedBy()).isEqualTo(INVITER);
        assertThat(invitation.getCreatedAt()).isEqualTo(NOW);
        assertThat(invitation.getExpiresAt()).isEqualTo(EXPIRY);
        assertThat(invitation.getStatus()).isEqualTo(InvitationStatus.ACCEPTED);
        assertThat(invitation.getAcceptedAt()).isEqualTo(acceptedAt);
        assertThat(invitation.getVersion()).isEqualTo(3L);
    }

    // Each case breaks exactly one field, so the message proves which check fired.
    static Stream<Arguments> invalidInvitations() {
        InvitationId id = InvitationId.generate();
        return Stream.of(
                Arguments.of("Id", (ThrowingCallable) () -> AdminInvitation.restore(
                        null, EMAIL, HASH, INVITER, NOW, EXPIRY, InvitationStatus.PENDING, null, null)),
                Arguments.of("Email", (ThrowingCallable) () -> AdminInvitation.issue(null, HASH, INVITER, NOW, TTL)),
                Arguments.of("Token hash", (ThrowingCallable) () -> AdminInvitation.issue(EMAIL, null, INVITER, NOW, TTL)),
                Arguments.of("Invited by", (ThrowingCallable) () -> AdminInvitation.issue(EMAIL, HASH, null, NOW, TTL)),
                Arguments.of("Created at", (ThrowingCallable) () -> AdminInvitation.issue(EMAIL, HASH, INVITER, null, TTL)),
                Arguments.of("TTL", (ThrowingCallable) () -> AdminInvitation.issue(EMAIL, HASH, INVITER, NOW, null)),
                Arguments.of("Expires at", (ThrowingCallable) () -> AdminInvitation.issue(EMAIL, HASH, INVITER, NOW, Duration.ZERO)),
                Arguments.of("Expires at", (ThrowingCallable) () -> AdminInvitation.issue(EMAIL, HASH, INVITER, NOW, Duration.ofHours(-1))),
                Arguments.of("Expires at", (ThrowingCallable) () -> AdminInvitation.restore(
                        id, EMAIL, HASH, INVITER, NOW, null, InvitationStatus.PENDING, null, null)),
                Arguments.of("Status", (ThrowingCallable) () -> AdminInvitation.restore(
                        id, EMAIL, HASH, INVITER, NOW, EXPIRY, null, null, null)),
                Arguments.of("Now", (ThrowingCallable) () -> AdminInvitation.issue(EMAIL, HASH, INVITER, NOW, TTL).isExpired(null))
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidInvitations")
    void rejectsMissingOrInconsistentField(String field, ThrowingCallable build) {
        assertThatThrownBy(build)
                .isInstanceOf(UserDomainException.class)
                .hasMessageStartingWith(field + " ")
                .hasFieldOrPropertyWithValue("code", "INVALID_USER");
    }

    @Test
    void identityIsTheId() {
        InvitationId id = InvitationId.generate();

        AdminInvitation invitation = AdminInvitation.restore(
                id, EMAIL, HASH, INVITER, NOW, EXPIRY, InvitationStatus.PENDING, null, 0L);
        AdminInvitation sameIdOtherData = AdminInvitation.restore(
                id, Email.of("other@x.com"), HASH, UserId.generate(), NOW, EXPIRY, InvitationStatus.REVOKED, null, 1L);

        assertThat(invitation)
                .isEqualTo(sameIdOtherData)
                .hasSameHashCodeAs(sameIdOtherData)
                .isNotEqualTo(pending());
    }
}
