package com.alexizquierdo.courtbook.reservation.application.usecase;

import com.alexizquierdo.courtbook.reservation.application.port.in.GetReservationQuery;
import com.alexizquierdo.courtbook.reservation.application.port.out.ReservationRepository;
import com.alexizquierdo.courtbook.reservation.domain.exception.ReservationNotFoundException;
import com.alexizquierdo.courtbook.reservation.domain.model.Reservation;
import com.alexizquierdo.courtbook.reservation.domain.valueobject.ReservationId;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;

public class GetReservationService implements GetReservationQuery {

    private final ReservationRepository reservationRepository;

    public GetReservationService(ReservationRepository reservationRepository) {
        this.reservationRepository = reservationRepository;
    }

    // Someone else's reservation gets the same answer as an unknown one, so nobody learns that it exists (doc 02)
    @Override
    public Reservation getReservationById(UserId userId, ReservationId reservationId) {
        return reservationRepository.findById(reservationId)
                .filter(reservation -> reservation.isOwnedBy(userId))
                .orElseThrow(() -> new ReservationNotFoundException(reservationId));
    }
}
