package com.alexizquierdo.courtbook.club.domain.exception;

import com.alexizquierdo.courtbook.club.domain.valueobject.ClubId;
import com.alexizquierdo.courtbook.shared.domain.DomainException;

public class ClubNotFoundException extends DomainException {

    public ClubNotFoundException(ClubId id) {
        super("CLUB_NOT_FOUND", "Club " + id + " not found");
    }
}
