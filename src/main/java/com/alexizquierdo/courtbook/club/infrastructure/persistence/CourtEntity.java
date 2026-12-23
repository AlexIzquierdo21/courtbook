package com.alexizquierdo.courtbook.club.infrastructure.persistence;

import com.alexizquierdo.courtbook.club.domain.model.Sport;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "court")
class CourtEntity {

    @Id
    private UUID id;

    @Column(name = "club_id", nullable = false, updatable = false)
    private UUID clubId;

    @Column(nullable = false, length = 50)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Sport sport;

    @Column(name = "slot_minutes", nullable = false)
    private int slotMinutes;

    @Column(name = "off_peak_price", nullable = false, precision = 8, scale = 2)
    private BigDecimal offPeakPrice;

    @Column(name = "peak_price", nullable = false, precision = 8, scale = 2)
    private BigDecimal peakPrice;

    @Column(nullable = false)
    private boolean active;

    protected CourtEntity() {
    }

    CourtEntity(UUID id, UUID clubId, String name, Sport sport, int slotMinutes,
                BigDecimal offPeakPrice, BigDecimal peakPrice, boolean active) {
        this.id = id;
        this.clubId = clubId;
        this.name = name;
        this.sport = sport;
        this.slotMinutes = slotMinutes;
        this.offPeakPrice = offPeakPrice;
        this.peakPrice = peakPrice;
        this.active = active;
    }

    UUID getId() { return id; }
    UUID getClubId() { return clubId; }
    String getName() { return name; }
    Sport getSport() { return sport; }
    int getSlotMinutes() { return slotMinutes; }
    BigDecimal getOffPeakPrice() { return offPeakPrice; }
    BigDecimal getPeakPrice() { return peakPrice; }
    boolean isActive() { return active; }
}
