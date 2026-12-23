package com.alexizquierdo.courtbook.reservation.domain.exception;

import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;
import com.alexizquierdo.courtbook.shared.domain.DomainException;

public class CourtInactiveException extends DomainException {

    public CourtInactiveException(CourtId id) {
        super("COURT_INACTIVE", "Court " + id + " does not accept new reservations");
    }
}
