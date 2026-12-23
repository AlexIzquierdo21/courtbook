package com.alexizquierdo.courtbook.reservation.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.util.UUID;

@Entity
@Table(name = "booking_quota")
class BookingQuotaEntity {

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @Version
    private Long version;

    protected BookingQuotaEntity() {
    }

    BookingQuotaEntity(UUID userId) {
        this.userId = userId;
    }

    Long getVersion() { return version; }
}
