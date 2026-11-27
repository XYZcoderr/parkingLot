package com.parkengine.model;

import com.parkengine.enums.VehicleType;

/** A bike vehicle. */
public class Bike extends Vehicle {
    public Bike(String vehicleNumber) {
        super(vehicleNumber, VehicleType.BIKE);
    }

    @Override
    public void display() {
        System.out.println("Bike : " + getVehicleNumber());
    }
}
