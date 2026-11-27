package com.parkengine.strategy.parking;

import com.parkengine.model.Bike;
import com.parkengine.model.BikeSpot;
import com.parkengine.model.Car;
import com.parkengine.model.CarSpot;
import com.parkengine.model.ParkingAllocation;
import com.parkengine.model.ParkingFloor;
import com.parkengine.model.ParkingSpot;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FirstAvailableParkingStrategyTest {

    private final ParkingStrategy strategy = new FirstAvailableParkingStrategy();

    @Test
    void selectsFirstCompatibleSpotFromFirstEligibleFloor() {
        ParkingFloor firstFloor = new ParkingFloor(1);
        ParkingSpot firstCarSpot = new CarSpot(101);
        firstFloor.addParkingSpot(firstCarSpot);

        ParkingFloor secondFloor = new ParkingFloor(2);
        ParkingSpot secondCarSpot = new CarSpot(201);
        secondFloor.addParkingSpot(secondCarSpot);

        Optional<ParkingAllocation> result = strategy.findAllocation(
                List.of(firstFloor, secondFloor), new Car("MP04AB1234"));

        assertTrue(result.isPresent());
        assertSame(firstFloor, result.get().floor());
        assertSame(firstCarSpot, result.get().spot());
    }

    @Test
    void skipsOccupiedAndIncompatibleSpots() {
        ParkingFloor floor = new ParkingFloor(1);
        ParkingSpot occupiedBikeSpot = new BikeSpot(101);
        ParkingSpot incompatibleCarSpot = new CarSpot(102);
        ParkingSpot availableBikeSpot = new BikeSpot(103);
        floor.addParkingSpot(occupiedBikeSpot);
        floor.addParkingSpot(incompatibleCarSpot);
        floor.addParkingSpot(availableBikeSpot);
        floor.occupySpot(occupiedBikeSpot, new Bike("MP04AB0001"));

        Optional<ParkingAllocation> result = strategy.findAllocation(
                List.of(floor), new Bike("MP04AB0002"));

        assertTrue(result.isPresent());
        assertSame(availableBikeSpot, result.get().spot());
    }

    @Test
    void returnsEmptyWhenThereAreNoFloors() {
        assertTrue(strategy.findAllocation(List.of(), new Bike("MP04AB1234")).isEmpty());
    }

    @Test
    void returnsEmptyWhenNoCompatibleSpotExists() {
        ParkingFloor floor = new ParkingFloor(1);
        floor.addParkingSpot(new CarSpot(101));

        assertTrue(strategy.findAllocation(
                List.of(floor), new Bike("MP04AB1234")).isEmpty());
    }

    @Test
    void returnsFloorAndSpotTogetherWithoutOccupyingSpot() {
        ParkingFloor floor = new ParkingFloor(1);
        ParkingSpot spot = new BikeSpot(101);
        floor.addParkingSpot(spot);

        ParkingAllocation allocation = strategy.findAllocation(
                List.of(floor), new Bike("MP04AB1234")).orElseThrow();

        assertSame(floor, allocation.floor());
        assertSame(spot, allocation.spot());
        assertFalse(spot.isOccupied(), "Selection must not mutate spot occupancy");
    }

    @Test
    void rejectsNullFloorListAndNullVehicle() {
        assertThrows(NullPointerException.class,
                () -> strategy.findAllocation(null, new Bike("MP04AB1234")));
        assertThrows(NullPointerException.class,
                () -> strategy.findAllocation(List.of(), null));
    }

    @Test
    void rejectsNullFloorInsideFloorList() {
        assertThrows(NullPointerException.class,
                () -> strategy.findAllocation(java.util.Arrays.asList((ParkingFloor) null),
                        new Bike("MP04AB1234")));
    }

    @Test
    void allocationRejectsSpotThatDoesNotBelongToSuppliedFloor() {
        ParkingFloor firstFloor = new ParkingFloor(1);
        ParkingFloor secondFloor = new ParkingFloor(2);
        ParkingSpot spot = new BikeSpot(101);
        firstFloor.addParkingSpot(spot);

        assertThrows(IllegalArgumentException.class,
                () -> new ParkingAllocation(secondFloor, spot));
    }

    @Test
    void strategyContractCanBeReplacedByAnotherPolicy() {
        ParkingStrategy noAllocationPolicy = (floors, vehicle) -> Optional.empty();

        assertTrue(noAllocationPolicy.findAllocation(
                List.of(new ParkingFloor(1)), new Bike("MP04AB1234")).isEmpty());
    }
}
