package com.alexizquierdo.courtbook.reservation.infrastructure.rest.dto;

import java.time.LocalDateTime;
import java.util.UUID;

// Amounts as decimal strings, so no client loses precision (doc 04). cancelledAt is null until it is cancelled.
public record ReservationResponse(UUID id, UUID courtId, UUID userId, LocalDateTime start, LocalDateTime end,
                                  String price, String status, String penalty,
                                  LocalDateTime createdAt, LocalDateTime cancelledAt) {
}
