package com.alexizquierdo.courtbook.reservation.infrastructure.persistence;

import com.alexizquierdo.courtbook.reservation.domain.model.ReservationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

// active_marker is not mapped: MySQL computes it from the status (doc 03).
@Entity
@Table(name = "reservation")
class ReservationEntity {

    @Id
    private UUID id;

    @Column(name = "court_id", nullable = false, updatable = false)
    private UUID courtId;

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    // LOCAL_DATE_TIME sends the hour as it is. By default it goes through java.sql.Timestamp which, in a JVM in Madrid
    // time, turns the 02:00 skipped by the clock change into 03:00: the start of another slot.
    @JdbcTypeCode(SqlTypes.LOCAL_DATE_TIME)
    @Column(name = "start_at", nullable = false, updatable = false)
    private LocalDateTime startAt;

    @JdbcTypeCode(SqlTypes.LOCAL_DATE_TIME)
    @Column(name = "end_at", nullable = false, updatable = false)
    private LocalDateTime endAt;

    @Column(nullable = false, updatable = false, precision = 8, scale = 2)
    private BigDecimal price;

    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal penalty;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReservationStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

    // Carried by the domain: null = new (persist), otherwise merge checks it (two cancellations at once).
    @Version
    private Long version;

    protected ReservationEntity() {
    }

    ReservationEntity(UUID id, UUID courtId, UUID userId, LocalDateTime startAt, LocalDateTime endAt,
                      BigDecimal price, BigDecimal penalty, ReservationStatus status, LocalDateTime createdAt,
                      LocalDateTime cancelledAt, Long version) {
        this.id = id;
        this.courtId = courtId;
        this.userId = userId;
        this.startAt = startAt;
        this.endAt = endAt;
        this.price = price;
        this.penalty = penalty;
        this.status = status;
        this.createdAt = createdAt;
        this.cancelledAt = cancelledAt;
        this.version = version;
    }

    UUID getId() { return id; }
    UUID getCourtId() { return courtId; }
    UUID getUserId() { return userId; }
    LocalDateTime getStartAt() { return startAt; }
    LocalDateTime getEndAt() { return endAt; }
    BigDecimal getPrice() { return price; }
    BigDecimal getPenalty() { return penalty; }
    ReservationStatus getStatus() { return status; }
    LocalDateTime getCreatedAt() { return createdAt; }
    LocalDateTime getCancelledAt() { return cancelledAt; }
    Long getVersion() { return version; }
}
