package com.alexizquierdo.courtbook.user.infrastructure.persistence;

import com.alexizquierdo.courtbook.user.domain.model.InvitationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "admin_invitation")
class AdminInvitationEntity {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String email;

    // CHAR(64) in V2: without columnDefinition, ddl-auto=validate expects VARCHAR.
    @Column(name = "token_hash", nullable = false, unique = true, columnDefinition = "char(64)")
    private String tokenHash;

    @Column(name = "invited_by", nullable = false, updatable = false)
    private UUID invitedBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InvitationStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "expires_at", nullable = false, updatable = false)
    private LocalDateTime expiresAt;

    @Column(name = "accepted_at")
    private LocalDateTime acceptedAt;

    // Carried by the domain: null = new (persist), otherwise merge checks it (one-use token under concurrency).
    @Version
    private Long version;

    protected AdminInvitationEntity() {
    }

    AdminInvitationEntity(UUID id, String email, String tokenHash, UUID invitedBy, InvitationStatus status,
                          LocalDateTime createdAt, LocalDateTime expiresAt, LocalDateTime acceptedAt, Long version) {
        this.id = id;
        this.email = email;
        this.tokenHash = tokenHash;
        this.invitedBy = invitedBy;
        this.status = status;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
        this.acceptedAt = acceptedAt;
        this.version = version;
    }

    UUID getId() { return id; }
    String getEmail() { return email; }
    String getTokenHash() { return tokenHash; }
    UUID getInvitedBy() { return invitedBy; }
    InvitationStatus getStatus() { return status; }
    LocalDateTime getCreatedAt() { return createdAt; }
    LocalDateTime getExpiresAt() { return expiresAt; }
    LocalDateTime getAcceptedAt() { return acceptedAt; }
    Long getVersion() { return version; }
}
