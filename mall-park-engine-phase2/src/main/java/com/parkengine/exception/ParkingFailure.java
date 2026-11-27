package com.parkengine.exception;

/** Marker contract shared by expected parking-domain exceptions. */
public interface ParkingFailure {
    ParkingErrorCode errorCode();
}
