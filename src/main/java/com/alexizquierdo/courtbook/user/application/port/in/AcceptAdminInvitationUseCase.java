package com.alexizquierdo.courtbook.user.application.port.in;

import com.alexizquierdo.courtbook.user.domain.model.User;

public interface AcceptAdminInvitationUseCase {

    User acceptInvitation(AcceptInvitationCommand command);
}
