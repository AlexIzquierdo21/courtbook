package com.alexizquierdo.courtbook.reservation.infrastructure.persistence;

import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;
import com.alexizquierdo.courtbook.club.domain.valueobject.TimeSlot;
import com.alexizquierdo.courtbook.reservation.domain.model.Reservation;
import com.alexizquierdo.courtbook.reservation.domain.valueobject.ReservationId;
import com.alexizquierdo.courtbook.shared.domain.Money;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;

final class ReservationEntityMapper {

    private ReservationEntityMapper() {
    }

    static ReservationEntity toEntity(Reservation reservation) {
        return new ReservationEntity(
                reservation.getId().value(),
                reservation.getCourtId().value(),
                reservation.getUserId().value(),
                reservation.getSlot().start(),
                reservation.getSlot().end(),
                reservation.getPrice().amount(),
                reservation.getPenalty().amount(),
                reservation.getStatus(),
                reservation.getCreatedAt(),
                reservation.getCancelledAt(),
                reservation.getVersion()
        );
    }

    static Reservation toDomain(ReservationEntity entity) {
        return Reservation.restore(
                ReservationId.of(entity.getId()),
                CourtId.of(entity.getCourtId()),
                UserId.of(entity.getUserId()),
                new TimeSlot(entity.getStartAt(), entity.getEndAt()),
                Money.euros(entity.getPrice()),
                entity.getStatus(),
                Money.euros(entity.getPenalty()),
                entity.getCreatedAt(),
                entity.getCancelledAt(),
                entity.getVersion()
        );
    }
}
