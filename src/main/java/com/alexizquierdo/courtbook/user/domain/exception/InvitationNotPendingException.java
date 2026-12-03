package com.alexizquierdo.courtbook.user.domain.exception;

import com.alexizquierdo.courtbook.shared.domain.DomainException;

public class InvitationNotPendingException extends DomainException {
    public InvitationNotPendingException() {
        super("INVITATION_NOT_PENDING", "Invitation was already accepted or revoked");
    }
}
