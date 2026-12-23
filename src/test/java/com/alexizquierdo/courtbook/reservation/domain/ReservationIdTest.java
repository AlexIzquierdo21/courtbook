package com.alexizquierdo.courtbook.reservation.domain;

import com.alexizquierdo.courtbook.reservation.domain.exception.ReservationDomainException;
import com.alexizquierdo.courtbook.reservation.domain.valueobject.ReservationId;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReservationIdTest {

    private static final UUID RAW = UUID.fromString("6c1f9d3e-82b4-4a57-b3c6-0e9a4d7f5218");

    @Test
    void generateCreatesDistinctIds() {
        assertThat(ReservationId.generate()).isNotEqualTo(ReservationId.generate());
    }

    @Test
    void ofUuidKeepsValue() {
        assertThat(ReservationId.of(RAW).value()).isEqualTo(RAW);
    }

    @Test
    void toStringIsTheUuid() {
        assertThat(ReservationId.of(RAW)).hasToString(RAW.toString());
    }

    @Test
    void rejectsNull() {
        assertThatThrownBy(() -> ReservationId.of(null))
                .isInstanceOf(ReservationDomainException.class)
                .hasFieldOrPropertyWithValue("code", "INVALID_RESERVATION");
    }
}
