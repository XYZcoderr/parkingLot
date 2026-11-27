package com.parkengine.exception;

/** Indicates that a supplied value violates a parking-domain input constraint. */
public final class InvalidParkingInputException extends IllegalArgumentException implements ParkingFailure {
    private static final long serialVersionUID = 1L;

    public InvalidParkingInputException(String message) {
        super(message);
    }

    @Override
    public ParkingErrorCode errorCode() {
        return ParkingErrorCode.INVALID_INPUT;
    }
}
