package com.alexizquierdo.courtbook.club.application.usecase;

import com.alexizquierdo.courtbook.club.application.port.in.ListCourtsQuery;
import com.alexizquierdo.courtbook.club.application.port.out.CourtRepository;
import com.alexizquierdo.courtbook.club.domain.model.Court;
import com.alexizquierdo.courtbook.club.domain.valueobject.ClubId;

import java.util.List;

public class ListCourtsService implements ListCourtsQuery {

    private final CourtRepository courtRepository;

    public ListCourtsService(CourtRepository courtRepository) {
        this.courtRepository = courtRepository;
    }

    @Override
    public List<Court> listCourts(ClubId clubId) {
        return courtRepository.findByClub(clubId);
    }
}
