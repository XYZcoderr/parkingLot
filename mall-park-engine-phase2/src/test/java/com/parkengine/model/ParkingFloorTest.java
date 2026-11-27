package com.parkengine.model;

import com.parkengine.enums.SpotType;
import com.parkengine.exception.VehicleNotOccupyingSpotException;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ParkingFloorTest {
    @Test
    void rejectsNonPositiveFloorNumber() {
        assertThrows(IllegalArgumentException.class, () -> new ParkingFloor(0));
        assertThrows(IllegalArgumentException.class, () -> new ParkingFloor(-1));
    }

    @Test
    void rejectsNullSpot() {
        ParkingFloor floor = new ParkingFloor(1);
        assertThrows(NullPointerException.class, () -> floor.addParkingSpot(null));
    }

    @Test
    void rejectsDuplicateSpotNumberEvenForDifferentInstances() {
        ParkingFloor floor = new ParkingFloor(1);
        floor.addParkingSpot(new BikeSpot(1));
        assertThrows(IllegalArgumentException.class, () -> floor.addParkingSpot(new CarSpot(1)));
    }

    @Test
    void rejectsRegisteringSameSpotInstanceTwice() {
        ParkingFloor floor = new ParkingFloor(1);
        ParkingSpot spot = new BikeSpot(1);
        floor.addParkingSpot(spot);
        assertThrows(IllegalArgumentException.class, () -> floor.addParkingSpot(spot));
    }

    @Test
    void exposesImmutableSnapshotOfSpots() {
        ParkingFloor floor = new ParkingFloor(1);
        floor.addParkingSpot(new BikeSpot(1));
        List<ParkingSpot> snapshot = floor.getParkingSpots();
        assertEquals(1, snapshot.size());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.add(new CarSpot(2)));
    }

    @Test
    void spotFromAnotherFloorCannotBeOccupiedOrReleased() {
        ParkingFloor firstFloor = new ParkingFloor(1);
        ParkingFloor secondFloor = new ParkingFloor(2);
        ParkingSpot spot = new BikeSpot(1);
        firstFloor.addParkingSpot(spot);
        assertThrows(IllegalArgumentException.class,
                () -> secondFloor.occupySpot(spot, new Bike("MP04AB1234")));
        assertThrows(IllegalArgumentException.class, () -> secondFloor.releaseSpot(spot));
        assertFalse(spot.isOccupied());
    }

    @Test
    void sameSpotInstanceCannotBeRegisteredOnTwoFloors() {
        ParkingFloor firstFloor = new ParkingFloor(1);
        ParkingFloor secondFloor = new ParkingFloor(2);
        ParkingSpot spot = new BikeSpot(1);

        firstFloor.addParkingSpot(spot);

        assertThrows(IllegalArgumentException.class, () -> secondFloor.addParkingSpot(spot));
        assertEquals(1, firstFloor.getParkingSpots().size());
        assertTrue(secondFloor.getParkingSpots().isEmpty());
        assertThrows(IllegalArgumentException.class,
                () -> secondFloor.occupySpot(spot, new Bike("MP04AB1234")));
    }

    @Test
    void onlySuccessfulStateChangesNotifyObservers() {
        ParkingFloor floor = new ParkingFloor(1);
        ParkingSpot spot = new BikeSpot(1);
        floor.addParkingSpot(spot);
        AtomicInteger updates = new AtomicInteger();
        floor.addObserver(updates::incrementAndGet);
        floor.occupySpot(spot, new Bike("MP04AB1234"));
        assertEquals(1, updates.get());
        floor.releaseSpot(spot);
        assertEquals(2, updates.get());
        assertThrows(IllegalStateException.class, () -> floor.releaseSpot(spot));
        assertEquals(2, updates.get());
    }

    @Test
    void observerRegistrationRejectsNullAndDuplicateAndSupportsRemoval() {
        ParkingFloor floor = new ParkingFloor(1);
        ParkingObserver observer = () -> { };
        assertThrows(NullPointerException.class, () -> floor.addObserver(null));
        assertTrue(floor.addObserver(observer));
        assertFalse(floor.addObserver(observer));
        assertTrue(floor.removeObserver(observer));
        assertFalse(floor.removeObserver(observer));
        assertThrows(NullPointerException.class, () -> floor.removeObserver(null));
    }

    @Test
    void failingObserverDoesNotPreventOtherObserversFromBeingNotified() {
        ParkingFloor floor = new ParkingFloor(1);
        ParkingSpot spot = new BikeSpot(1);
        floor.addParkingSpot(spot);
        AtomicInteger successfulUpdates = new AtomicInteger();
        floor.addObserver(() -> { throw new IllegalStateException("Display unavailable"); });
        floor.addObserver(successfulUpdates::incrementAndGet);
        assertDoesNotThrow(() -> floor.occupySpot(spot, new Bike("MP04AB1234")));
        assertEquals(1, successfulUpdates.get());
    }

    @Test
    void observerCanUnregisterItselfDuringNotification() {
        ParkingFloor floor = new ParkingFloor(1);
        ParkingSpot spot = new BikeSpot(1);
        floor.addParkingSpot(spot);
        AtomicInteger updates = new AtomicInteger();
        ParkingObserver[] observer = new ParkingObserver[1];
        observer[0] = () -> {
            updates.incrementAndGet();
            floor.removeObserver(observer[0]);
        };
        floor.addObserver(observer[0]);
        floor.occupySpot(spot, new Bike("MP04AB1234"));
        floor.releaseSpot(spot);
        assertEquals(1, updates.get());
    }


    @Test
    void conditionalReleaseNeverRemovesAReplacementVehicle() {
        ParkingFloor floor = new ParkingFloor(1);
        ParkingSpot spot = new BikeSpot(1);
        floor.addParkingSpot(spot);
        Vehicle originalVehicle = new Bike("MP04AB1001");
        Vehicle replacementVehicle = new Bike("MP04AB1002");

        floor.occupySpot(spot, originalVehicle);
        assertTrue(floor.releaseSpot(spot, originalVehicle));
        floor.occupySpot(spot, replacementVehicle);

        assertThrows(VehicleNotOccupyingSpotException.class,
                () -> floor.releaseSpot(spot, originalVehicle));
        assertSame(replacementVehicle, spot.getVehicle());

        assertTrue(floor.releaseSpot(spot, replacementVehicle));
        assertFalse(floor.releaseSpot(spot, replacementVehicle));
        assertFalse(spot.isOccupied());
    }

    @Test
    void countsAvailableSpotsByTypeAndRejectsNullType() {
        ParkingFloor floor = new ParkingFloor(1);
        floor.addParkingSpot(new BikeSpot(1));
        floor.addParkingSpot(new BikeSpot(2));
        floor.addParkingSpot(new CarSpot(3));
        floor.occupySpot(floor.getParkingSpots().get(0), new Bike("MP04AB1234"));
        assertEquals(1, floor.getAvailableCount(SpotType.BIKE));
        assertEquals(1, floor.getAvailableCount(SpotType.CAR));
        assertThrows(NullPointerException.class, () -> floor.getAvailableCount(null));
    }
}
