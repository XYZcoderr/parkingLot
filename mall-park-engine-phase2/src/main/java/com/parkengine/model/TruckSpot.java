package com.parkengine.model;

import com.parkengine.enums.SpotType;
import com.parkengine.enums.VehicleType;

/** Parking spot intended for trucks. */
public class TruckSpot extends ParkingSpot {
    public TruckSpot(int spotNumber) {
        super(spotNumber, SpotType.TRUCK);
    }

    @Override
    public boolean canFitVehicle(Vehicle vehicle) {
        return vehicle != null && vehicle.getVehicleType() == VehicleType.TRUCK;
    }
}
