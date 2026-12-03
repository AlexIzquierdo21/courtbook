package com.alexizquierdo.courtbook.user.application.port.out;

import com.alexizquierdo.courtbook.user.domain.valueobject.Email;

import java.time.LocalDateTime;

public interface InvitationNotifier {

    void adminInvited(Email email, String token, LocalDateTime expiresAt);
}
