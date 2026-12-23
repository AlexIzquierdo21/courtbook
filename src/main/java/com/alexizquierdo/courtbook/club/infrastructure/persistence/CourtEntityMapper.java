package com.alexizquierdo.courtbook.club.infrastructure.persistence;

import com.alexizquierdo.courtbook.club.domain.model.Court;
import com.alexizquierdo.courtbook.club.domain.valueobject.ClubId;
import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;
import com.alexizquierdo.courtbook.club.domain.valueobject.CourtPricing;
import com.alexizquierdo.courtbook.shared.domain.Money;

import java.time.Duration;

final class CourtEntityMapper {

    private CourtEntityMapper() {
    }

    static CourtEntity toEntity(Court court) {
        return new CourtEntity(
                court.getId().value(),
                court.getClubId().value(),
                court.getName(),
                court.getSport(),
                Math.toIntExact(court.getSlotDuration().toMinutes()),
                court.getPricing().offPeak().amount(),
                court.getPricing().peak().amount(),
                court.isActive()
        );
    }

    static Court toDomain(CourtEntity entity) {
        return Court.restore(
                CourtId.of(entity.getId()),
                ClubId.of(entity.getClubId()),
                entity.getName(),
                entity.getSport(),
                Duration.ofMinutes(entity.getSlotMinutes()),
                new CourtPricing(Money.euros(entity.getOffPeakPrice()), Money.euros(entity.getPeakPrice())),
                entity.isActive()
        );
    }
}
