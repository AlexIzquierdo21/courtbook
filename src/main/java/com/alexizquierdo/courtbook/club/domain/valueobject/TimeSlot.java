package com.alexizquierdo.courtbook.club.domain.valueobject;

import com.alexizquierdo.courtbook.club.domain.exception.InvalidSlotException;

import java.time.LocalDateTime;

public record TimeSlot(LocalDateTime start, LocalDateTime end) {

    public TimeSlot {
        if (start == null || end == null || !start.isBefore(end)) {
            throw new InvalidSlotException("Slot must start before it ends");
        }
    }
}
