package com.alexizquierdo.courtbook.user.infrastructure.rest.mapper;

import com.alexizquierdo.courtbook.user.application.port.in.AcceptInvitationCommand;
import com.alexizquierdo.courtbook.user.application.port.in.InviteAdminCommand;
import com.alexizquierdo.courtbook.user.domain.model.AdminInvitation;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;
import com.alexizquierdo.courtbook.user.infrastructure.rest.dto.AcceptInvitationRequest;
import com.alexizquierdo.courtbook.user.infrastructure.rest.dto.AdminInvitationResponse;
import com.alexizquierdo.courtbook.user.infrastructure.rest.dto.InviteAdminRequest;

import java.util.UUID;

public class AdminInvitationRestMapper {

    private AdminInvitationRestMapper() {
    }

    public static InviteAdminCommand toCommand(UUID requesterId, InviteAdminRequest request) {
        return new InviteAdminCommand(UserId.of(requesterId), request.email());
    }

    public static AcceptInvitationCommand toCommand(AcceptInvitationRequest request) {
        return new AcceptInvitationCommand(request.token(), request.firstName(), request.lastName(), request.password());
    }

    public static AdminInvitationResponse toResponse(AdminInvitation invitation) {
        return new AdminInvitationResponse(
                invitation.getId().value(),
                invitation.getEmail().value(),
                invitation.getStatus().name(),
                invitation.getExpiresAt()
        );
    }
}
