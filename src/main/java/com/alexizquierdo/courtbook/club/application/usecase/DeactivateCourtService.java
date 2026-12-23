package com.alexizquierdo.courtbook.club.application.usecase;

import com.alexizquierdo.courtbook.club.application.port.in.DeactivateCourtCommand;
import com.alexizquierdo.courtbook.club.application.port.in.DeactivateCourtUseCase;
import com.alexizquierdo.courtbook.club.application.port.out.CourtRepository;
import com.alexizquierdo.courtbook.club.domain.exception.CourtNotFoundException;
import com.alexizquierdo.courtbook.club.domain.model.Court;
import com.alexizquierdo.courtbook.user.application.port.in.GetUserQuery;
import com.alexizquierdo.courtbook.user.domain.exception.AdminRequiredException;

public class DeactivateCourtService implements DeactivateCourtUseCase {

    private final GetUserQuery getUserQuery;
    private final CourtRepository courtRepository;

    public DeactivateCourtService(GetUserQuery getUserQuery, CourtRepository courtRepository) {
        this.getUserQuery = getUserQuery;
        this.courtRepository = courtRepository;
    }

    @Override
    public Court deactivateCourt(DeactivateCourtCommand command) {
        if (!getUserQuery.getUserById(command.requesterId()).isAdmin()) {
            throw new AdminRequiredException();
        }
        Court court = courtRepository.findById(command.courtId())
                .orElseThrow(() -> new CourtNotFoundException(command.courtId()));
        court.deactivate();
        return courtRepository.save(court);
    }
}
