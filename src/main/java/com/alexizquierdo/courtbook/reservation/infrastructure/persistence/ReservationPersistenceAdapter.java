package com.alexizquierdo.courtbook.reservation.infrastructure.persistence;

import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;
import com.alexizquierdo.courtbook.reservation.application.port.out.ReservationRepository;
import com.alexizquierdo.courtbook.reservation.domain.exception.SlotAlreadyBookedException;
import com.alexizquierdo.courtbook.reservation.domain.model.Reservation;
import com.alexizquierdo.courtbook.reservation.domain.model.ReservationStatus;
import com.alexizquierdo.courtbook.reservation.domain.valueobject.ReservationId;
import com.alexizquierdo.courtbook.shared.domain.ConcurrentModificationException;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class ReservationPersistenceAdapter implements ReservationRepository {

    // Name of the constraint in V5__create_reservation.sql.
    private static final String SLOT_UNIQUE_KEY = "uk_reservation_court_slot";

    private final SpringDataReservationRepository repository;

    public ReservationPersistenceAdapter(SpringDataReservationRepository repository) {
        this.repository = repository;
    }

    // Flushes so that a lost race fails here, before notifying (R8), and not at commit. Besides the unique key and the
    // @Version, a deadlock can decide it: MySQL causes some when several users book a slot that was just cancelled.
    @Override
    public Reservation save(Reservation reservation) {
        try {
            return ReservationEntityMapper.toDomain(
                    repository.saveAndFlush(ReservationEntityMapper.toEntity(reservation)));
        } catch (ConcurrencyFailureException e) {
            throw new ConcurrentModificationException();
        } catch (DataIntegrityViolationException e) {
            if (String.valueOf(e.getMostSpecificCause().getMessage()).contains(SLOT_UNIQUE_KEY)) {
                throw new SlotAlreadyBookedException(reservation.getCourtId(), reservation.getSlot().start());
            }
            throw e;
        }
    }

    @Override
    public Optional<Reservation> findById(ReservationId id) {
        return repository.findById(id.value()).map(ReservationEntityMapper::toDomain);
    }

    @Override
    public List<Reservation> findConfirmedByCourtAndDay(CourtId courtId, LocalDate day) {
        LocalDateTime from = day.atStartOfDay();
        return repository.findByCourtIdAndStatusAndStartAtGreaterThanEqualAndStartAtLessThan(
                        courtId.value(), ReservationStatus.CONFIRMED, from, from.plusDays(1))
                .stream().map(ReservationEntityMapper::toDomain).toList();
    }

    @Override
    public int countActiveByUser(UserId userId, LocalDateTime now) {
        return repository.countByUserIdAndStatusAndStartAtAfter(userId.value(), ReservationStatus.CONFIRMED, now);
    }

    @Override
    public List<Reservation> findByUser(UserId userId) {
        return repository.findByUserId(userId.value()).stream().map(ReservationEntityMapper::toDomain).toList();
    }
}
