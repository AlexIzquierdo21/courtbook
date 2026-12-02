package com.alexizquierdo.courtbook.user.domain.exception;

import com.alexizquierdo.courtbook.shared.domain.DomainException;

public class InvitationNotPendingException extends DomainException {
    public InvitationNotPendingException(String message) {
        super("INVITATION_NOT_PENDING", "Inivitation was already accepted or revoked");
    }
}
