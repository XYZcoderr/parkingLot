package com.parkengine.observer;

import com.parkengine.enums.SpotType;
import com.parkengine.model.ParkingFloor;
import com.parkengine.model.ParkingObserver;
import java.util.Objects;

/** Displays the current availability of one parking floor. */
public final class ParkingDisplayBoard implements ParkingObserver {
    private final ParkingFloor floor;

    public ParkingDisplayBoard(ParkingFloor floor) {
        this.floor = Objects.requireNonNull(floor, "Parking floor must not be null");
    }

    @Override
    public void update() {
        System.out.println();
        System.out.println("--------- Display Board ---------");
        System.out.println("Floor : " + floor.getFloorNumber());
        System.out.println("Available Bike spots : " + floor.getAvailableCount(SpotType.BIKE));
        System.out.println("Available Car spots : " + floor.getAvailableCount(SpotType.CAR));
        System.out.println("Available Truck spots : " + floor.getAvailableCount(SpotType.TRUCK));
        System.out.println("---------------------------------");
        System.out.println();
    }
}
