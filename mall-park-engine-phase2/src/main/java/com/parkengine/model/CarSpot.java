package com.parkengine.model;

import com.parkengine.enums.SpotType;
import com.parkengine.enums.VehicleType;

/** Parking spot intended for cars. */
public class CarSpot extends ParkingSpot {
    public CarSpot(int spotNumber) {
        super(spotNumber, SpotType.CAR);
    }

    @Override
    public boolean canFitVehicle(Vehicle vehicle) {
        return vehicle != null && vehicle.getVehicleType() == VehicleType.CAR;
    }
}
