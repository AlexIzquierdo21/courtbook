package com.alexizquierdo.courtbook.reservation.domain.model;

import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;
import com.alexizquierdo.courtbook.club.domain.valueobject.TimeSlot;
import com.alexizquierdo.courtbook.reservation.domain.exception.CancellationNotAllowedException;
import com.alexizquierdo.courtbook.reservation.domain.exception.ReservationDomainException;
import com.alexizquierdo.courtbook.reservation.domain.service.CancellationPolicy;
import com.alexizquierdo.courtbook.reservation.domain.valueobject.ReservationId;
import com.alexizquierdo.courtbook.shared.domain.Money;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

// Holds its own price: changing the prices of the court does not change existing reservations (D8).
public class Reservation {

    private final ReservationId id;
    private final CourtId courtId;
    private final UserId userId;
    private final TimeSlot slot;
    private final Money price;
    private final LocalDateTime createdAt;
    private ReservationStatus status;
    private Money penalty;
    private LocalDateTime cancelledAt;
    // Unused by the domain; carried so persistence can update under @Version (doc 03). null = never saved.
    private final Long version;

    private Reservation(ReservationId id, CourtId courtId, UserId userId, TimeSlot slot, Money price,
                        ReservationStatus status, Money penalty, LocalDateTime createdAt,
                        LocalDateTime cancelledAt, Long version) {
        this.id = required(id, "Id");
        this.courtId = required(courtId, "Court id");
        this.userId = required(userId, "User id");
        this.slot = required(slot, "Slot");
        this.price = required(price, "Price");
        this.status = required(status, "Status");
        this.penalty = required(penalty, "Penalty");
        this.createdAt = required(createdAt, "Created at");
        this.cancelledAt = cancelledAt;
        this.version = version;
    }

    public static Reservation create(CourtId courtId, UserId userId, TimeSlot slot, Money price, LocalDateTime now) {
        return new Reservation(ReservationId.generate(), courtId, userId, slot, price,
                ReservationStatus.CONFIRMED, Money.euros(BigDecimal.ZERO), now, null, null);
    }

    // Restores a reservation from persisted data
    public static Reservation restore(ReservationId id, CourtId courtId, UserId userId, TimeSlot slot, Money price,
                                      ReservationStatus status, Money penalty, LocalDateTime createdAt,
                                      LocalDateTime cancelledAt, Long version) {
        return new Reservation(id, courtId, userId, slot, price, status, penalty, createdAt, cancelledAt, version);
    }

    // Only an active reservation can be cancelled: not twice, and not once it has started (R6)
    public void cancel(LocalDateTime now, CancellationPolicy policy) {
        if (!isActive(now)) {
            throw new CancellationNotAllowedException();
        }
        penalty = policy.penaltyFor(this, now);
        status = ReservationStatus.CANCELLED;
        cancelledAt = now;
    }

    // At exactly the start time it is no longer active (R4)
    public boolean isActive(LocalDateTime now) {
        return status == ReservationStatus.CONFIRMED && slot.start().isAfter(now);
    }

    public boolean isOwnedBy(UserId user) {
        return userId.equals(user);
    }

    public ReservationId getId() {
        return id;
    }

    public CourtId getCourtId() {
        return courtId;
    }

    public UserId getUserId() {
        return userId;
    }

    public TimeSlot getSlot() {
        return slot;
    }

    public Money getPrice() {
        return price;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public Money getPenalty() {
        return penalty;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getCancelledAt() {
        return cancelledAt;
    }

    public Long getVersion() {
        return version;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Reservation that)) return false;
        return id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    private static <T> T required(T value, String field) {
        if (value == null) {
            throw new ReservationDomainException(field + " cannot be null");
        }
        return value;
    }
}
