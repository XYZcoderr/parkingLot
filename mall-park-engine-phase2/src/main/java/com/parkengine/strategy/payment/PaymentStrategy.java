package com.parkengine.strategy.payment;

import com.parkengine.model.Money;
import com.parkengine.model.PaymentResult;

/** Processes a payment attempt; implementations must report its outcome. */
@FunctionalInterface
public interface PaymentStrategy {
    PaymentResult pay(Money amount);
}
