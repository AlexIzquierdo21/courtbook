package com.alexizquierdo.courtbook.reservation.infrastructure.rest.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.OptBoolean;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.UUID;

// Not lenient: Jackson would drop the Z of a UTC time (JavaScript's toISOString) and book that hour in Madrid.
public record CreateReservationRequest(
        @NotNull UUID courtId,
        @NotNull @JsonFormat(lenient = OptBoolean.FALSE) LocalDateTime start) {
}
