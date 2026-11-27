package com.parkengine.exception;

/** Indicates that a vehicle already has an active parking session. */
public final class VehicleAlreadyParkedException extends IllegalStateException implements ParkingFailure {
    private static final long serialVersionUID = 1L;

    public VehicleAlreadyParkedException(String message) {
        super(message);
    }

    @Override
    public ParkingErrorCode errorCode() {
        return ParkingErrorCode.VEHICLE_ALREADY_PARKED;
    }
}
