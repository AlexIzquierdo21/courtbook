package com.alexizquierdo.courtbook.club.domain.exception;

import com.alexizquierdo.courtbook.shared.domain.DomainException;

public class InvalidSlotException extends DomainException {

    public InvalidSlotException(String message) {
        super("INVALID_SLOT", message);
    }
}
