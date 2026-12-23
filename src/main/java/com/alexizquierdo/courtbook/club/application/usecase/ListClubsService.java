package com.alexizquierdo.courtbook.club.application.usecase;

import com.alexizquierdo.courtbook.club.application.port.in.ListClubsQuery;
import com.alexizquierdo.courtbook.club.application.port.out.ClubRepository;
import com.alexizquierdo.courtbook.club.domain.model.Club;

import java.util.List;

public class ListClubsService implements ListClubsQuery {

    private final ClubRepository clubRepository;

    public ListClubsService(ClubRepository clubRepository) {
        this.clubRepository = clubRepository;
    }

    @Override
    public List<Club> listClubs() {
        return clubRepository.findAll();
    }
}
