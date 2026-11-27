package com.parkengine.model;

import com.parkengine.exception.ParkingResourceOwnershipException;

import java.util.Objects;

/**
 * Immutable result of selecting a parking spot on a particular floor.
 * This object describes a selection; it does not reserve or occupy the spot.
 */
public record ParkingAllocation(ParkingFloor floor, ParkingSpot spot) {

    public ParkingAllocation {
        Objects.requireNonNull(floor, "Parking floor must not be null");
        Objects.requireNonNull(spot, "Parking spot must not be null");

        if (!spot.belongsToFloor(floor)) {
            throw new ParkingResourceOwnershipException(
                    "Selected parking spot does not belong to the selected floor");
        }
    }
}
