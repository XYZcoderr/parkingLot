package com.parkengine.observer;

import com.parkengine.model.BikeSpot;
import com.parkengine.model.ParkingFloor;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ParkingDisplayBoardTest {
    @Test
    void rejectsNullFloor() {
        assertThrows(NullPointerException.class, () -> new ParkingDisplayBoard(null));
    }

    @Test
    void rendersCurrentAvailabilityWhenUpdated() {
        ParkingFloor floor = new ParkingFloor(1);
        floor.addParkingSpot(new BikeSpot(1));
        ParkingDisplayBoard board = new ParkingDisplayBoard(floor);
        assertDoesNotThrow(board::update);
    }
}
