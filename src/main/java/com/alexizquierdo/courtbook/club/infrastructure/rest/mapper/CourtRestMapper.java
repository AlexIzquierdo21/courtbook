package com.alexizquierdo.courtbook.club.infrastructure.rest.mapper;

import com.alexizquierdo.courtbook.club.application.port.in.CreateCourtCommand;
import com.alexizquierdo.courtbook.club.domain.model.Court;
import com.alexizquierdo.courtbook.club.domain.valueobject.ClubId;
import com.alexizquierdo.courtbook.club.infrastructure.rest.dto.CourtResponse;
import com.alexizquierdo.courtbook.club.infrastructure.rest.dto.CreateCourtRequest;
import com.alexizquierdo.courtbook.shared.domain.Money;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;

import java.time.Duration;
import java.util.UUID;

public class CourtRestMapper {

    private CourtRestMapper() {
    }

    public static CreateCourtCommand toCommand(UUID requesterId, UUID clubId, CreateCourtRequest request) {
        return new CreateCourtCommand(
                UserId.of(requesterId),
                ClubId.of(clubId),
                request.name(),
                request.sport(),
                Duration.ofMinutes(request.slotMinutes()),
                Money.euros(request.offPeakPrice()),
                Money.euros(request.peakPrice())
        );
    }

    public static CourtResponse toResponse(Court court) {
        return new CourtResponse(
                court.getId().value(),
                court.getClubId().value(),
                court.getName(),
                court.getSport().name(),
                court.getSlotDuration().toMinutes(),
                court.getPricing().offPeak().amount().toPlainString(),
                court.getPricing().peak().amount().toPlainString(),
                court.isActive()
        );
    }
}
