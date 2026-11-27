package com.parkengine.exception;

/** Indicates that the requested active parking ticket does not exist. */
public final class ParkingTicketNotFoundException extends IllegalArgumentException implements ParkingFailure {
    private static final long serialVersionUID = 1L;

    public ParkingTicketNotFoundException(String message) {
        super(message);
    }

    @Override
    public ParkingErrorCode errorCode() {
        return ParkingErrorCode.TICKET_NOT_FOUND;
    }
}
