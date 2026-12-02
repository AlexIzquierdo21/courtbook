package com.alexizquierdo.courtbook.user.domain.model;

import com.alexizquierdo.courtbook.user.domain.exception.InvitationExpiredException;
import com.alexizquierdo.courtbook.user.domain.exception.InvitationNotPendingException;
import com.alexizquierdo.courtbook.user.domain.exception.UserDomainException;
import com.alexizquierdo.courtbook.user.domain.valueobject.Email;
import com.alexizquierdo.courtbook.user.domain.valueobject.InvitationId;
import com.alexizquierdo.courtbook.user.domain.valueobject.InvitationTokenHash;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;

// Holds only the token hash: the plain token is created by the use case and goes straight to the notifier (doc 02).
public class AdminInvitation {

    private final InvitationId id;
    private final Email email;
    private final InvitationTokenHash tokenHash;
    private final UserId invitedBy;
    private final LocalDateTime createdAt;
    private final LocalDateTime expiresAt;
    private InvitationStatus status;
    private LocalDateTime acceptedAt;
    // Unused by the domain; carried so persistence can update under @Version (doc 03). null = never saved.
    private final Long version;

    private AdminInvitation(InvitationId id, Email email, InvitationTokenHash tokenHash, UserId invitedBy,
                            LocalDateTime createdAt, LocalDateTime expiresAt, InvitationStatus status,
                            LocalDateTime acceptedAt, Long version) {
        this.id = required(id, "Id");
        this.email = required(email, "Email");
        this.tokenHash = required(tokenHash, "Token hash");
        this.invitedBy = required(invitedBy, "Invited by");
        this.createdAt = required(createdAt, "Created at");
        this.expiresAt = required(expiresAt, "Expires at");
        this.status = required(status, "Status");
        this.acceptedAt = acceptedAt;
        this.version = version;
        if (!expiresAt.isAfter(createdAt)) {
            throw new UserDomainException("Expires at must be after created at");
        }
    }

    public static AdminInvitation issue(Email email, InvitationTokenHash tokenHash, UserId invitedBy,
                                        LocalDateTime now, Duration ttl) {
        required(now, "Created at");
        required(ttl, "TTL");
        return new AdminInvitation(InvitationId.generate(), email, tokenHash, invitedBy,
                now, now.plus(ttl), InvitationStatus.PENDING, null, null);
    }

    // Restores an invitation from persisted data.
    public static AdminInvitation restore(InvitationId id, Email email, InvitationTokenHash tokenHash, UserId invitedBy,
                                          LocalDateTime createdAt, LocalDateTime expiresAt, InvitationStatus status,
                                          LocalDateTime acceptedAt, Long version) {
        return new AdminInvitation(id, email, tokenHash, invitedBy, createdAt, expiresAt, status, acceptedAt, version);
    }

    // Status first: an accepted or revoked invitation answers NOT_PENDING even after its expiry.
    public void accept(LocalDateTime now) {
        requirePending();
        if (isExpired(now)) {
            throw new InvitationExpiredException();
        }
        status = InvitationStatus.ACCEPTED;
        acceptedAt = now;
    }

    // An expired PENDING invitation can still be revoked: re-inviting the same email does exactly that (D15).
    public void revoke() {
        requirePending();
        status = InvitationStatus.REVOKED;
    }

    // Expired from expiresAt on: at exactly 72 h it no longer works (R9).
    public boolean isExpired(LocalDateTime now) {
        return !required(now, "Now").isBefore(expiresAt);
    }

    public InvitationId getId() {
        return id;
    }

    public Email getEmail() {
        return email;
    }

    public InvitationTokenHash getTokenHash() {
        return tokenHash;
    }

    public UserId getInvitedBy() {
        return invitedBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public InvitationStatus getStatus() {
        return status;
    }

    public LocalDateTime getAcceptedAt() {
        return acceptedAt;
    }

    public Long getVersion() {
        return version;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AdminInvitation that)) return false;
        return id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    private void requirePending() {
        if (status != InvitationStatus.PENDING) {
            throw new InvitationNotPendingException();
        }
    }

    private static <T> T required(T value, String field) {
        if (value == null) {
            throw new UserDomainException(field + " cannot be null");
        }
        return value;
    }
}
