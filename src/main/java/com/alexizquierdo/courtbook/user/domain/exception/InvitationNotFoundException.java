package com.alexizquierdo.courtbook.user.domain.exception;

import com.alexizquierdo.courtbook.shared.domain.DomainException;

public class InvitationNotFoundException extends DomainException {
    public InvitationNotFoundException() {
        super("INVITATION_NOT_FOUND", "Invitation not found");
    }
}
