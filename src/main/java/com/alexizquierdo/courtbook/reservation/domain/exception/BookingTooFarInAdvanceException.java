package com.alexizquierdo.courtbook.reservation.domain.exception;

import com.alexizquierdo.courtbook.shared.domain.DomainException;

public class BookingTooFarInAdvanceException extends DomainException {

    public BookingTooFarInAdvanceException(int maxAdvanceDays) {
        super("BOOKING_TOO_FAR_IN_ADVANCE", "Courts can be booked up to " + maxAdvanceDays + " days in advance");
    }
}
