package com.parkengine.exception;

/** Indicates that a ticket operation is not valid for its current lifecycle state. */
public final class InvalidTicketStateException extends IllegalStateException implements ParkingFailure {
    private static final long serialVersionUID = 1L;

    public InvalidTicketStateException(String message) {
        super(message);
    }

    @Override
    public ParkingErrorCode errorCode() {
        return ParkingErrorCode.INVALID_TICKET_STATE;
    }
}
