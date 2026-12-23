package com.alexizquierdo.courtbook.reservation.domain.valueobject;

import com.alexizquierdo.courtbook.reservation.domain.exception.ReservationDomainException;

import java.util.UUID;

public record ReservationId(UUID value) {

    public ReservationId {
        if (value == null) {
            throw new ReservationDomainException("ReservationId value cannot be null");
        }
    }

    public static ReservationId generate() {
        return new ReservationId(UUID.randomUUID());
    }

    public static ReservationId of(UUID value) {
        return new ReservationId(value);
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
