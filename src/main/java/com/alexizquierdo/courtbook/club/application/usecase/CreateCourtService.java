package com.alexizquierdo.courtbook.club.application.usecase;

import com.alexizquierdo.courtbook.club.application.port.in.CreateCourtCommand;
import com.alexizquierdo.courtbook.club.application.port.in.CreateCourtUseCase;
import com.alexizquierdo.courtbook.club.application.port.out.ClubRepository;
import com.alexizquierdo.courtbook.club.application.port.out.CourtRepository;
import com.alexizquierdo.courtbook.club.domain.exception.ClubNotFoundException;
import com.alexizquierdo.courtbook.club.domain.model.Club;
import com.alexizquierdo.courtbook.club.domain.model.Court;
import com.alexizquierdo.courtbook.club.domain.valueobject.CourtPricing;
import com.alexizquierdo.courtbook.user.application.port.in.GetUserQuery;
import com.alexizquierdo.courtbook.user.domain.exception.AdminRequiredException;

public class CreateCourtService implements CreateCourtUseCase {

    private final GetUserQuery getUserQuery;
    private final ClubRepository clubRepository;
    private final CourtRepository courtRepository;

    public CreateCourtService(GetUserQuery getUserQuery, ClubRepository clubRepository, CourtRepository courtRepository) {
        this.getUserQuery = getUserQuery;
        this.clubRepository = clubRepository;
        this.courtRepository = courtRepository;
    }

    @Override
    public Court createCourt(CreateCourtCommand command) {
        if (!getUserQuery.getUserById(command.requesterId()).isAdmin()) {
            throw new AdminRequiredException();
        }
        Club club = clubRepository.findById(command.clubId())
                .orElseThrow(() -> new ClubNotFoundException(command.clubId()));
        return courtRepository.save(Court.create(club.getId(), command.name(), command.sport(),
                command.slotDuration(), new CourtPricing(command.offPeak(), command.peak())));
    }
}
