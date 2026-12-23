package com.alexizquierdo.courtbook.reservation.infrastructure.persistence;

import com.alexizquierdo.courtbook.reservation.application.port.out.BookingQuotaLock;
import com.alexizquierdo.courtbook.shared.domain.ConcurrentModificationException;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.Optional;
import java.util.UUID;

public class BookingQuotaLockAdapter implements BookingQuotaLock {

    // MySQL always calls the primary key PRIMARY, whatever its name in V5__create_reservation.sql.
    private static final String PRIMARY_KEY = "booking_quota.PRIMARY";

    private final SpringDataBookingQuotaRepository repository;

    public BookingQuotaLockAdapter(SpringDataBookingQuotaRepository repository) {
        this.repository = repository;
    }

    // Read without FOR UPDATE on purpose: MySQL counts the reservations as they were at the first read of this
    // transaction, so the version has to be just as old, or a booking made since then would go unnoticed.
    // Raised now and not at commit, so that the loser fails before notifying (R8).
    @Override
    public void acquire(UserId userId) {
        UUID id = userId.value();
        try {
            Optional<BookingQuotaEntity> quota = repository.findById(id);
            if (quota.isEmpty()) {
                repository.saveAndFlush(new BookingQuotaEntity(id));
            } else if (repository.raiseVersion(id, quota.get().getVersion()) == 0) {
                throw new ConcurrentModificationException();
            }
        } catch (ConcurrencyFailureException e) {
            throw new ConcurrentModificationException();
        } catch (DataIntegrityViolationException e) {
            if (String.valueOf(e.getMostSpecificCause().getMessage()).contains(PRIMARY_KEY)) {
                throw new ConcurrentModificationException();
            }
            throw e;
        }
    }
}
