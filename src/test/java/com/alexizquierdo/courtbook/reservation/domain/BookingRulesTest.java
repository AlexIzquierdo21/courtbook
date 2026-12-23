package com.alexizquierdo.courtbook.reservation.domain;

import com.alexizquierdo.courtbook.reservation.domain.exception.ReservationDomainException;
import com.alexizquierdo.courtbook.reservation.domain.valueobject.BookingRules;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BookingRulesTest {

    @ParameterizedTest
    @CsvSource({
            "3, 14, PT24H, 50",
            "1, 0, PT0S, 0",
            "1, 0, PT0S, 100"
    })
    void acceptsTheDefaultsAndTheLimits(int maxActive, int maxAdvanceDays, Duration freeWindow, int percentage) {
        assertThatCode(() -> new BookingRules(maxActive, maxAdvanceDays, freeWindow, percentage))
                .doesNotThrowAnyException();
    }

    // Each case breaks exactly one value, so the message proves which check fired.
    @ParameterizedTest(name = "{0}")
    @CsvSource({
            "Max active reservations, 0, 14, PT24H, 50",
            "Max advance days, 3, -1, PT24H, 50",
            "Free cancellation window, 3, 14, PT-1S, 50",
            "Free cancellation window, 3, 14, , 50",
            "Penalty percentage, 3, 14, PT24H, -1",
            "Penalty percentage, 3, 14, PT24H, 101"
    })
    void rejectsInvalidValue(String field, int maxActive, int maxAdvanceDays, Duration freeWindow, int percentage) {
        assertThatThrownBy(() -> new BookingRules(maxActive, maxAdvanceDays, freeWindow, percentage))
                .isInstanceOf(ReservationDomainException.class)
                .hasMessageStartingWith(field)
                .hasFieldOrPropertyWithValue("code", "INVALID_RESERVATION");
    }
}
