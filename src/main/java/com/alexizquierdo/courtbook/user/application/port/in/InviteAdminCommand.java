package com.alexizquierdo.courtbook.user.application.port.in;

import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;

public record InviteAdminCommand(UserId requesterId, String email) {

}
