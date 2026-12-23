package com.alexizquierdo.courtbook.club.infrastructure.rest.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalTime;
import java.util.List;

// Sizes match the columns. That it opens before it closes is checked by OpeningHours (INVALID_CLUB).
public record CreateClubRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Size(max = 255) String address,
        @NotNull @JsonFormat(pattern = "HH:mm") LocalTime opensAt,
        @NotNull @JsonFormat(pattern = "HH:mm") LocalTime closesAt,
        // Required so nobody forgets it, but it can be empty: a club without windows is always off-peak (R5).
        @NotNull List<@NotNull @Valid PeakWindowDto> peakWindows) {
}
