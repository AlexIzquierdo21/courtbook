package com.alexizquierdo.courtbook.club.domain;

import com.alexizquierdo.courtbook.club.domain.exception.ClubDomainException;
import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CourtIdTest {

    private static final UUID RAW = UUID.fromString("6c1f9d3e-82b4-4a57-b3c6-0e9a4d7f5218");

    @Test
    void generateCreatesDistinctIds() {
        assertThat(CourtId.generate()).isNotEqualTo(CourtId.generate());
    }

    @Test
    void ofUuidKeepsValue() {
        assertThat(CourtId.of(RAW).value()).isEqualTo(RAW);
    }

    @Test
    void toStringIsTheUuid() {
        assertThat(CourtId.of(RAW)).hasToString(RAW.toString());
    }

    @Test
    void rejectsNull() {
        assertThatThrownBy(() -> CourtId.of(null))
                .isInstanceOf(ClubDomainException.class)
                .hasFieldOrPropertyWithValue("code", "INVALID_CLUB");
    }
}
