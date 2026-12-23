package com.alexizquierdo.courtbook.club.domain;

import com.alexizquierdo.courtbook.club.domain.exception.ClubDomainException;
import com.alexizquierdo.courtbook.club.domain.model.Club;
import com.alexizquierdo.courtbook.club.domain.valueobject.ClubId;
import com.alexizquierdo.courtbook.club.domain.valueobject.OpeningHours;
import com.alexizquierdo.courtbook.club.domain.valueobject.PeakWindow;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ClubTest {

    private static final OpeningHours HOURS = new OpeningHours(LocalTime.of(8, 0), LocalTime.of(23, 0));

    // Default windows of D7
    private static final PeakWindow WEEKDAY_EVENINGS = new PeakWindow(
            EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), LocalTime.of(18, 0), LocalTime.of(22, 0));
    private static final PeakWindow WEEKEND_MORNINGS = new PeakWindow(
            EnumSet.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), LocalTime.of(9, 0), LocalTime.of(14, 0));
    private static final List<PeakWindow> WINDOWS = List.of(WEEKDAY_EVENINGS, WEEKEND_MORNINGS);

    @Test
    void createKeepsEveryFieldAndTrimsTexts() {
        Club club = Club.create("  Pádel Norte ", " C/ Mayor 1 ", HOURS, WINDOWS);

        assertThat(club.getId()).isNotNull();
        assertThat(club.getName()).isEqualTo("Pádel Norte");
        assertThat(club.getAddress()).isEqualTo("C/ Mayor 1");
        assertThat(club.getOpeningHours()).isEqualTo(HOURS);
        assertThat(club.getPeakWindows()).isEqualTo(WINDOWS);
    }

    // R5: only the start of the slot counts. 2026-11-17 is a Tuesday and 2026-11-21 a Saturday.
    @ParameterizedTest
    @CsvSource({
            "2026-11-17T18:00, true",
            "2026-11-17T17:00, false",
            "2026-11-17T22:00, false",
            "2026-11-21T09:00, true",
            "2026-11-21T18:00, false"
    })
    void isPeakInsideAWindowOfThatDay(LocalDateTime start, boolean peak) {
        assertThat(Club.create("Pádel Norte", "C/ Mayor 1", HOURS, WINDOWS).isPeak(start)).isEqualTo(peak);
    }

    @Test
    void clubWithoutWindowsIsAlwaysOffPeak() {
        Club club = Club.create("Pádel Norte", "C/ Mayor 1", HOURS, List.of());

        assertThat(club.isPeak(LocalDateTime.of(2026, 11, 17, 18, 0))).isFalse();
    }

    @Test
    void laterChangesToTheListDoNotAffectTheClub() {
        List<PeakWindow> windows = new ArrayList<>(WINDOWS);

        Club club = Club.create("Pádel Norte", "C/ Mayor 1", HOURS, windows);
        windows.clear();

        assertThat(club.getPeakWindows()).isEqualTo(WINDOWS);
    }

    // Each case breaks exactly one field, so the message proves which check fired.
    static Stream<Arguments> invalidClubs() {
        return Stream.of(
                Arguments.of("Id", (ThrowingCallable) () -> Club.restore(null, "Norte", "C/ Mayor 1", HOURS, WINDOWS)),
                Arguments.of("Name", (ThrowingCallable) () -> Club.create(null, "C/ Mayor 1", HOURS, WINDOWS)),
                Arguments.of("Name", (ThrowingCallable) () -> Club.create(" ", "C/ Mayor 1", HOURS, WINDOWS)),
                Arguments.of("Address", (ThrowingCallable) () -> Club.create("Norte", null, HOURS, WINDOWS)),
                Arguments.of("Address", (ThrowingCallable) () -> Club.create("Norte", " ", HOURS, WINDOWS)),
                Arguments.of("Opening hours", (ThrowingCallable) () -> Club.create("Norte", "C/ Mayor 1", null, WINDOWS)),
                Arguments.of("Peak windows", (ThrowingCallable) () -> Club.create("Norte", "C/ Mayor 1", HOURS, null))
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidClubs")
    void rejectsMissingField(String field, ThrowingCallable build) {
        assertThatThrownBy(build)
                .isInstanceOf(ClubDomainException.class)
                .hasMessageStartingWith(field + " cannot be")
                .hasFieldOrPropertyWithValue("code", "INVALID_CLUB");
    }

    @Test
    void identityIsTheId() {
        ClubId id = ClubId.generate();

        Club club = Club.restore(id, "Norte", "C/ Mayor 1", HOURS, WINDOWS);
        Club sameIdOtherData = Club.restore(id, "Sur", "C/ Menor 2", HOURS, List.of());

        assertThat(club)
                .isEqualTo(sameIdOtherData)
                .hasSameHashCodeAs(sameIdOtherData)
                .isNotEqualTo(Club.create("Norte", "C/ Mayor 1", HOURS, WINDOWS));
    }
}
