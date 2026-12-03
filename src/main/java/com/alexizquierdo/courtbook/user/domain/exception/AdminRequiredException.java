package com.alexizquierdo.courtbook.user.domain.exception;

import com.alexizquierdo.courtbook.shared.domain.DomainException;

public class AdminRequiredException extends DomainException {
    public AdminRequiredException() {
        super("ADMIN_REQUIRED", "Only an ADMIN can do this");
    }
}
