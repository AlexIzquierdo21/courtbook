package com.alexizquierdo.courtbook.club.domain.exception;

import com.alexizquierdo.courtbook.shared.domain.DomainException;

// Not a ClubDomainException: it is a conflict (409), not an invalid-input error.
public class CourtNameAlreadyExistsException extends DomainException {

    public CourtNameAlreadyExistsException() {
        super("COURT_NAME_ALREADY_EXISTS", "The club already has a court with that name");
    }
}
