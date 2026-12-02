package com.alexizquierdo.courtbook.user.domain;

import com.alexizquierdo.courtbook.user.domain.exception.UserDomainException;
import com.alexizquierdo.courtbook.user.domain.valueobject.InvitationTokenHash;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InvitationTokenHashTest {

    private static final String HASH = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855";

    @Test
    void keepsValue() {
        assertThat(new InvitationTokenHash(HASH).value()).isEqualTo(HASH);
    }

    static Stream<String> invalidHashes() {
        return Stream.of(
                HASH.substring(1),
                HASH + "0",
                HASH.toUpperCase(),
                "g" + HASH.substring(1),
                " " + HASH.substring(1)
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @MethodSource("invalidHashes")
    void rejectsAnythingButSha256Hex(String raw) {
        assertThatThrownBy(() -> new InvitationTokenHash(raw))
                .isInstanceOf(UserDomainException.class)
                .hasFieldOrPropertyWithValue("code", "INVALID_USER");
    }

    @Test
    void toStringNeverExposesTheHash() {
        assertThat(new InvitationTokenHash(HASH).toString()).doesNotContain(HASH);
    }
}
