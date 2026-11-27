package com.parkengine.validation;

import com.parkengine.exception.InvalidParkingInputException;

/** Small collection of reusable validation rules at public domain boundaries. */
public final class ParkingValidation {
    private ParkingValidation() {
    }

    public static int requirePositive(int value, String fieldName) {
        if (value <= 0) {
            throw new InvalidParkingInputException(fieldName + " must be greater than zero");
        }
        return value;
    }

    public static long requirePositive(long value, String fieldName) {
        if (value <= 0) {
            throw new InvalidParkingInputException(fieldName + " must be greater than zero");
        }
        return value;
    }

    public static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new InvalidParkingInputException(fieldName + " must not be null or blank");
        }
        return value;
    }
}
