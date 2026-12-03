package com.alexizquierdo.courtbook.user.application.port.in;

import com.alexizquierdo.courtbook.user.domain.model.AdminInvitation;

public interface InviteAdminUseCase {

    AdminInvitation inviteAdmin(InviteAdminCommand command);
}
