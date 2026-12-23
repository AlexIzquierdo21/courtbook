package com.alexizquierdo.courtbook.shared.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.Currency;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MoneyTest {

    @Test
    void sameAmountWithDifferentScaleIsTheSameMoney() {
        assertThat(euros("18")).isEqualTo(euros("18.00")).isEqualTo(euros("18.000"));
        assertThat(euros("18").amount()).hasToString("18.00");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"-0.01", "18.005"})
    void rejectsInvalidAmounts(BigDecimal amount) {
        assertThatThrownBy(() -> Money.euros(amount))
                .isInstanceOf(InvalidMoneyException.class)
                .hasMessageStartingWith("Amount cannot")
                .hasFieldOrPropertyWithValue("code", "INVALID_MONEY");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = "USD")
    void onlyAcceptsEuros(Currency currency) {
        assertThatThrownBy(() -> new Money(BigDecimal.TEN, currency))
                .isInstanceOf(InvalidMoneyException.class)
                .hasMessage("Only EUR is supported");
    }

    // The example of R6: 13.875 rounds up
    @Test
    void percentageRoundsHalfUpToCents() {
        assertThat(euros("27.75").percentage(50)).isEqualTo(euros("13.88"));
    }

    @Test
    void isZeroOnlyForZero() {
        assertThat(euros("0").isZero()).isTrue();
        assertThat(euros("0.01").isZero()).isFalse();
    }

    private static Money euros(String amount) {
        return Money.euros(new BigDecimal(amount));
    }
}
