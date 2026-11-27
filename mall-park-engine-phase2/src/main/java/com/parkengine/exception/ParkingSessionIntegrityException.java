package com.parkengine.exception;

/** Indicates that the active-ticket indexes disagree or contain a duplicate identity. */
public final class ParkingSessionIntegrityException extends IllegalStateException implements ParkingFailure {
    private static final long serialVersionUID = 1L;

    public ParkingSessionIntegrityException(String message) {
        super(message);
    }

    @Override
    public ParkingErrorCode errorCode() {
        return ParkingErrorCode.SESSION_INTEGRITY_VIOLATION;
    }
}
