package com.parkengine.exception;

/** Indicates that a ticket is being created for a vehicle that does not occupy the supplied spot. */
public final class VehicleNotOccupyingSpotException extends IllegalArgumentException implements ParkingFailure {
    private static final long serialVersionUID = 1L;

    public VehicleNotOccupyingSpotException(String message) {
        super(message);
    }

    @Override
    public ParkingErrorCode errorCode() {
        return ParkingErrorCode.VEHICLE_NOT_OCCUPYING_SPOT;
    }
}
