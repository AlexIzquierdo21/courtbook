package com.alexizquierdo.courtbook.club.domain.service;

import com.alexizquierdo.courtbook.club.domain.valueobject.OpeningHours;
import com.alexizquierdo.courtbook.club.domain.valueobject.TimeSlot;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Stream;

public record SlotCalendar(OpeningHours openingHours, Duration slotDuration) {

    // LocalDateTime on purpose: LocalTime wraps around at midnight and could never get past closing time
    public List<TimeSlot> slotsOn(LocalDate date) {
        LocalDateTime closes = date.atTime(openingHours.closes());
        return Stream.iterate(slotFrom(date.atTime(openingHours.opens())),
                        slot -> !slot.end().isAfter(closes),
                        slot -> slotFrom(slot.end()))
                .toList();
    }

    // Aligned, with the exact duration and within opening hours (R1): one of the generated slots
    public boolean isValidSlot(TimeSlot slot) {
        return slotsOn(slot.start().toLocalDate()).contains(slot);
    }

    private TimeSlot slotFrom(LocalDateTime start) {
        return new TimeSlot(start, start.plus(slotDuration));
    }
}
