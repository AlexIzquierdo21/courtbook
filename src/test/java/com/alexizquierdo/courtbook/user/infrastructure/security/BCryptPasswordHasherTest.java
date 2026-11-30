package com.alexizquierdo.courtbook.user.infrastructure.security;

import com.alexizquierdo.courtbook.user.domain.valueobject.PasswordHash;
import com.alexizquierdo.courtbook.user.domain.valueobject.PlainPassword;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class BCryptPasswordHasherTest {

    private final BCryptPasswordHasher hasher = new BCryptPasswordHasher();
    // Generated, not hardcoded: no password literal for secret scanners (GitGuardian) to flag.
    // "Aa1!" satisfies PlainPassword's character rules; the UUID adds length.
    private final PlainPassword password = new PlainPassword("Aa1!" + UUID.randomUUID());

    @Test
    void matchesTheRightPasswordAndRejectsAnother() {
        PasswordHash hash = hasher.hash(password);

        assertThat(hash.value()).isNotEqualTo(password.value()).startsWith("$2");
        assertThat(hasher.matches(password, hash)).isTrue();
        assertThat(hasher.matches(new PlainPassword("Aa1!" + UUID.randomUUID()), hash)).isFalse();
    }
}
