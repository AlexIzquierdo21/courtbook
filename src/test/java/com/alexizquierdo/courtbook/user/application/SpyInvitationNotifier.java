package com.alexizquierdo.courtbook.user.application;

import com.alexizquierdo.courtbook.user.application.port.out.InvitationNotifier;
import com.alexizquierdo.courtbook.user.domain.valueobject.Email;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class SpyInvitationNotifier implements InvitationNotifier {

    public record Sent(Email email, String token, LocalDateTime expiresAt) {
    }

    private final List<Sent> sent = new ArrayList<>();

    @Override
    public void adminInvited(Email email, String token, LocalDateTime expiresAt) {
        sent.add(new Sent(email, token, expiresAt));
    }

    public List<Sent> sent() {
        return sent;
    }

    public String lastToken() {
        return sent.getLast().token();
    }
}
