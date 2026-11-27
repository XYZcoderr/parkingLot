package com.parkengine.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ParkingSpotTest {
    @Test
    void acceptsCompatibleVehicleAndBecomesOccupied() {
        ParkingSpot spot = new BikeSpot(1);
        Vehicle bike = new Bike("MP04AB1234");

        spot.parkVehicle(bike);

        assertTrue(spot.isOccupied());
        assertSame(bike, spot.getVehicle());
    }

    @Test
    void rejectsIncompatibleVehicleWithoutChangingState() {
        ParkingSpot spot = new BikeSpot(1);

        assertThrows(IllegalArgumentException.class,
                () -> spot.parkVehicle(new Car("MP04CD5678")));
        assertFalse(spot.isOccupied());
        assertNull(spot.getVehicle());
    }

    @Test
    void rejectsNullVehicle() {
        ParkingSpot spot = new BikeSpot(1);
        assertThrows(NullPointerException.class, () -> spot.parkVehicle(null));
        assertFalse(spot.isOccupied());
    }

    @Test
    void rejectsParkingIntoOccupiedSpot() {
        ParkingSpot spot = new BikeSpot(1);
        spot.parkVehicle(new Bike("MP04AB1234"));

        assertThrows(IllegalStateException.class,
                () -> spot.parkVehicle(new Bike("MP04CD5678")));
    }

    @Test
    void removeVehicleReturnsTheActualVehicleAndMakesSpotAvailable() {
        ParkingSpot spot = new CarSpot(2);
        Vehicle car = new Car("MP04AB1234");
        spot.parkVehicle(car);

        Vehicle removed = spot.removeVehicle();

        assertSame(car, removed);
        assertFalse(spot.isOccupied());
        assertNull(spot.getVehicle());
    }

    @Test
    void rejectsRemovingFromEmptySpot() {
        ParkingSpot spot = new TruckSpot(3);
        assertThrows(IllegalStateException.class, spot::removeVehicle);
    }

    @Test
    void rejectsNonPositiveSpotNumber() {
        assertThrows(IllegalArgumentException.class, () -> new BikeSpot(0));
        assertThrows(IllegalArgumentException.class, () -> new BikeSpot(-1));
    }

    @Test
    void everySpotTypeRejectsNullInCompatibilityCheck() {
        assertFalse(new BikeSpot(1).canFitVehicle(null));
        assertFalse(new CarSpot(2).canFitVehicle(null));
        assertFalse(new TruckSpot(3).canFitVehicle(null));
    }
}
