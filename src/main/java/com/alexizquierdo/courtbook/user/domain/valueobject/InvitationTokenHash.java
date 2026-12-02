package com.alexizquierdo.courtbook.user.domain.valueobject;

import com.alexizquierdo.courtbook.user.domain.exception.UserDomainException;

import java.util.regex.Pattern;

public record InvitationTokenHash(String value) {

    // SHA-256 in lower-case hex, as HexFormat writes it (doc 02; CHAR(64) in doc 03).
    private static final Pattern SHA256_HEX = Pattern.compile("[0-9a-f]{64}");

    public InvitationTokenHash {
        if (value == null || !SHA256_HEX.matcher(value).matches()) {
            throw new UserDomainException("Invitation token hash must be 64 lower-case hex characters");
        }
    }

    @Override
    public String toString() {
        return "InvitationTokenHash[***]";
    }
}
