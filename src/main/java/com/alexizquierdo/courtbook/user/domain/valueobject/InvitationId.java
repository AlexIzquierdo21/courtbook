package com.alexizquierdo.courtbook.user.domain.valueobject;

import com.alexizquierdo.courtbook.user.domain.exception.UserDomainException;

import java.util.UUID;

public record InvitationId(UUID value) {

    public InvitationId {
        if (value == null) {
            throw new UserDomainException("InvitationId value cannot be null");
        }
    }

    public static InvitationId generate() {
        return new InvitationId(UUID.randomUUID());
    }

    public static InvitationId of(UUID value) {
        return new InvitationId(value);
    }

    @Override
    public String toString() {
        return value.toString();
    }
}

