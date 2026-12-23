package com.alexizquierdo.courtbook.club.infrastructure.persistence;

import com.alexizquierdo.courtbook.club.application.port.out.CourtRepository;
import com.alexizquierdo.courtbook.club.domain.exception.CourtNameAlreadyExistsException;
import com.alexizquierdo.courtbook.club.domain.model.Court;
import com.alexizquierdo.courtbook.club.domain.valueobject.ClubId;
import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;
import java.util.Optional;

public class CourtPersistenceAdapter implements CourtRepository {

    // Name of the constraint in V4__create_court.sql.
    private static final String NAME_UNIQUE_KEY = "uk_court_club_name";

    private final SpringDataCourtRepository repository;

    public CourtPersistenceAdapter(SpringDataCourtRepository repository) {
        this.repository = repository;
    }

    // Inserts or updates. Flushes so that a repeated name fails here, not at commit.
    @Override
    public Court save(Court court) {
        try {
            return CourtEntityMapper.toDomain(repository.saveAndFlush(CourtEntityMapper.toEntity(court)));
        } catch (DataIntegrityViolationException e) {
            if (String.valueOf(e.getMostSpecificCause().getMessage()).contains(NAME_UNIQUE_KEY)) {
                throw new CourtNameAlreadyExistsException();
            }
            throw e;
        }
    }

    @Override
    public Optional<Court> findById(CourtId id) {
        return repository.findById(id.value()).map(CourtEntityMapper::toDomain);
    }

    @Override
    public List<Court> findByClub(ClubId clubId) {
        return repository.findByClubIdOrderByName(clubId.value()).stream().map(CourtEntityMapper::toDomain).toList();
    }
}
