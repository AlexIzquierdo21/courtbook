package com.alexizquierdo.courtbook.user.infrastructure.rest.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// No email field on purpose: the new ADMIN gets the email of the invitation (doc 04).
public record AcceptInvitationRequest(
        @NotBlank String token,
        @NotBlank @Size(max = 100) String firstName,
        @NotBlank @Size(max = 100) String lastName,
        // Rules live in PlainPassword (INVALID_PASSWORD).
        @NotBlank String password) {

    // The token is a credential too: keep both out of logs.
    @Override
    public String toString() {
        return "AcceptInvitationRequest{token='[PROTECTED]', firstName='" + firstName
                + "', lastName='" + lastName + "', password='[PROTECTED]'}";
    }
}
