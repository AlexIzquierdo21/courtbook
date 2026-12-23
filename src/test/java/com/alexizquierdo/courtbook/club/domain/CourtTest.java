package com.alexizquierdo.courtbook.club.domain;

import com.alexizquierdo.courtbook.club.domain.exception.ClubDomainException;
import com.alexizquierdo.courtbook.club.domain.model.Court;
import com.alexizquierdo.courtbook.club.domain.model.Sport;
import com.alexizquierdo.courtbook.club.domain.valueobject.ClubId;
import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;
import com.alexizquierdo.courtbook.club.domain.valueobject.CourtPricing;
import com.alexizquierdo.courtbook.shared.domain.Money;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CourtTest {

    private static final ClubId CLUB = ClubId.generate();
    private static final Duration NINETY = Duration.ofMinutes(90);
    private static final CourtPricing PRICING = new CourtPricing(
            Money.euros(new BigDecimal("18.00")), Money.euros(new BigDecimal("28.00")));

    @Test
    void createIsActiveAndTrimsTheName() {
        Court court = Court.create(CLUB, " Pista 1 ", Sport.PADEL, NINETY, PRICING);

        assertThat(court.getId()).isNotNull();
        assertThat(court.getClubId()).isEqualTo(CLUB);
        assertThat(court.getName()).isEqualTo("Pista 1");
        assertThat(court.getSport()).isEqualTo(Sport.PADEL);
        assertThat(court.getSlotDuration()).isEqualTo(NINETY);
        assertThat(court.getPricing()).isEqualTo(PRICING);
        assertThat(court.isActive()).isTrue();
    }

    @Test
    void deactivateIsIdempotent() {
        Court court = Court.create(CLUB, "Pista 1", Sport.PADEL, NINETY, PRICING);

        court.deactivate();
        court.deactivate();

        assertThat(court.isActive()).isFalse();
    }

    @Test
    void restoreKeepsTheCourtInactive() {
        assertThat(Court.restore(CourtId.generate(), CLUB, "Pista 1", Sport.TENNIS, NINETY, PRICING, false).isActive())
                .isFalse();
    }

    // Each case breaks exactly one field, so the message proves which check fired.
    static Stream<Arguments> invalidCourts() {
        return Stream.of(
                Arguments.of("Id", (ThrowingCallable) () -> Court.restore(null, CLUB, "Pista 1", Sport.PADEL, NINETY, PRICING, true)),
                Arguments.of("Club id", (ThrowingCallable) () -> Court.create(null, "Pista 1", Sport.PADEL, NINETY, PRICING)),
                Arguments.of("Name", (ThrowingCallable) () -> Court.create(CLUB, null, Sport.PADEL, NINETY, PRICING)),
                Arguments.of("Name", (ThrowingCallable) () -> Court.create(CLUB, " ", Sport.PADEL, NINETY, PRICING)),
                Arguments.of("Sport", (ThrowingCallable) () -> Court.create(CLUB, "Pista 1", null, NINETY, PRICING)),
                Arguments.of("Slot duration", (ThrowingCallable) () -> Court.create(CLUB, "Pista 1", Sport.PADEL, null, PRICING)),
                Arguments.of("Slot duration", (ThrowingCallable) () -> Court.create(CLUB, "Pista 1", Sport.PADEL, Duration.ZERO, PRICING)),
                Arguments.of("Slot duration", (ThrowingCallable) () -> Court.create(CLUB, "Pista 1", Sport.PADEL, NINETY.negated(), PRICING)),
                Arguments.of("Pricing", (ThrowingCallable) () -> Court.create(CLUB, "Pista 1", Sport.PADEL, NINETY, null))
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidCourts")
    void rejectsInvalidField(String field, ThrowingCallable build) {
        assertThatThrownBy(build)
                .isInstanceOf(ClubDomainException.class)
                .hasMessageStartingWith(field + " cannot be")
                .hasFieldOrPropertyWithValue("code", "INVALID_CLUB");
    }

    @Test
    void identityIsTheId() {
        CourtId id = CourtId.generate();

        Court court = Court.restore(id, CLUB, "Pista 1", Sport.PADEL, NINETY, PRICING, true);
        Court sameIdOtherData = Court.restore(id, CLUB, "Pista 2", Sport.TENNIS, NINETY, PRICING, false);

        assertThat(court)
                .isEqualTo(sameIdOtherData)
                .hasSameHashCodeAs(sameIdOtherData)
                .isNotEqualTo(Court.create(CLUB, "Pista 1", Sport.PADEL, NINETY, PRICING));
    }
}
