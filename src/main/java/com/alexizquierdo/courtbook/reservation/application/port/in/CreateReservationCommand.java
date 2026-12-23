package com.alexizquierdo.courtbook.reservation.application.port.in;

import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;

import java.time.LocalDateTime;

public record CreateReservationCommand(UserId userId, CourtId courtId, LocalDateTime start) {
}
