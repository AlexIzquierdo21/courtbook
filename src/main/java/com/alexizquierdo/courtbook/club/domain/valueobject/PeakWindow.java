package com.alexizquierdo.courtbook.club.domain.valueobject;

import com.alexizquierdo.courtbook.club.domain.exception.ClubDomainException;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

public record PeakWindow(Set<DayOfWeek> days, LocalTime from, LocalTime to) {

    public PeakWindow {
        if (days == null || days.isEmpty()) {
            throw new ClubDomainException("Peak window must have at least one day");
        }
        if (from == null || to == null || !from.isBefore(to)) {
            throw new ClubDomainException("Peak window must start before it ends");
        }
        // EnumSet keeps Monday-to-Sunday order; Set.copyOf would shuffle the days on every run
        days = Collections.unmodifiableSet(EnumSet.copyOf(days));
    }

    // The end is exclusive: in an 18:00-22:00 window, 22:00 is already off-peak (R5)
    public boolean contains(LocalDateTime dateTime) {
        LocalTime time = dateTime.toLocalTime();
        return days.contains(dateTime.getDayOfWeek()) && !time.isBefore(from) && time.isBefore(to);
    }
}
