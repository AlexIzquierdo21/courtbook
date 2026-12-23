package com.alexizquierdo.courtbook.club.infrastructure.rest.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Set;

// Same shape in requests and responses. That it starts before it ends is checked by PeakWindow (INVALID_CLUB).
public record PeakWindowDto(
        @NotEmpty Set<DayOfWeek> days,
        @NotNull @JsonFormat(pattern = "HH:mm") LocalTime from,
        @NotNull @JsonFormat(pattern = "HH:mm") LocalTime to) {
}
