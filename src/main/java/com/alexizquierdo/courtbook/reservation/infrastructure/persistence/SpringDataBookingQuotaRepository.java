package com.alexizquierdo.courtbook.reservation.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.UUID;

public interface SpringDataBookingQuotaRepository extends JpaRepository<BookingQuotaEntity, UUID> {

    // Returns 0 if another transaction has raised it since it was read
    @Modifying
    @Query("""
            UPDATE BookingQuotaEntity q SET q.version = q.version + 1
            WHERE q.userId = :userId AND q.version = :version""")
    int raiseVersion(UUID userId, Long version);
}
