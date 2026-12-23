package com.alexizquierdo.courtbook.club.domain;

import com.alexizquierdo.courtbook.club.domain.exception.ClubDomainException;
import com.alexizquierdo.courtbook.club.domain.valueobject.CourtPricing;
import com.alexizquierdo.courtbook.shared.domain.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CourtPricingTest {

    private static final Money PRICE = Money.euros(new BigDecimal("18.00"));

    @Test
    void needsBothPrices() {
        assertThatThrownBy(() -> new CourtPricing(null, PRICE)).isInstanceOf(ClubDomainException.class);
        assertThatThrownBy(() -> new CourtPricing(PRICE, null)).isInstanceOf(ClubDomainException.class);
    }
}
