package com.parkengine.model;

import java.math.BigDecimal;
import java.util.Currency;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MoneyTest {
    @Test
    void normalizesScaleAndRetainsCurrency() {
        Money money = new Money(new BigDecimal("20"), Money.INR);
        assertEquals(new BigDecimal("20.00"), money.amount());
        assertEquals("INR", money.currency().getCurrencyCode());
    }

    @Test
    void rejectsNegativeAmount() {
        assertThrows(IllegalArgumentException.class,
                () -> new Money(new BigDecimal("-0.01"), Money.INR));
    }

    @Test
    void rejectsNullAmountAndCurrency() {
        assertThrows(NullPointerException.class,
                () -> new Money(null, Money.INR));
        assertThrows(NullPointerException.class,
                () -> new Money(BigDecimal.ONE, null));
    }

    @Test
    void multiplicationUsesExactDecimalArithmetic() {
        assertEquals(new BigDecimal("60.00"),
                Money.inr("20.00").multiply(3).amount());
    }

    @Test
    void rejectsNegativeMultiplier() {
        assertThrows(IllegalArgumentException.class,
                () -> Money.inr("10.00").multiply(-1));
    }

    @Test
    void supportsMultipleCurrenciesAsDistinctValues() {
        Money usd = new Money(new BigDecimal("10"), Currency.getInstance("USD"));
        assertEquals("USD", usd.currency().getCurrencyCode());
    }
}
