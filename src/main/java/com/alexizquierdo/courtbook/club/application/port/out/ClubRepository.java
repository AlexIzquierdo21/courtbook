package com.alexizquierdo.courtbook.club.application.port.out;

import com.alexizquierdo.courtbook.club.domain.model.Club;
import com.alexizquierdo.courtbook.club.domain.valueobject.ClubId;

import java.util.List;
import java.util.Optional;

public interface ClubRepository {

    Club save(Club club);

    Optional<Club> findById(ClubId id);

    List<Club> findAll();
}
