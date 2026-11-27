package com.parkengine.model;

import com.parkengine.model.Money;
import com.parkengine.model.Vehicle;

/** Calculates the amount owed; it never collects or processes payment. */
@FunctionalInterface
public interface PricingStrategy {
    Money calculatePrice(Vehicle vehicle, long billableHours);
}
