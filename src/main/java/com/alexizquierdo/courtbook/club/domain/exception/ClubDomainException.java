package com.alexizquierdo.courtbook.club.domain.exception;

import com.alexizquierdo.courtbook.shared.domain.DomainException;

public class ClubDomainException extends DomainException {

    public ClubDomainException(String message) {
        super("INVALID_CLUB", message);
    }
}
