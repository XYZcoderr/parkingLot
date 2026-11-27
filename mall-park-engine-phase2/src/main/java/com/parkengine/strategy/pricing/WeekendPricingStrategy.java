package com.parkengine.strategy.pricing;

import com.parkengine.enums.VehicleType;
import com.parkengine.exception.PricingConfigurationException;
import com.parkengine.model.Money;
import com.parkengine.model.PricingStrategy;
import com.parkengine.model.Vehicle;
import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/** Original weekend rates, represented with exact decimal arithmetic. */
public final class WeekendPricingStrategy implements PricingStrategy {
    private static final Map<VehicleType, BigDecimal> HOURLY_RATES;

    static {
        EnumMap<VehicleType, BigDecimal> rates = new EnumMap<>(VehicleType.class);
        rates.put(VehicleType.BIKE, new BigDecimal("40.00"));
        rates.put(VehicleType.CAR, new BigDecimal("100.00"));
        rates.put(VehicleType.TRUCK, new BigDecimal("200.00"));
        HOURLY_RATES = Map.copyOf(rates);
    }

    @Override
    public Money calculatePrice(Vehicle vehicle, long billableHours) {
        Objects.requireNonNull(vehicle, "Vehicle must not be null");
        long hours = NormalPricingStrategy.normalizeBillableHours(billableHours);
        BigDecimal hourlyRate = HOURLY_RATES.get(vehicle.getVehicleType());
        if (hourlyRate == null) {
            throw new PricingConfigurationException("No pricing configured for vehicle type: "
                    + vehicle.getVehicleType());
        }
        return Money.inr(hourlyRate.multiply(BigDecimal.valueOf(hours)));
    }
}
