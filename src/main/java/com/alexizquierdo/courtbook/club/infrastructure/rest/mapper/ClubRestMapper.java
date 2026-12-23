package com.alexizquierdo.courtbook.club.infrastructure.rest.mapper;

import com.alexizquierdo.courtbook.club.application.port.in.CreateClubCommand;
import com.alexizquierdo.courtbook.club.domain.model.Club;
import com.alexizquierdo.courtbook.club.domain.valueobject.OpeningHours;
import com.alexizquierdo.courtbook.club.domain.valueobject.PeakWindow;
import com.alexizquierdo.courtbook.club.infrastructure.rest.dto.ClubResponse;
import com.alexizquierdo.courtbook.club.infrastructure.rest.dto.CreateClubRequest;
import com.alexizquierdo.courtbook.club.infrastructure.rest.dto.PeakWindowDto;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;

import java.util.UUID;

public class ClubRestMapper {

    private ClubRestMapper() {
    }

    public static CreateClubCommand toCommand(UUID requesterId, CreateClubRequest request) {
        return new CreateClubCommand(
                UserId.of(requesterId),
                request.name(),
                request.address(),
                new OpeningHours(request.opensAt(), request.closesAt()),
                request.peakWindows().stream()
                        .map(window -> new PeakWindow(window.days(), window.from(), window.to()))
                        .toList()
        );
    }

    public static ClubResponse toResponse(Club club) {
        return new ClubResponse(
                club.getId().value(),
                club.getName(),
                club.getAddress(),
                club.getOpeningHours().opens(),
                club.getOpeningHours().closes(),
                club.getPeakWindows().stream()
                        .map(window -> new PeakWindowDto(window.days(), window.from(), window.to()))
                        .toList()
        );
    }
}
