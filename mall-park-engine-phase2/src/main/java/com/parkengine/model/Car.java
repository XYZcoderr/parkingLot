package com.parkengine.model;

import com.parkengine.enums.VehicleType;

/** A car vehicle. */
public class Car extends Vehicle {
    public Car(String vehicleNumber) {
        super(vehicleNumber, VehicleType.CAR);
    }

    @Override
    public void display() {
        System.out.println("Car : " + getVehicleNumber());
    }
}
