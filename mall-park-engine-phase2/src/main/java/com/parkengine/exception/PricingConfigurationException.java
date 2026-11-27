package com.parkengine.exception;

/** Indicates that the selected pricing policy has no configured rate for a supported domain value. */
public final class PricingConfigurationException extends IllegalStateException implements ParkingFailure {
    private static final long serialVersionUID = 1L;

    public PricingConfigurationException(String message) {
        super(message);
    }

    @Override
    public ParkingErrorCode errorCode() {
        return ParkingErrorCode.PRICING_CONFIGURATION_ERROR;
    }
}
