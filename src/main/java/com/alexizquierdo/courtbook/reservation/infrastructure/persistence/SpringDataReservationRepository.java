package com.alexizquierdo.courtbook.reservation.infrastructure.persistence;

import com.alexizquierdo.courtbook.reservation.domain.model.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface SpringDataReservationRepository extends JpaRepository<ReservationEntity, UUID> {

    List<ReservationEntity> findByCourtIdAndStatusAndStartAtGreaterThanEqualAndStartAtLessThan(
            UUID courtId, ReservationStatus status, LocalDateTime from, LocalDateTime to);

    int countByUserIdAndStatusAndStartAtAfter(UUID userId, ReservationStatus status, LocalDateTime now);

    List<ReservationEntity> findByUserId(UUID userId);
}
