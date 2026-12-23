package com.alexizquierdo.courtbook.club.infrastructure.persistence;

import com.alexizquierdo.courtbook.club.application.port.out.ClubRepository;
import com.alexizquierdo.courtbook.club.domain.exception.ClubNameAlreadyExistsException;
import com.alexizquierdo.courtbook.club.domain.model.Club;
import com.alexizquierdo.courtbook.club.domain.valueobject.ClubId;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;
import java.util.Optional;

public class ClubPersistenceAdapter implements ClubRepository {

    // Name of the constraint in V3__create_club_and_peak_window.sql.
    private static final String NAME_UNIQUE_KEY = "uk_club_name";

    private final SpringDataClubRepository repository;

    public ClubPersistenceAdapter(SpringDataClubRepository repository) {
        this.repository = repository;
    }

    // Flushes so that a repeated name fails here, not at commit. The unique key is the only check,
    // so two clubs created at once with the same name are covered too.
    @Override
    public Club save(Club club) {
        try {
            return ClubEntityMapper.toDomain(repository.saveAndFlush(ClubEntityMapper.toEntity(club)));
        } catch (DataIntegrityViolationException e) {
            if (String.valueOf(e.getMostSpecificCause().getMessage()).contains(NAME_UNIQUE_KEY)) {
                throw new ClubNameAlreadyExistsException();
            }
            throw e;
        }
    }

    @Override
    public Optional<Club> findById(ClubId id) {
        return repository.findById(id.value()).map(ClubEntityMapper::toDomain);
    }

    @Override
    public List<Club> findAll() {
        return repository.findAllByOrderByName().stream().map(ClubEntityMapper::toDomain).toList();
    }
}
