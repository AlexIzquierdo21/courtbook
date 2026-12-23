package com.alexizquierdo.courtbook.reservation.application.port.in;

import com.alexizquierdo.courtbook.reservation.domain.model.Reservation;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;

import java.util.List;

public interface ListUserReservationsQuery {

    List<Reservation> listUserReservations(UserId userId, ReservationFilter filter);
}
