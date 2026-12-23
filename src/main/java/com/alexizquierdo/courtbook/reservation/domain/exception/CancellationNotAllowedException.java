package com.alexizquierdo.courtbook.reservation.domain.exception;

import com.alexizquierdo.courtbook.shared.domain.DomainException;

public class CancellationNotAllowedException extends DomainException {

    public CancellationNotAllowedException() {
        super("CANCELLATION_NOT_ALLOWED", "Reservation was already cancelled or has already started");
    }
}
