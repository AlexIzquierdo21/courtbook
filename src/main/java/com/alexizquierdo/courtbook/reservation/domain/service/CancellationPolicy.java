package com.alexizquierdo.courtbook.reservation.domain.service;

import com.alexizquierdo.courtbook.reservation.domain.model.Reservation;
import com.alexizquierdo.courtbook.reservation.domain.valueobject.BookingRules;
import com.alexizquierdo.courtbook.shared.domain.Money;

import java.time.Duration;
import java.time.LocalDateTime;

public record CancellationPolicy(BookingRules rules) {

    // Only how much it costs (R6). Whether it can be cancelled at all is decided by Reservation.cancel.
    public Money penaltyFor(Reservation reservation, LocalDateTime now) {
        Duration notice = Duration.between(now, reservation.getSlot().start());
        boolean late = notice.compareTo(rules.freeCancellationWindow()) < 0;
        return reservation.getPrice().percentage(late ? rules.penaltyPercentage() : 0);
    }
}
