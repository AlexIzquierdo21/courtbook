package com.alexizquierdo.courtbook.club.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.UUID;

// One day of a PeakWindow. Its id only exists in the table: in the domain a window is a value object.
@Entity
@Table(name = "peak_window")
class PeakWindowEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "day_of_week", nullable = false, length = 10)
    private DayOfWeek dayOfWeek;

    @Column(name = "from_time", nullable = false)
    private LocalTime fromTime;

    @Column(name = "to_time", nullable = false)
    private LocalTime toTime;

    protected PeakWindowEntity() {
    }

    PeakWindowEntity(DayOfWeek dayOfWeek, LocalTime fromTime, LocalTime toTime) {
        this.dayOfWeek = dayOfWeek;
        this.fromTime = fromTime;
        this.toTime = toTime;
    }

    DayOfWeek getDayOfWeek() { return dayOfWeek; }
    LocalTime getFromTime() { return fromTime; }
    LocalTime getToTime() { return toTime; }
}
