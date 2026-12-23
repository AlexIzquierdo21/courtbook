package com.alexizquierdo.courtbook.reservation.domain;

import com.alexizquierdo.courtbook.club.domain.model.Club;
import com.alexizquierdo.courtbook.club.domain.model.Court;
import com.alexizquierdo.courtbook.club.domain.model.Sport;
import com.alexizquierdo.courtbook.club.domain.valueobject.CourtPricing;
import com.alexizquierdo.courtbook.club.domain.valueobject.OpeningHours;
import com.alexizquierdo.courtbook.club.domain.valueobject.PeakWindow;
import com.alexizquierdo.courtbook.club.domain.valueobject.TimeSlot;
import com.alexizquierdo.courtbook.reservation.domain.service.PricingPolicy;
import com.alexizquierdo.courtbook.shared.domain.Money;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PricingPolicyTest {

    // Default windows of D7
    private static final Club CLUB = club(List.of(
            new PeakWindow(EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), LocalTime.of(18, 0), LocalTime.of(22, 0)),
            new PeakWindow(EnumSet.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), LocalTime.of(9, 0), LocalTime.of(14, 0))));

    private static Club club(List<PeakWindow> peakWindows) {
        return Club.create("Pádel Norte", "C/ Mayor 1",
                new OpeningHours(LocalTime.of(8, 0), LocalTime.of(23, 0)), peakWindows);
    }

    private static Money price(Club club, LocalDateTime start) {
        Court court = Court.create(club.getId(), "Pista 1", Sport.TENNIS, Duration.ofMinutes(60),
                new CourtPricing(Money.euros(new BigDecimal("18.00")), Money.euros(new BigDecimal("28.00"))));
        return PricingPolicy.priceFor(court, club, new TimeSlot(start, start.plus(court.getSlotDuration())));
    }

    // R5, with 60-minute slots: the 17:00 one ends when peak time starts. 2026-11-17 is a Tuesday, 2026-11-21 a Saturday.
    @ParameterizedTest
    @CsvSource({
            "2026-11-17T18:00, 28.00",
            "2026-11-17T17:00, 18.00",
            "2026-11-17T17:30, 18.00",
            "2026-11-17T22:00, 18.00",
            "2026-11-21T09:00, 28.00",
            "2026-11-21T18:00, 18.00"
    })
    void onlyTheStartOfTheSlotDecidesThePrice(LocalDateTime start, BigDecimal expected) {
        assertThat(price(CLUB, start)).isEqualTo(Money.euros(expected));
    }

    @Test
    void aClubWithoutPeakWindowsIsAlwaysOffPeak() {
        assertThat(price(club(List.of()), LocalDateTime.of(2026, 11, 17, 18, 0)))
                .isEqualTo(Money.euros(new BigDecimal("18.00")));
    }
}
