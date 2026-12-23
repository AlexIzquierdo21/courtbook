package com.alexizquierdo.courtbook.club.domain.exception;

import com.alexizquierdo.courtbook.shared.domain.DomainException;

// Not a ClubDomainException: it is a conflict (409), not an invalid-input error.
public class ClubNameAlreadyExistsException extends DomainException {

    public ClubNameAlreadyExistsException() {
        super("CLUB_NAME_ALREADY_EXISTS", "There is already a club with that name");
    }
}
