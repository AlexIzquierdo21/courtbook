package com.alexizquierdo.courtbook.user.infrastructure.security;

import com.alexizquierdo.courtbook.user.application.port.out.InvitationTokenGenerator;
import com.alexizquierdo.courtbook.user.domain.valueobject.InvitationTokenHash;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

// D15: 32 random bytes as Base64URL without padding (43 chars); only the SHA-256 hex of it is stored.
// SHA-256 is enough here (not BCrypt): the token is random and long, there is no dictionary to try (doc 03).
public class SecureRandomTokenGenerator implements InvitationTokenGenerator {

    private static final int TOKEN_BYTES = 32;

    private final SecureRandom random = new SecureRandom();

    @Override
    public String newToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    @Override
    public InvitationTokenHash hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return new InvitationTokenHash(HexFormat.of().formatHex(digest));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Every JVM must provide SHA-256", e);
        }
    }
}
