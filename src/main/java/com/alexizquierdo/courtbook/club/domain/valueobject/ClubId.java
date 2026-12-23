package com.alexizquierdo.courtbook.club.domain.valueobject;

import com.alexizquierdo.courtbook.club.domain.exception.ClubDomainException;

import java.util.UUID;

public record ClubId(UUID value) {

    public ClubId {
        if (value == null) {
            throw new ClubDomainException("ClubId value cannot be null");
        }
    }

    public static ClubId generate() {
        return new ClubId(UUID.randomUUID());
    }

    public static ClubId of(UUID value) {
        return new ClubId(value);
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
