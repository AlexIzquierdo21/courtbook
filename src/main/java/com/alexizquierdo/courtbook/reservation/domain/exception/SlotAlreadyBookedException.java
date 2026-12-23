package com.alexizquierdo.courtbook.reservation.domain.exception;

import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;
import com.alexizquierdo.courtbook.shared.domain.DomainException;

import java.time.LocalDateTime;

public class SlotAlreadyBookedException extends DomainException {

    public SlotAlreadyBookedException(CourtId courtId, LocalDateTime start) {
        super("SLOT_ALREADY_BOOKED", "Court " + courtId + " is already booked at " + start);
    }
}
