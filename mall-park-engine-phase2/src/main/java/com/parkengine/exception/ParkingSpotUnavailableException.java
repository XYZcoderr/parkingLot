package com.parkengine.exception;

/** Indicates that a spot cannot perform the requested occupancy operation. */
public final class ParkingSpotUnavailableException extends IllegalStateException implements ParkingFailure {
    private static final long serialVersionUID = 1L;

    public ParkingSpotUnavailableException(String message) {
        super(message);
    }

    @Override
    public ParkingErrorCode errorCode() {
        return ParkingErrorCode.SPOT_UNAVAILABLE;
    }
}
