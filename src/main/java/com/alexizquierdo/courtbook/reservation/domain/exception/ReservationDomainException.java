package com.alexizquierdo.courtbook.reservation.domain.exception;

import com.alexizquierdo.courtbook.shared.domain.DomainException;

public class ReservationDomainException extends DomainException {

    public ReservationDomainException(String message) {
        super("INVALID_RESERVATION", message);
    }
}
