package com.parkengine.model;

import com.parkengine.exception.InvalidParkingInputException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;
import java.util.Objects;

/** Immutable monetary value carrying both amount and currency. */
public record Money(BigDecimal amount, Currency currency) {
    public static final Currency INR = Currency.getInstance("INR");
    private static final int SCALE = 2;

    public Money {
        Objects.requireNonNull(amount, "Amount must not be null");
        Objects.requireNonNull(currency, "Currency must not be null");
        if (amount.signum() < 0) {
            throw new InvalidParkingInputException("Money amount must not be negative");
        }
        amount = amount.setScale(SCALE, RoundingMode.HALF_UP);
    }

    public static Money inr(String amount) {
        return new Money(new BigDecimal(amount), INR);
    }

    public static Money inr(BigDecimal amount) {
        return new Money(amount, INR);
    }

    public Money multiply(long multiplier) {
        if (multiplier < 0) {
            throw new InvalidParkingInputException("Money multiplier must not be negative");
        }
        return new Money(amount.multiply(BigDecimal.valueOf(multiplier)), currency);
    }

    @Override
    public String toString() {
        return currency.getCurrencyCode() + " " + amount.toPlainString();
    }
}
