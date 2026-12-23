package com.alexizquierdo.courtbook.reservation.application.port.in;

import com.alexizquierdo.courtbook.reservation.domain.valueobject.ReservationId;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;

public record CancelReservationCommand(UserId userId, ReservationId reservationId) {
}
