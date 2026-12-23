package com.alexizquierdo.courtbook.club.infrastructure.persistence;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "club")
class ClubEntity {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(nullable = false)
    private String address;

    @Column(name = "opens_at", nullable = false)
    private LocalTime opensAt;

    @Column(name = "closes_at", nullable = false)
    private LocalTime closesAt;

    // Eager: a club is always loaded whole, or it could not tell peak from off-peak.
    // updatable = false: club_id already goes in the INSERT, no extra UPDATE per window.
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "club_id", nullable = false, updatable = false)
    private List<PeakWindowEntity> peakWindows;

    protected ClubEntity() {
    }

    ClubEntity(UUID id, String name, String address, LocalTime opensAt, LocalTime closesAt,
               List<PeakWindowEntity> peakWindows) {
        this.id = id;
        this.name = name;
        this.address = address;
        this.opensAt = opensAt;
        this.closesAt = closesAt;
        this.peakWindows = peakWindows;
    }

    UUID getId() { return id; }
    String getName() { return name; }
    String getAddress() { return address; }
    LocalTime getOpensAt() { return opensAt; }
    LocalTime getClosesAt() { return closesAt; }
    List<PeakWindowEntity> getPeakWindows() { return peakWindows; }
}
