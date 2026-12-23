package com.alexizquierdo.courtbook.club.domain.exception;

import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;
import com.alexizquierdo.courtbook.shared.domain.DomainException;

public class CourtNotFoundException extends DomainException {

    public CourtNotFoundException(CourtId id) {
        super("COURT_NOT_FOUND", "Court " + id + " not found");
    }
}
