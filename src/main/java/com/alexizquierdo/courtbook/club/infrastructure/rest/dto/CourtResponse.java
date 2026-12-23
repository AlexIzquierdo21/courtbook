package com.alexizquierdo.courtbook.club.infrastructure.rest.dto;

import java.util.UUID;

// Prices as decimal strings, so no client loses precision (doc 04).
public record CourtResponse(UUID id, UUID clubId, String name, String sport, long slotMinutes,
                            String offPeakPrice, String peakPrice, boolean active) {
}
