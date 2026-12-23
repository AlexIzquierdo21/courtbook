package com.alexizquierdo.courtbook.reservation.domain.service;

import com.alexizquierdo.courtbook.reservation.domain.model.Reservation;
import com.alexizquierdo.courtbook.reservation.domain.valueobject.BookingRules;
import com.alexizquierdo.courtbook.shared.domain.AppZone;
import com.alexizquierdo.courtbook.shared.domain.Money;

import java.time.Duration;
import java.time.LocalDateTime;

public record CancellationPolicy(BookingRules rules) {

    // Only how much it costs (R6). Whether it can be cancelled at all is decided by Reservation.cancel.
    public Money penaltyFor(Reservation reservation, LocalDateTime now) {
        // Real hours: local times alone are one hour off when the clocks change in between.
        // shortcut: 02:00-03:00 happens twice in October and counts as the first one, fix it if a club opens at night
        Duration notice = Duration.between(now.atZone(AppZone.ID), reservation.getSlot().start().atZone(AppZone.ID));
        boolean late = notice.compareTo(rules.freeCancellationWindow()) < 0;
        return reservation.getPrice().percentage(late ? rules.penaltyPercentage() : 0);
    }
}
