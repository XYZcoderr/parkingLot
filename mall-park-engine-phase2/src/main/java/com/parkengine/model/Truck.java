package com.parkengine.model;

import com.parkengine.enums.VehicleType;

/** A truck vehicle. */
public class Truck extends Vehicle {
    public Truck(String vehicleNumber) {
        super(vehicleNumber, VehicleType.TRUCK);
    }

    @Override
    public void display() {
        System.out.println("Truck : " + getVehicleNumber());
    }
}
