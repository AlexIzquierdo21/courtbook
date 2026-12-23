package com.alexizquierdo.courtbook.shared.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;

public record Money(BigDecimal amount, Currency currency) {

    private static final Currency EUR = Currency.getInstance("EUR");

    public Money {
        if (amount == null || amount.signum() < 0) {
            throw new InvalidMoneyException("Amount cannot be null or negative");
        }
        if (amount.stripTrailingZeros().scale() > 2) {
            throw new InvalidMoneyException("Amount cannot have more than 2 decimals");
        }
        if (!EUR.equals(currency)) {
            throw new InvalidMoneyException("Only EUR is supported");
        }
        // BigDecimal.equals also compares the scale: without this, 18 and 18.00 would be different prices
        amount = amount.setScale(2);
    }

    public static Money euros(BigDecimal amount) {
        return new Money(amount, EUR);
    }

    public Money percentage(int percent) {
        BigDecimal part = amount.multiply(BigDecimal.valueOf(percent))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        return new Money(part, currency);
    }

    public boolean isZero() {
        return amount.signum() == 0;
    }
}
