package com.parkengine.model;

import com.parkengine.exception.InvalidParkingInputException;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/** Immutable billing snapshot calculated for a parking ticket. */
public record ParkingBill(
        Instant entryTime,
        Instant exitTime,
        Duration parkingDuration,
        long billableHours,
        Money amount) {

    public ParkingBill {
        Objects.requireNonNull(entryTime, "Entry time must not be null");
        Objects.requireNonNull(exitTime, "Exit time must not be null");
        Objects.requireNonNull(parkingDuration, "Parking duration must not be null");
        Objects.requireNonNull(amount, "Bill amount must not be null");

        if (exitTime.isBefore(entryTime)) {
            throw new InvalidParkingInputException("Exit time cannot be before entry time");
        }
        if (parkingDuration.isNegative()) {
            throw new InvalidParkingInputException("Parking duration must not be negative");
        }
        if (billableHours < 1) {
            throw new InvalidParkingInputException("Billable hours must be at least one");
        }
        if (!Duration.between(entryTime, exitTime).equals(parkingDuration)) {
            throw new InvalidParkingInputException("Parking duration must match entry and exit timestamps");
        }
    }
}
