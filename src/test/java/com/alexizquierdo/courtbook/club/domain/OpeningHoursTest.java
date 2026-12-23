package com.alexizquierdo.courtbook.club.domain;

import com.alexizquierdo.courtbook.club.domain.exception.ClubDomainException;
import com.alexizquierdo.courtbook.club.domain.valueobject.OpeningHours;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OpeningHoursTest {

    @ParameterizedTest
    @CsvSource({"23:00, 08:00", "08:00, 08:00", ", 23:00", "08:00, "})
    void rejectsHoursThatDoNotOpenBeforeTheyClose(LocalTime opens, LocalTime closes) {
        assertThatThrownBy(() -> new OpeningHours(opens, closes))
                .isInstanceOf(ClubDomainException.class)
                .hasFieldOrPropertyWithValue("code", "INVALID_CLUB");
    }
}
