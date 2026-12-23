package com.alexizquierdo.courtbook.reservation.application.port.in;

import com.alexizquierdo.courtbook.reservation.domain.model.Reservation;
import com.alexizquierdo.courtbook.reservation.domain.valueobject.ReservationId;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;

public interface GetReservationQuery {

    Reservation getReservationById(UserId userId, ReservationId reservationId);
}
