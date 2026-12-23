package com.alexizquierdo.courtbook.reservation.domain.exception;

import com.alexizquierdo.courtbook.shared.domain.DomainException;

public class MaxActiveReservationsException extends DomainException {

    public MaxActiveReservationsException(int maxActiveReservations) {
        super("MAX_ACTIVE_RESERVATIONS", "A user can have at most " + maxActiveReservations + " active reservations");
    }
}
