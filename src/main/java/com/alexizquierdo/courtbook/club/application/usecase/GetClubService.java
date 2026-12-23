package com.alexizquierdo.courtbook.club.application.usecase;

import com.alexizquierdo.courtbook.club.application.port.in.GetClubQuery;
import com.alexizquierdo.courtbook.club.application.port.out.ClubRepository;
import com.alexizquierdo.courtbook.club.domain.exception.ClubNotFoundException;
import com.alexizquierdo.courtbook.club.domain.model.Club;
import com.alexizquierdo.courtbook.club.domain.valueobject.ClubId;

public class GetClubService implements GetClubQuery {

    private final ClubRepository clubRepository;

    public GetClubService(ClubRepository clubRepository) {
        this.clubRepository = clubRepository;
    }

    @Override
    public Club getClubById(ClubId clubId) {
        return clubRepository.findById(clubId)
                .orElseThrow(() -> new ClubNotFoundException(clubId));
    }
}
