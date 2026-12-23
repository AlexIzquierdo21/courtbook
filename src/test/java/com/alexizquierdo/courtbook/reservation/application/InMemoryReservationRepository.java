package com.alexizquierdo.courtbook.reservation.application;

import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;
import com.alexizquierdo.courtbook.reservation.application.port.out.ReservationRepository;
import com.alexizquierdo.courtbook.reservation.domain.model.Reservation;
import com.alexizquierdo.courtbook.reservation.domain.model.ReservationStatus;
import com.alexizquierdo.courtbook.reservation.domain.valueobject.ReservationId;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

// Stores copies, like a database: a cancel() that is never saved is not seen.
class InMemoryReservationRepository implements ReservationRepository {

    private final Map<ReservationId, Reservation> reservations = new HashMap<>();

    @Override
    public Reservation save(Reservation reservation) {
        reservations.put(reservation.getId(), copy(reservation));
        return reservation;
    }

    @Override
    public Optional<Reservation> findById(ReservationId id) {
        return Optional.ofNullable(reservations.get(id)).map(InMemoryReservationRepository::copy);
    }

    @Override
    public List<Reservation> findConfirmedByCourtAndDay(CourtId courtId, LocalDate day) {
        return find(r -> r.getCourtId().equals(courtId) && r.getStatus() == ReservationStatus.CONFIRMED
                && r.getSlot().start().toLocalDate().equals(day));
    }

    @Override
    public int countActiveByUser(UserId userId, LocalDateTime now) {
        return find(r -> r.isOwnedBy(userId) && r.isActive(now)).size();
    }

    @Override
    public List<Reservation> findByUser(UserId userId) {
        return find(r -> r.isOwnedBy(userId));
    }

    List<Reservation> findAll() {
        return find(r -> true);
    }

    private List<Reservation> find(Predicate<Reservation> condition) {
        return reservations.values().stream().filter(condition).map(InMemoryReservationRepository::copy).toList();
    }

    private static Reservation copy(Reservation r) {
        return Reservation.restore(r.getId(), r.getCourtId(), r.getUserId(), r.getSlot(), r.getPrice(), r.getStatus(),
                r.getPenalty(), r.getCreatedAt(), r.getCancelledAt(), r.getVersion());
    }
}
