package com.alexizquierdo.courtbook.reservation.domain;

import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;
import com.alexizquierdo.courtbook.club.domain.valueobject.TimeSlot;
import com.alexizquierdo.courtbook.reservation.domain.exception.CancellationNotAllowedException;
import com.alexizquierdo.courtbook.reservation.domain.exception.ReservationDomainException;
import com.alexizquierdo.courtbook.reservation.domain.model.Reservation;
import com.alexizquierdo.courtbook.reservation.domain.model.ReservationStatus;
import com.alexizquierdo.courtbook.reservation.domain.service.CancellationPolicy;
import com.alexizquierdo.courtbook.reservation.domain.valueobject.BookingRules;
import com.alexizquierdo.courtbook.reservation.domain.valueobject.ReservationId;
import com.alexizquierdo.courtbook.shared.domain.Money;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.stream.Stream;

import static com.alexizquierdo.courtbook.reservation.domain.model.ReservationStatus.CANCELLED;
import static com.alexizquierdo.courtbook.reservation.domain.model.ReservationStatus.CONFIRMED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// How much the penalty is belongs to CancellationPolicyTest. Here: when it can be cancelled and what it keeps.
class ReservationTest {

    private static final ReservationId ID = ReservationId.generate();
    private static final CourtId COURT = CourtId.generate();
    private static final UserId USER = UserId.generate();
    private static final LocalDateTime START = LocalDateTime.of(2026, 11, 17, 18, 0);
    private static final TimeSlot SLOT = new TimeSlot(START, START.plusMinutes(90));
    private static final LocalDateTime CREATED = START.minusDays(5);
    private static final Money PRICE = Money.euros(new BigDecimal("28.00"));
    private static final Money ZERO = Money.euros(BigDecimal.ZERO);
    private static final Money HALF = Money.euros(new BigDecimal("14.00"));
    // Values of D4, D5 and D6
    private static final CancellationPolicy POLICY =
            new CancellationPolicy(new BookingRules(3, 14, Duration.ofHours(24), 50));

    private static Reservation confirmed() {
        return Reservation.create(COURT, USER, SLOT, PRICE, CREATED);
    }

    @Test
    void createIsConfirmedAndHasNoPenalty() {
        Reservation reservation = confirmed();

        assertThat(reservation.getId()).isNotNull();
        assertThat(reservation.getCourtId()).isEqualTo(COURT);
        assertThat(reservation.getUserId()).isEqualTo(USER);
        assertThat(reservation.getSlot()).isEqualTo(SLOT);
        assertThat(reservation.getPrice()).isEqualTo(PRICE);
        assertThat(reservation.getStatus()).isEqualTo(CONFIRMED);
        assertThat(reservation.getPenalty()).isEqualTo(ZERO);
        assertThat(reservation.getCreatedAt()).isEqualTo(CREATED);
        assertThat(reservation.getCancelledAt()).isNull();
        assertThat(reservation.getVersion()).isNull();
    }

    @Test
    void restoreKeepsEveryField() {
        LocalDateTime cancelledAt = START.minusHours(2);

        Reservation reservation = Reservation.restore(
                ID, COURT, USER, SLOT, PRICE, CANCELLED, HALF, CREATED, cancelledAt, 3L);

        assertThat(reservation.getId()).isEqualTo(ID);
        assertThat(reservation.getCourtId()).isEqualTo(COURT);
        assertThat(reservation.getUserId()).isEqualTo(USER);
        assertThat(reservation.getSlot()).isEqualTo(SLOT);
        assertThat(reservation.getPrice()).isEqualTo(PRICE);
        assertThat(reservation.getStatus()).isEqualTo(CANCELLED);
        assertThat(reservation.getPenalty()).isEqualTo(HALF);
        assertThat(reservation.getCreatedAt()).isEqualTo(CREATED);
        assertThat(reservation.getCancelledAt()).isEqualTo(cancelledAt);
        assertThat(reservation.getVersion()).isEqualTo(3L);
    }

    // R4. A negative notice means that the slot has already started.
    @ParameterizedTest
    @CsvSource({"PT1M, true", "PT0S, false", "PT-10M, false"})
    void isActiveUntilTheSlotStarts(Duration notice, boolean active) {
        assertThat(confirmed().isActive(START.minus(notice))).isEqualTo(active);
    }

    @Test
    void cancelKeepsThePenaltyAndTheMoment() {
        Reservation reservation = confirmed();
        LocalDateTime when = START.minusMinutes(1);

        reservation.cancel(when, POLICY);

        assertThat(reservation.getStatus()).isEqualTo(CANCELLED);
        assertThat(reservation.getPenalty()).isEqualTo(HALF);
        assertThat(reservation.getCancelledAt()).isEqualTo(when);
        assertThat(reservation.isActive(when)).isFalse();
    }

    // R6: at the start time, or later, it is too late
    @ParameterizedTest
    @ValueSource(strings = {"PT0S", "PT-10M"})
    void cannotBeCancelledOnceTheSlotHasStarted(Duration notice) {
        Reservation reservation = confirmed();

        assertThatThrownBy(() -> reservation.cancel(START.minus(notice), POLICY))
                .isInstanceOf(CancellationNotAllowedException.class)
                .hasFieldOrPropertyWithValue("code", "CANCELLATION_NOT_ALLOWED");
        assertThat(reservation.getStatus()).isEqualTo(CONFIRMED);
        assertThat(reservation.getPenalty()).isEqualTo(ZERO);
        assertThat(reservation.getCancelledAt()).isNull();
    }

    // Cancelled for free first: a second, late attempt must not add a penalty
    @Test
    void cancellingTwiceIsNotAllowedAndKeepsTheFirstCancellation() {
        Reservation reservation = confirmed();
        LocalDateTime inTime = START.minusHours(24);
        reservation.cancel(inTime, POLICY);

        assertThatThrownBy(() -> reservation.cancel(START.minusHours(1), POLICY))
                .isInstanceOf(CancellationNotAllowedException.class);
        assertThat(reservation.getPenalty()).isEqualTo(ZERO);
        assertThat(reservation.getCancelledAt()).isEqualTo(inTime);
    }

    @Test
    void isOwnedOnlyByTheUserWhoBookedIt() {
        assertThat(confirmed().isOwnedBy(USER)).isTrue();
        assertThat(confirmed().isOwnedBy(UserId.generate())).isFalse();
    }

    // Each case leaves out exactly one field, so the message proves which check fired.
    static Stream<Arguments> missingFields() {
        return Stream.of(
                missing("Id", null, COURT, USER, SLOT, PRICE, CONFIRMED, ZERO, CREATED),
                missing("Court id", ID, null, USER, SLOT, PRICE, CONFIRMED, ZERO, CREATED),
                missing("User id", ID, COURT, null, SLOT, PRICE, CONFIRMED, ZERO, CREATED),
                missing("Slot", ID, COURT, USER, null, PRICE, CONFIRMED, ZERO, CREATED),
                missing("Price", ID, COURT, USER, SLOT, null, CONFIRMED, ZERO, CREATED),
                missing("Status", ID, COURT, USER, SLOT, PRICE, null, ZERO, CREATED),
                missing("Penalty", ID, COURT, USER, SLOT, PRICE, CONFIRMED, null, CREATED),
                missing("Created at", ID, COURT, USER, SLOT, PRICE, CONFIRMED, ZERO, null)
        );
    }

    private static Arguments missing(String field, ReservationId id, CourtId court, UserId user, TimeSlot slot,
                                     Money price, ReservationStatus status, Money penalty, LocalDateTime createdAt) {
        ThrowingCallable restore = () -> Reservation.restore(
                id, court, user, slot, price, status, penalty, createdAt, null, 0L);
        return Arguments.of(field, restore);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("missingFields")
    void rejectsMissingField(String field, ThrowingCallable restore) {
        assertThatThrownBy(restore)
                .isInstanceOf(ReservationDomainException.class)
                .hasMessage(field + " cannot be null")
                .hasFieldOrPropertyWithValue("code", "INVALID_RESERVATION");
    }

    @Test
    void identityIsTheId() {
        Reservation reservation = Reservation.restore(
                ID, COURT, USER, SLOT, PRICE, CONFIRMED, ZERO, CREATED, null, 0L);
        Reservation sameIdOtherData = Reservation.restore(
                ID, COURT, USER, SLOT, PRICE, CANCELLED, HALF, CREATED, START.minusHours(2), 1L);

        assertThat(reservation)
                .isEqualTo(sameIdOtherData)
                .hasSameHashCodeAs(sameIdOtherData)
                .isNotEqualTo(confirmed());
    }
}
