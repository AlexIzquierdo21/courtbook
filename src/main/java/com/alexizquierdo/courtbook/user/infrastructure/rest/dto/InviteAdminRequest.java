package com.alexizquierdo.courtbook.user.infrastructure.rest.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Format is checked by the Email value object (INVALID_EMAIL); the size matches the VARCHAR(255) column.
public record InviteAdminRequest(@NotBlank @Size(max = 255) String email) {
}
