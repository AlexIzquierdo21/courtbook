package com.alexizquierdo.courtbook.club.domain;

import com.alexizquierdo.courtbook.club.domain.service.SlotCalendar;
import com.alexizquierdo.courtbook.club.domain.valueobject.OpeningHours;
import com.alexizquierdo.courtbook.club.domain.valueobject.TimeSlot;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;

// R1 of doc 05
class SlotCalendarTest {

    private static final LocalDate DATE = LocalDate.of(2026, 11, 17);

    @Test
    void padelCourtFrom8To23HasTenSlots() {
        assertThat(calendar("08:00", "23:00", 90).slotsOn(DATE)).containsExactly(
                slot("08:00", "09:30"), slot("09:30", "11:00"), slot("11:00", "12:30"), slot("12:30", "14:00"),
                slot("14:00", "15:30"), slot("15:30", "17:00"), slot("17:00", "18:30"), slot("18:30", "20:00"),
                slot("20:00", "21:30"), slot("21:30", "23:00"));
    }

    @Test
    void tennisCourtInTheSameClubHasFifteenSlots() {
        assertThat(calendar("08:00", "23:00", 60).slotsOn(DATE)).hasSize(15);
    }

    @Test
    void leftoverMinutesDoNotGenerateAPartialSlot() {
        assertThat(calendar("08:00", "22:00", 90).slotsOn(DATE))
                .hasSize(9)
                .last().isEqualTo(slot("20:00", "21:30"));
    }

    @Test
    void slotsNeverCrossMidnight() {
        assertThat(calendar("08:00", "23:59", 60).slotsOn(DATE))
                .hasSize(15)
                .last().isEqualTo(slot("22:00", "23:00"));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({
            "first slot at opening time,       08:00, 09:30, true",
            "last slot ends at closing time,   21:30, 23:00, true",
            "not aligned,                      08:15, 09:45, false",
            "before opening time,              06:30, 08:00, false",
            "aligned but with another length,  08:00, 09:00, false"
    })
    void validatesSlotsOfAPadelCourtFrom8To23(String scenario, String start, String end, boolean valid) {
        assertThat(calendar("08:00", "23:00", 90).isValidSlot(slot(start, end))).isEqualTo(valid);
    }

    @Test
    void slotEndingOneMinuteAfterClosingIsInvalid() {
        assertThat(calendar("08:00", "22:59", 90).isValidSlot(slot("21:30", "23:00"))).isFalse();
    }

    private static SlotCalendar calendar(String opens, String closes, int slotMinutes) {
        return new SlotCalendar(new OpeningHours(LocalTime.parse(opens), LocalTime.parse(closes)),
                Duration.ofMinutes(slotMinutes));
    }

    private static TimeSlot slot(String start, String end) {
        return new TimeSlot(DATE.atTime(LocalTime.parse(start)), DATE.atTime(LocalTime.parse(end)));
    }
}
