package com.alexizquierdo.courtbook.club.application;

import com.alexizquierdo.courtbook.club.application.port.out.CourtRepository;
import com.alexizquierdo.courtbook.club.domain.model.Court;
import com.alexizquierdo.courtbook.club.domain.valueobject.ClubId;
import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// Stores copies, like a database: a deactivate() that is never saved is not seen.
public class InMemoryCourtRepository implements CourtRepository {

    private final Map<CourtId, Court> courts = new HashMap<>();

    @Override
    public Court save(Court court) {
        courts.put(court.getId(), copy(court));
        return court;
    }

    @Override
    public Optional<Court> findById(CourtId id) {
        return Optional.ofNullable(courts.get(id)).map(InMemoryCourtRepository::copy);
    }

    @Override
    public List<Court> findByClub(ClubId clubId) {
        return courts.values().stream()
                .filter(court -> court.getClubId().equals(clubId))
                .map(InMemoryCourtRepository::copy)
                .toList();
    }

    private static Court copy(Court c) {
        return Court.restore(c.getId(), c.getClubId(), c.getName(), c.getSport(),
                c.getSlotDuration(), c.getPricing(), c.isActive());
    }
}
