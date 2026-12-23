package com.alexizquierdo.courtbook.club.infrastructure.rest.dto;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public record ClubResponse(
        UUID id,
        String name,
        String address,
        @JsonFormat(pattern = "HH:mm") LocalTime opensAt,
        @JsonFormat(pattern = "HH:mm") LocalTime closesAt,
        List<PeakWindowDto> peakWindows) {
}
