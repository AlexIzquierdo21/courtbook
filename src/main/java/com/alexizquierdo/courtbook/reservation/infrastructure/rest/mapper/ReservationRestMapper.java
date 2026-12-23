package com.alexizquierdo.courtbook.reservation.infrastructure.rest.mapper;

import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;
import com.alexizquierdo.courtbook.reservation.application.port.in.CreateReservationCommand;
import com.alexizquierdo.courtbook.reservation.domain.model.Reservation;
import com.alexizquierdo.courtbook.reservation.infrastructure.rest.dto.CreateReservationRequest;
import com.alexizquierdo.courtbook.reservation.infrastructure.rest.dto.ReservationResponse;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;

import java.util.UUID;

public class ReservationRestMapper {

    private ReservationRestMapper() {
    }

    public static CreateReservationCommand toCommand(UUID requesterId, CreateReservationRequest request) {
        return new CreateReservationCommand(
                UserId.of(requesterId),
                CourtId.of(request.courtId()),
                request.start()
        );
    }

    public static ReservationResponse toResponse(Reservation reservation) {
        return new ReservationResponse(
                reservation.getId().value(),
                reservation.getCourtId().value(),
                reservation.getUserId().value(),
                reservation.getSlot().start(),
                reservation.getSlot().end(),
                reservation.getPrice().amount().toPlainString(),
                reservation.getStatus().name(),
                reservation.getPenalty().amount().toPlainString(),
                reservation.getCreatedAt(),
                reservation.getCancelledAt()
        );
    }
}
