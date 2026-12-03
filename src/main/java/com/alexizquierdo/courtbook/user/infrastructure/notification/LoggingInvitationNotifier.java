package com.alexizquierdo.courtbook.user.infrastructure.notification;

import com.alexizquierdo.courtbook.user.application.port.out.InvitationNotifier;
import com.alexizquierdo.courtbook.user.domain.valueobject.Email;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;

// Fake adapter for phase 1 (doc 02): until there is real email, this log line is the only place the token appears.
public class LoggingInvitationNotifier implements InvitationNotifier {

    private static final Logger log = LoggerFactory.getLogger(LoggingInvitationNotifier.class);

    @Override
    public void adminInvited(Email email, String token, LocalDateTime expiresAt) {
        log.info("ADMIN invitation for {} (expires {}): POST /api/v1/admin/invitations/accept with token {}",
                email, expiresAt, token);
    }
}
