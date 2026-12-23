package com.alexizquierdo.courtbook.club.application.usecase;

import com.alexizquierdo.courtbook.club.application.port.in.CreateClubCommand;
import com.alexizquierdo.courtbook.club.application.port.in.CreateClubUseCase;
import com.alexizquierdo.courtbook.club.application.port.out.ClubRepository;
import com.alexizquierdo.courtbook.club.domain.model.Club;
import com.alexizquierdo.courtbook.user.application.port.in.GetUserQuery;
import com.alexizquierdo.courtbook.user.domain.exception.AdminRequiredException;

public class CreateClubService implements CreateClubUseCase {

    private final GetUserQuery getUserQuery;
    private final ClubRepository clubRepository;

    public CreateClubService(GetUserQuery getUserQuery, ClubRepository clubRepository) {
        this.getUserQuery = getUserQuery;
        this.clubRepository = clubRepository;
    }

    @Override
    public Club createClub(CreateClubCommand command) {
        if (!getUserQuery.getUserById(command.requesterId()).isAdmin()) {
            throw new AdminRequiredException();
        }
        return clubRepository.save(Club.create(
                command.name(), command.address(), command.openingHours(), command.peakWindows()));
    }
}
