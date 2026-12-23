package com.alexizquierdo.courtbook.club.domain.model;

import com.alexizquierdo.courtbook.club.domain.exception.ClubDomainException;
import com.alexizquierdo.courtbook.club.domain.valueobject.ClubId;
import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;
import com.alexizquierdo.courtbook.club.domain.valueobject.CourtPricing;

import java.time.Duration;
import java.util.Objects;

public class Court {

    private final CourtId id;
    private final ClubId clubId;
    private final String name;
    private final Sport sport;
    private final Duration slotDuration;
    private final CourtPricing pricing;
    private boolean active;

    private Court(CourtId id, ClubId clubId, String name, Sport sport,
                  Duration slotDuration, CourtPricing pricing, boolean active) {
        this.id = required(id, "Id");
        this.clubId = required(clubId, "Club id");
        if (name == null || name.isBlank()) {
            throw new ClubDomainException("Name cannot be blank");
        }
        this.name = name.trim();
        this.sport = required(sport, "Sport");
        if (!required(slotDuration, "Slot duration").isPositive()) {
            throw new ClubDomainException("Slot duration cannot be zero or negative");
        }
        this.slotDuration = slotDuration;
        this.pricing = required(pricing, "Pricing");
        this.active = active;
    }

    public static Court create(ClubId clubId, String name, Sport sport, Duration slotDuration, CourtPricing pricing) {
        return new Court(CourtId.generate(), clubId, name, sport, slotDuration, pricing, true);
    }

    // Restores a court from persisted data
    public static Court restore(CourtId id, ClubId clubId, String name, Sport sport,
                                Duration slotDuration, CourtPricing pricing, boolean active) {
        return new Court(id, clubId, name, sport, slotDuration, pricing, active);
    }

    // Idempotent. Only blocks new reservations; existing ones are kept (D12)
    public void deactivate() {
        active = false;
    }

    public CourtId getId() {
        return id;
    }

    public ClubId getClubId() {
        return clubId;
    }

    public String getName() {
        return name;
    }

    public Sport getSport() {
        return sport;
    }

    public Duration getSlotDuration() {
        return slotDuration;
    }

    public CourtPricing getPricing() {
        return pricing;
    }

    public boolean isActive() {
        return active;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Court court)) return false;
        return id.equals(court.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    private static <T> T required(T value, String field) {
        if (value == null) {
            throw new ClubDomainException(field + " cannot be null");
        }
        return value;
    }
}
