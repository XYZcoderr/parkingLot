package com.parkengine.strategy.parking;

import com.parkengine.model.ParkingAllocation;
import com.parkengine.model.ParkingFloor;
import com.parkengine.model.Vehicle;
import java.util.List;
import java.util.Optional;

/**
 * Defines the policy used to select a suitable parking location.
 * Implementations select a location but must not occupy or reserve it.
 */
@FunctionalInterface
public interface ParkingStrategy {

    Optional<ParkingAllocation> findAllocation(List<ParkingFloor> floors, Vehicle vehicle);
}
