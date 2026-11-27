package com.parkengine.exception;

/** Indicates that a parking resource is being used outside its owning floor or lot. */
public final class ParkingResourceOwnershipException extends IllegalArgumentException implements ParkingFailure {
    private static final long serialVersionUID = 1L;

    public ParkingResourceOwnershipException(String message) {
        super(message);
    }

    @Override
    public ParkingErrorCode errorCode() {
        return ParkingErrorCode.RESOURCE_OWNERSHIP_VIOLATION;
    }
}
