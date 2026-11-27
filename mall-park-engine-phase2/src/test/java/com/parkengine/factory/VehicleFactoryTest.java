package com.parkengine.factory;

import com.parkengine.enums.VehicleType;
import com.parkengine.model.Bike;
import com.parkengine.model.Car;
import com.parkengine.model.Truck;
import com.parkengine.model.Vehicle;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class VehicleFactoryTest {
    @Test
    void createsCorrectVehicleSubtype() {
        assertInstanceOf(Bike.class, VehicleFactory.createVehicle(VehicleType.BIKE, "mp04ab1234"));
        assertInstanceOf(Car.class, VehicleFactory.createVehicle(VehicleType.CAR, "mp04ab1234"));
        assertInstanceOf(Truck.class, VehicleFactory.createVehicle(VehicleType.TRUCK, "mp04ab1234"));
    }

    @Test
    void rejectsNullVehicleType() {
        assertThrows(NullPointerException.class, () -> VehicleFactory.createVehicle(null, "MP04AB1234"));
    }

    @Test
    void rejectsBlankVehicleNumber() {
        assertThrows(IllegalArgumentException.class,
                () -> VehicleFactory.createVehicle(VehicleType.CAR, "   "));
    }

    @Test
    void normalizesVehicleNumber() {
        Vehicle vehicle = VehicleFactory.createVehicle(VehicleType.CAR, " mp04ab1234 ");
        assertEquals("MP04AB1234", vehicle.getVehicleNumber());
    }
}
