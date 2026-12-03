package com.alexizquierdo.courtbook.user.infrastructure.persistence;

import com.alexizquierdo.courtbook.user.domain.model.AdminInvitation;
import com.alexizquierdo.courtbook.user.domain.valueobject.Email;
import com.alexizquierdo.courtbook.user.domain.valueobject.InvitationId;
import com.alexizquierdo.courtbook.user.domain.valueobject.InvitationTokenHash;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;

final class AdminInvitationEntityMapper {

    private AdminInvitationEntityMapper() {
    }

    static AdminInvitationEntity toEntity(AdminInvitation invitation) {
        return new AdminInvitationEntity(
                invitation.getId().value(),
                invitation.getEmail().value(),
                invitation.getTokenHash().value(),
                invitation.getInvitedBy().value(),
                invitation.getStatus(),
                invitation.getCreatedAt(),
                invitation.getExpiresAt(),
                invitation.getAcceptedAt(),
                invitation.getVersion()
        );
    }

    static AdminInvitation toDomain(AdminInvitationEntity entity) {
        return AdminInvitation.restore(
                InvitationId.of(entity.getId()),
                Email.of(entity.getEmail()),
                new InvitationTokenHash(entity.getTokenHash()),
                UserId.of(entity.getInvitedBy()),
                entity.getCreatedAt(),
                entity.getExpiresAt(),
                entity.getStatus(),
                entity.getAcceptedAt(),
                entity.getVersion()
        );
    }
}
