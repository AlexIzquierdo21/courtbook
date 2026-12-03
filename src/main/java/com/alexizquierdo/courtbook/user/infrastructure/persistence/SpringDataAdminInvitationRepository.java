package com.alexizquierdo.courtbook.user.infrastructure.persistence;

import com.alexizquierdo.courtbook.user.domain.model.InvitationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface SpringDataAdminInvitationRepository extends JpaRepository<AdminInvitationEntity, UUID> {

    Optional<AdminInvitationEntity> findByTokenHash(String tokenHash);

    Optional<AdminInvitationEntity> findByEmailAndStatus(String email, InvitationStatus status);
}
