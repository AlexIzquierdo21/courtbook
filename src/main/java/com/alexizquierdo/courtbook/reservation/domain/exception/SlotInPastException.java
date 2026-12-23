package com.alexizquierdo.courtbook.reservation.domain.exception;

import com.alexizquierdo.courtbook.shared.domain.DomainException;

public class SlotInPastException extends DomainException {

    public SlotInPastException() {
        super("SLOT_IN_PAST", "The slot has already started");
    }
}
