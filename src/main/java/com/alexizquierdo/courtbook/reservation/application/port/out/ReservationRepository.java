package com.alexizquierdo.courtbook.reservation.application.port.out;

import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;
import com.alexizquierdo.courtbook.reservation.domain.model.Reservation;
import com.alexizquierdo.courtbook.reservation.domain.valueobject.ReservationId;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ReservationRepository {

    Reservation save(Reservation reservation);

    Optional<Reservation> findById(ReservationId id);

    // The ones whose slot starts on that day
    List<Reservation> findConfirmedByCourtAndDay(CourtId courtId, LocalDate day);

    // Active: confirmed and not started yet (R4)
    int countActiveByUser(UserId userId, LocalDateTime now);

    List<Reservation> findByUser(UserId userId);
}
