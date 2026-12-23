package com.alexizquierdo.courtbook.club.domain;

import com.alexizquierdo.courtbook.club.domain.exception.ClubDomainException;
import com.alexizquierdo.courtbook.club.domain.valueobject.PeakWindow;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static java.time.DayOfWeek.MONDAY;
import static java.time.DayOfWeek.SUNDAY;
import static java.time.DayOfWeek.TUESDAY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// What contains() accepts is tested through Club.isPeak, with the cases of R5.
class PeakWindowTest {

    private static final LocalTime FROM = LocalTime.of(18, 0);
    private static final LocalTime TO = LocalTime.of(22, 0);

    @ParameterizedTest
    @NullAndEmptySource
    void rejectsWindowsWithoutDays(Set<DayOfWeek> days) {
        assertThatThrownBy(() -> new PeakWindow(days, FROM, TO))
                .isInstanceOf(ClubDomainException.class)
                .hasMessage("Peak window must have at least one day");
    }

    @ParameterizedTest
    @CsvSource({"22:00, 18:00", "18:00, 18:00", ", 22:00", "18:00, "})
    void rejectsWindowsThatDoNotStartBeforeTheyEnd(LocalTime from, LocalTime to) {
        assertThatThrownBy(() -> new PeakWindow(Set.of(MONDAY), from, to))
                .isInstanceOf(ClubDomainException.class)
                .hasMessage("Peak window must start before it ends");
    }

    @Test
    void copiesTheDaysInWeekOrder() {
        Set<DayOfWeek> days = new LinkedHashSet<>(List.of(SUNDAY, MONDAY));

        PeakWindow window = new PeakWindow(days, FROM, TO);
        days.add(TUESDAY);

        assertThat(window.days()).containsExactly(MONDAY, SUNDAY);
    }
}
