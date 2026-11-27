package com.parkengine.model;

import com.parkengine.enums.SpotType;
import com.parkengine.enums.VehicleType;

/** Parking spot intended for bikes. */
public class BikeSpot extends ParkingSpot {
    public BikeSpot(int spotNumber) {
        super(spotNumber, SpotType.BIKE);
    }

    @Override
    public boolean canFitVehicle(Vehicle vehicle) {
        return vehicle != null && vehicle.getVehicleType() == VehicleType.BIKE;
    }
}
