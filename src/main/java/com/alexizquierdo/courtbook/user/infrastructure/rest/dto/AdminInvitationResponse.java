package com.alexizquierdo.courtbook.user.infrastructure.rest.dto;

import java.time.LocalDateTime;
import java.util.UUID;

// No token: it only leaves through InvitationNotifier (doc 04).
public record AdminInvitationResponse(UUID id, String email, String status, LocalDateTime expiresAt) {
}
