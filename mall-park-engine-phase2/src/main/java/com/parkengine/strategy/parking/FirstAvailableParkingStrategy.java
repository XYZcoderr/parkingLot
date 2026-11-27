package com.parkengine.strategy.parking;

import com.parkengine.model.ParkingAllocation;
import com.parkengine.model.ParkingFloor;
import com.parkengine.model.ParkingSpot;
import com.parkengine.model.Vehicle;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Selects the first compatible available spot, respecting the supplied floor
 * order and each floor's spot registration order.
 */
public final class FirstAvailableParkingStrategy implements ParkingStrategy {

    @Override
    public Optional<ParkingAllocation> findAllocation(
            List<ParkingFloor> floors,
            Vehicle vehicle) {

        Objects.requireNonNull(floors, "Parking floors must not be null");
        Objects.requireNonNull(vehicle, "Vehicle must not be null");

        for (ParkingFloor floor : floors) {
            Objects.requireNonNull(floor, "Parking floor list must not contain null");

            ParkingSpot spot = floor.findAvailableSpot(vehicle);
            if (spot != null) {
                return Optional.of(new ParkingAllocation(floor, spot));
            }
        }

        return Optional.empty();
    }
}
