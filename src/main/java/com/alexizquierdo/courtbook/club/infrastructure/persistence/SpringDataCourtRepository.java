package com.alexizquierdo.courtbook.club.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SpringDataCourtRepository extends JpaRepository<CourtEntity, UUID> {

    List<CourtEntity> findByClubIdOrderByName(UUID clubId);
}
