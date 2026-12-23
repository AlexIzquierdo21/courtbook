package com.alexizquierdo.courtbook.club.application.port.out;

import com.alexizquierdo.courtbook.club.domain.model.Court;
import com.alexizquierdo.courtbook.club.domain.valueobject.ClubId;
import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;

import java.util.List;
import java.util.Optional;

public interface CourtRepository {

    Court save(Court court);

    Optional<Court> findById(CourtId id);

    List<Court> findByClub(ClubId clubId);
}
