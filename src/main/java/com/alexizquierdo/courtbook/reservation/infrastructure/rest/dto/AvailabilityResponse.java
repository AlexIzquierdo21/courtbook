package com.alexizquierdo.courtbook.reservation.infrastructure.rest.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record AvailabilityResponse(UUID courtId, LocalDate date, List<Slot> slots) {

    // Price as a decimal string, so no client loses precision (doc 04).
    public record Slot(LocalDateTime start, LocalDateTime end, boolean available, boolean peak, String price) {
    }
}
