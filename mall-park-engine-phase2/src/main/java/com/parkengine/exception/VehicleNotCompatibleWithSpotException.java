package com.parkengine.exception;

/** Indicates that the vehicle type is not accepted by the selected spot type. */
public final class VehicleNotCompatibleWithSpotException extends IllegalArgumentException implements ParkingFailure {
    private static final long serialVersionUID = 1L;

    public VehicleNotCompatibleWithSpotException(String message) {
        super(message);
    }

    @Override
    public ParkingErrorCode errorCode() {
        return ParkingErrorCode.VEHICLE_NOT_COMPATIBLE_WITH_SPOT;
    }
}
