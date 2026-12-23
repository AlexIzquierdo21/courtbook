package com.alexizquierdo.courtbook.club.infrastructure.rest.dto;

import com.alexizquierdo.courtbook.club.domain.model.Sport;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

// Sizes and digits match the columns: VARCHAR(50) and DECIMAL(8,2).
public record CreateCourtRequest(
        @NotBlank @Size(max = 50) String name,
        @NotNull Sport sport,
        @NotNull @Positive Integer slotMinutes,
        @NotNull @PositiveOrZero @Digits(integer = 6, fraction = 2) BigDecimal offPeakPrice,
        @NotNull @PositiveOrZero @Digits(integer = 6, fraction = 2) BigDecimal peakPrice) {
}
