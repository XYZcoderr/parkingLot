package com.parkengine.factory;

import com.parkengine.enums.VehicleType;
import com.parkengine.model.Bike;
import com.parkengine.model.Car;
import com.parkengine.model.Truck;
import com.parkengine.model.Vehicle;
import java.util.Objects;

/** Simple Factory that centralizes creation of supported vehicle types. */
public final class VehicleFactory {
    private VehicleFactory() {
        // Utility factory: instances are not required.
    }

    public static Vehicle createVehicle(VehicleType type, String vehicleNumber) {
        Objects.requireNonNull(type, "Vehicle type must not be null");

        return switch (type) {
            case BIKE -> new Bike(vehicleNumber);
            case CAR -> new Car(vehicleNumber);
            case TRUCK -> new Truck(vehicleNumber);
        };
    }
}
