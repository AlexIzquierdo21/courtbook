package com.alexizquierdo.courtbook.club.domain;

import com.alexizquierdo.courtbook.club.domain.exception.InvalidSlotException;
import com.alexizquierdo.courtbook.club.domain.valueobject.TimeSlot;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TimeSlotTest {

    @ParameterizedTest
    @CsvSource({
            "2026-11-17T09:30, 2026-11-17T08:00",
            "2026-11-17T08:00, 2026-11-17T08:00",
            ", 2026-11-17T08:00",
            "2026-11-17T08:00, "
    })
    void rejectsSlotsThatDoNotStartBeforeTheyEnd(LocalDateTime start, LocalDateTime end) {
        assertThatThrownBy(() -> new TimeSlot(start, end))
                .isInstanceOf(InvalidSlotException.class)
                .hasFieldOrPropertyWithValue("code", "INVALID_SLOT");
    }
}
