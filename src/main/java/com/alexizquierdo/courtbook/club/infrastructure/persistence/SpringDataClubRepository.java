package com.alexizquierdo.courtbook.club.infrastructure.persistence;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SpringDataClubRepository extends JpaRepository<ClubEntity, UUID> {

    // One query with a join, instead of one more per club to load its windows.
    @EntityGraph(attributePaths = "peakWindows")
    List<ClubEntity> findAllByOrderByName();
}
