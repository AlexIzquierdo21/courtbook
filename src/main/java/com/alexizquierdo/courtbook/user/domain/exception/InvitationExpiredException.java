package com.alexizquierdo.courtbook.user.domain.exception;

import com.alexizquierdo.courtbook.shared.domain.DomainException;

public class InvitationExpiredException extends DomainException {
    public InvitationExpiredException() {
        super("INVITATION_EXPIRED", "Invitation has expired");
    }
}
