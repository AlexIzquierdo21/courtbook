package com.alexizquierdo.courtbook.user.application;

import com.alexizquierdo.courtbook.user.application.port.out.InvitationTokenGenerator;
import com.alexizquierdo.courtbook.user.domain.valueobject.InvitationTokenHash;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

// Predictable tokens (token-1, token-2...); the hash is a real SHA-256 so any string, even an invented one, has one.
public class FakeInvitationTokenGenerator implements InvitationTokenGenerator {

    private int issued;

    @Override
    public String newToken() {
        return "token-" + ++issued;
    }

    @Override
    public InvitationTokenHash hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return new InvitationTokenHash(HexFormat.of().formatHex(digest));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
