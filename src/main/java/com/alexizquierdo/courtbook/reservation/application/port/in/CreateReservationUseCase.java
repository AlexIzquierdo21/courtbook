package com.alexizquierdo.courtbook.reservation.application.port.in;

import com.alexizquierdo.courtbook.reservation.domain.model.Reservation;

public interface CreateReservationUseCase {

    Reservation createReservation(CreateReservationCommand command);
}
