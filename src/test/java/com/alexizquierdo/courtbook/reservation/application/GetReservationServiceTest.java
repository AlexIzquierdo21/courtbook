package com.alexizquierdo.courtbook.reservation.application;

import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;
import com.alexizquierdo.courtbook.club.domain.valueobject.TimeSlot;
import com.alexizquierdo.courtbook.reservation.application.usecase.GetReservationService;
import com.alexizquierdo.courtbook.reservation.domain.exception.ReservationNotFoundException;
import com.alexizquierdo.courtbook.reservation.domain.model.Reservation;
import com.alexizquierdo.courtbook.reservation.domain.valueobject.ReservationId;
import com.alexizquierdo.courtbook.shared.domain.Money;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GetReservationServiceTest {

    private static final LocalDateTime START = LocalDateTime.of(2026, 11, 18, 11, 0);
    private static final UserId OWNER = UserId.generate();

    private final InMemoryReservationRepository reservations = new InMemoryReservationRepository();
    private final GetReservationService service = new GetReservationService(reservations);
    private final Reservation reservation = reservations.save(Reservation.create(CourtId.generate(), OWNER,
            new TimeSlot(START, START.plusMinutes(90)), Money.euros(new BigDecimal("18.00")), START.minusDays(1)));

    @Test
    void theOwnerGetsTheReservation() {
        assertThat(service.getReservationById(OWNER, reservation.getId())).isEqualTo(reservation);
    }

    @Test
    void anUnknownReservationAndSomeoneElsesAreBothNotFound() {
        assertThatThrownBy(() -> service.getReservationById(OWNER, ReservationId.generate()))
                .isInstanceOf(ReservationNotFoundException.class);
        assertThatThrownBy(() -> service.getReservationById(UserId.generate(), reservation.getId()))
                .isInstanceOf(ReservationNotFoundException.class)
                .hasFieldOrPropertyWithValue("code", "RESERVATION_NOT_FOUND");
    }
}
