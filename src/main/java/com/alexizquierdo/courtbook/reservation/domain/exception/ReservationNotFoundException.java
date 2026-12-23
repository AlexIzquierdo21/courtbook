package com.alexizquierdo.courtbook.reservation.domain.exception;

import com.alexizquierdo.courtbook.reservation.domain.valueobject.ReservationId;
import com.alexizquierdo.courtbook.shared.domain.DomainException;

public class ReservationNotFoundException extends DomainException {

    public ReservationNotFoundException(ReservationId id) {
        super("RESERVATION_NOT_FOUND", "Reservation " + id + " not found");
    }
}
