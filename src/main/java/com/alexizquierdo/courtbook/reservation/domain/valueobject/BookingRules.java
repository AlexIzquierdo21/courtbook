package com.alexizquierdo.courtbook.reservation.domain.valueobject;

import com.alexizquierdo.courtbook.reservation.domain.exception.ReservationDomainException;

import java.time.Duration;
import java.time.LocalDate;

// Values of D4, D5 and D6. They come from the configuration, so a wrong one has to fail at startup.
public record BookingRules(int maxActiveReservations, int maxAdvanceDays,
                           Duration freeCancellationWindow, int penaltyPercentage) {

    public BookingRules {
        if (maxActiveReservations < 1) {
            throw new ReservationDomainException("Max active reservations must be at least 1");
        }
        if (maxAdvanceDays < 0) {
            throw new ReservationDomainException("Max advance days cannot be negative");
        }
        if (freeCancellationWindow == null || freeCancellationWindow.isNegative()) {
            throw new ReservationDomainException("Free cancellation window cannot be null or negative");
        }
        if (penaltyPercentage < 0 || penaltyPercentage > 100) {
            throw new ReservationDomainException("Penalty percentage must be between 0 and 100");
        }
    }

    // Counted in days, not in hours: every slot of the last day can be booked (R3)
    public boolean isTooFarInAdvance(LocalDate date, LocalDate today) {
        return date.isAfter(today.plusDays(maxAdvanceDays));
    }
}
