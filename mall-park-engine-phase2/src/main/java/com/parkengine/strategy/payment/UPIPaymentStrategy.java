package com.parkengine.strategy.payment;

import com.parkengine.model.Money;
import com.parkengine.model.PaymentResult;
import java.util.Objects;
import java.util.UUID;

/** Console simulation only; this class does not contact a real UPI provider. */
public final class UPIPaymentStrategy implements PaymentStrategy {
    @Override
    public PaymentResult pay(Money amount) {
        Objects.requireNonNull(amount, "Payment amount must not be null");
        String reference = "UPI-SIM-" + UUID.randomUUID();
        return PaymentResult.success(reference,
                "Simulated UPI payment accepted for " + amount);
    }
}
