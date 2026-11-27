package com.parkengine.strategy.payment;

import com.parkengine.model.Money;
import com.parkengine.model.PaymentResult;
import java.util.Objects;
import java.util.UUID;

/** Console simulation only; assumes an attendant has collected the cash. */
public final class CashPaymentStrategy implements PaymentStrategy {
    @Override
    public PaymentResult pay(Money amount) {
        Objects.requireNonNull(amount, "Payment amount must not be null");
        String reference = "CASH-SIM-" + UUID.randomUUID();
        return PaymentResult.success(reference,
                "Simulated cash collection recorded for " + amount);
    }
}
