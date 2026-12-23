package com.alexizquierdo.courtbook.club.application;

import com.alexizquierdo.courtbook.club.application.port.out.ClubRepository;
import com.alexizquierdo.courtbook.club.domain.model.Club;
import com.alexizquierdo.courtbook.club.domain.valueobject.ClubId;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryClubRepository implements ClubRepository {

    private final Map<ClubId, Club> clubs = new HashMap<>();

    @Override
    public Club save(Club club) {
        clubs.put(club.getId(), club);
        return club;
    }

    @Override
    public Optional<Club> findById(ClubId id) {
        return Optional.ofNullable(clubs.get(id));
    }

    @Override
    public List<Club> findAll() {
        return List.copyOf(clubs.values());
    }
}
