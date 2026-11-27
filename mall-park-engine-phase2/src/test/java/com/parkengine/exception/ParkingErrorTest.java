package com.parkengine.exception;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ParkingErrorTest {
    @Test
    void domainFailureExposesStableCodeAndSafeMessage() {
        VehicleAlreadyParkedException failure =
                new VehicleAlreadyParkedException("Vehicle MP04AB1234 already has an active session");

        ParkingError error = ParkingError.from(failure);

        assertEquals(ParkingErrorCode.VEHICLE_ALREADY_PARKED, error.code());
        assertEquals("This vehicle already has an active parking session.", error.message());
        assertFalse(error.message().contains("MP04AB1234"));
    }

    @Test
    void unexpectedFailureDoesNotExposeInternalExceptionMessage() {
        ParkingError error = ParkingError.from(new IllegalStateException("database password leaked"));

        assertEquals(ParkingErrorCode.INTERNAL_ERROR, error.code());
        assertFalse(error.message().contains("database password"));
    }

    @Test
    void nullFailureIsRejected() {
        assertThrows(NullPointerException.class, () -> ParkingError.from(null));
    }
}
