package com.alexizquierdo.courtbook.reservation.application;

import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;
import com.alexizquierdo.courtbook.club.domain.valueobject.TimeSlot;
import com.alexizquierdo.courtbook.reservation.application.port.in.CancelReservationCommand;
import com.alexizquierdo.courtbook.reservation.application.usecase.CancelReservationService;
import com.alexizquierdo.courtbook.reservation.application.usecase.GetReservationService;
import com.alexizquierdo.courtbook.reservation.domain.exception.CancellationNotAllowedException;
import com.alexizquierdo.courtbook.reservation.domain.exception.ReservationNotFoundException;
import com.alexizquierdo.courtbook.reservation.domain.model.Reservation;
import com.alexizquierdo.courtbook.reservation.domain.model.ReservationStatus;
import com.alexizquierdo.courtbook.reservation.domain.service.CancellationPolicy;
import com.alexizquierdo.courtbook.reservation.domain.valueobject.BookingRules;
import com.alexizquierdo.courtbook.reservation.domain.valueobject.ReservationId;
import com.alexizquierdo.courtbook.shared.domain.Money;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Every limit of R6 is in ReservationTest and CancellationPolicyTest. Here: who can cancel, what is saved and R8.
class CancelReservationServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 17, 10, 0);
    private static final UserId OWNER = UserId.generate();

    private final InMemoryReservationRepository reservations = new InMemoryReservationRepository();
    private final SpyNotificationPort notifications = new SpyNotificationPort();
    private final CancelReservationService service = new CancelReservationService(
            new GetReservationService(reservations), reservations, notifications, () -> NOW,
            new CancellationPolicy(new BookingRules(3, 14, Duration.ofHours(24), 50)));

    private ReservationId startingIn(Duration notice) {
        LocalDateTime start = NOW.plus(notice);
        return reservations.save(Reservation.create(CourtId.generate(), OWNER,
                new TimeSlot(start, start.plusMinutes(90)), Money.euros(new BigDecimal("28.00")),
                NOW.minusDays(1))).getId();
    }

    private Reservation cancel(UserId user, ReservationId id) {
        return service.cancelReservation(new CancelReservationCommand(user, id));
    }

    private Reservation stored(ReservationId id) {
        return reservations.findById(id).orElseThrow();
    }

    @ParameterizedTest
    @CsvSource({"PT24H, 0.00", "PT2H, 14.00"})
    void savesTheCancellationWithItsPenaltyAndNotifiesOnce(Duration notice, BigDecimal penalty) {
        ReservationId id = startingIn(notice);

        Reservation cancelled = cancel(OWNER, id);

        assertThat(cancelled.getId()).isEqualTo(id);
        assertThat(stored(id).getStatus()).isEqualTo(ReservationStatus.CANCELLED);
        assertThat(stored(id).getPenalty()).isEqualTo(Money.euros(penalty));
        assertThat(stored(id).getCancelledAt()).isEqualTo(NOW);
        assertThat(notifications.cancelled()).containsExactly(cancelled);
    }

    // R6: the same answer for someone else's reservation and for one that does not exist
    @Test
    void onlyTheOwnerCanCancel() {
        ReservationId id = startingIn(Duration.ofHours(48));

        assertThatThrownBy(() -> cancel(UserId.generate(), id))
                .isInstanceOf(ReservationNotFoundException.class)
                .hasFieldOrPropertyWithValue("code", "RESERVATION_NOT_FOUND");
        assertThatThrownBy(() -> cancel(OWNER, ReservationId.generate()))
                .isInstanceOf(ReservationNotFoundException.class);
        assertThat(stored(id).getStatus()).isEqualTo(ReservationStatus.CONFIRMED);
        assertThat(notifications.cancelled()).isEmpty();
    }

    @Test
    void aSecondCancellationFailsAndNotifiesNothing() {
        ReservationId id = startingIn(Duration.ofHours(48));
        cancel(OWNER, id);

        assertThatThrownBy(() -> cancel(OWNER, id)).isInstanceOf(CancellationNotAllowedException.class);
        assertThat(notifications.cancelled()).hasSize(1);
    }

    @Test
    void theCancellationStaysWhenTheNotificationFails() {
        ReservationId id = startingIn(Duration.ofHours(48));
        notifications.breakDown();

        cancel(OWNER, id);

        assertThat(stored(id).getStatus()).isEqualTo(ReservationStatus.CANCELLED);
    }
}
