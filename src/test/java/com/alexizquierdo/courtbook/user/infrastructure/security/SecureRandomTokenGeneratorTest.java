package com.alexizquierdo.courtbook.user.infrastructure.security;

import org.junit.jupiter.api.Test;

import java.util.Base64;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class SecureRandomTokenGeneratorTest {

    private final SecureRandomTokenGenerator generator = new SecureRandomTokenGenerator();

    @Test
    void tokenIs32BytesInBase64UrlWithoutPadding() {
        String token = generator.newToken();

        assertThat(token).matches("[A-Za-z0-9_-]{43}");
        assertThat(Base64.getUrlDecoder().decode(token)).hasSize(32);
    }

    @Test
    void tokensAreNotRepeated() {
        assertThat(IntStream.range(0, 1000).mapToObj(i -> generator.newToken())).doesNotHaveDuplicates();
    }

    @Test
    void hashIsTheSha256OfTheTokenInLowerCaseHex() {
        // Known SHA-256 test vector for "abc".
        assertThat(generator.hash("abc").value())
                .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
    }

    @Test
    void hashIsDeterministicAndDiffersFromTheToken() {
        String token = generator.newToken();

        assertThat(generator.hash(token)).isEqualTo(generator.hash(token));
        assertThat(generator.hash(token).value()).isNotEqualTo(token);
    }
}
