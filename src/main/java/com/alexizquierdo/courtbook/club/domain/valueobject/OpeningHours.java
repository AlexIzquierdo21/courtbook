package com.alexizquierdo.courtbook.club.domain.valueobject;

import com.alexizquierdo.courtbook.club.domain.exception.ClubDomainException;

import java.time.LocalTime;

public record OpeningHours(LocalTime opens, LocalTime closes) {

    public OpeningHours {
        if (opens == null || closes == null || !opens.isBefore(closes)) {
            throw new ClubDomainException("Opening time must be before closing time");
        }
    }
}
