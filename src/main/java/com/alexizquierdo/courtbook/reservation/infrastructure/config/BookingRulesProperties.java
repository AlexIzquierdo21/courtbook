package com.alexizquierdo.courtbook.reservation.infrastructure.config;

import com.alexizquierdo.courtbook.reservation.domain.valueobject.BookingRules;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

// Integer and not int: a missing key would be read as 0, and late cancellations would be free.
// BookingRules checks the ranges. Either way, a wrong configuration stops the startup.
@Validated
@ConfigurationProperties("courtbook.booking-rules")
public record BookingRulesProperties(
        @NotNull Integer maxActiveReservations,
        @NotNull Integer maxAdvanceDays,
        @NotNull Duration freeCancellationWindow,
        @NotNull Integer penaltyPercentage) {

    BookingRules bookingRules() {
        return new BookingRules(maxActiveReservations, maxAdvanceDays, freeCancellationWindow, penaltyPercentage);
    }
}
