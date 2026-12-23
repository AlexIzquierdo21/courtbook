package com.alexizquierdo.courtbook.club.domain.valueobject;

import com.alexizquierdo.courtbook.club.domain.exception.ClubDomainException;

import java.util.UUID;

public record CourtId(UUID value) {

    public CourtId {
        if (value == null) {
            throw new ClubDomainException("CourtId value cannot be null");
        }
    }

    public static CourtId generate() {
        return new CourtId(UUID.randomUUID());
    }

    public static CourtId of(UUID value) {
        return new CourtId(value);
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
