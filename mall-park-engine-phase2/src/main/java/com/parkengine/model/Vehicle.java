package com.parkengine.model;

import com.parkengine.enums.VehicleType;
import com.parkengine.validation.ParkingValidation;
import java.util.Locale;
import java.util.Objects;

/** Common domain representation of a vehicle entering the parking lot. */
public abstract class Vehicle {
    private final String vehicleNumber;
    private final VehicleType vehicleType;

    protected Vehicle(String vehicleNumber, VehicleType vehicleType) {
        this.vehicleNumber = ParkingValidation.requireNonBlank(vehicleNumber, "Vehicle number")
                .trim().toUpperCase(Locale.ROOT);
        this.vehicleType = Objects.requireNonNull(vehicleType, "Vehicle type must not be null");
    }

    public final VehicleType getVehicleType() {
        return this.vehicleType;
    }

    public final String getVehicleNumber() {
        return this.vehicleNumber;
    }

    public abstract void display();
}
