package com.alexizquierdo.courtbook.user.domain;

import com.alexizquierdo.courtbook.user.domain.exception.UserDomainException;
import com.alexizquierdo.courtbook.user.domain.valueobject.InvitationId;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InvitationIdTest {

    private static final UUID RAW = UUID.fromString("3f2b8c1e-7a4d-4e9b-9c61-2d5e8f0a1b7c");

    @Test
    void generateCreatesDistinctIds() {
        assertThat(InvitationId.generate()).isNotEqualTo(InvitationId.generate());
    }

    @Test
    void ofUuidKeepsValue() {
        assertThat(InvitationId.of(RAW).value()).isEqualTo(RAW);
    }

    @Test
    void toStringIsTheUuid() {
        assertThat(InvitationId.of(RAW).toString()).isEqualTo(RAW.toString());
    }

    @Test
    void rejectsNull() {
        assertThatThrownBy(() -> InvitationId.of(null))
                .isInstanceOf(UserDomainException.class)
                .hasFieldOrPropertyWithValue("code", "INVALID_USER");
    }
}

