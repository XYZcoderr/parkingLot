package com.parkengine.exception;

/** Indicates that no compatible parking spot can currently be allocated. */
public final class NoAvailableParkingSpotException extends IllegalStateException implements ParkingFailure {
    private static final long serialVersionUID = 1L;

    public NoAvailableParkingSpotException(String message) {
        super(message);
    }

    @Override
    public ParkingErrorCode errorCode() {
        return ParkingErrorCode.NO_AVAILABLE_SPOT;
    }
}
