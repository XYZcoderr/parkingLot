package com.parkengine.service;

import com.parkengine.exception.ParkingSessionIntegrityException;
import com.parkengine.exception.VehicleAlreadyParkedException;
import com.parkengine.model.Bike;
import com.parkengine.model.BikeSpot;
import com.parkengine.model.ParkingFloor;
import com.parkengine.model.ParkingTicket;
import java.util.Collection;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ParkingSessionStoreTest {

    private ParkingTicket createTicket(String registration, int floorNumber, int spotNumber) {
        ParkingFloor floor = new ParkingFloor(floorNumber);
        BikeSpot spot = new BikeSpot(spotNumber);
        floor.addParkingSpot(spot);
        Bike vehicle = new Bike(registration);
        floor.occupySpot(spot, vehicle);
        return new ParkingTicket(vehicle, floor, spot);
    }

    @Test
    void registrationMakesTicketAndVehicleIndexesAvailableTogether() {
        ParkingSessionStore store = new ParkingSessionStore();
        ParkingTicket ticket = createTicket("MP04ST1001", 1, 101);

        store.register(ticket);

        assertSame(ticket, store.findByTicketNumber(ticket.getTicketNumber()).orElseThrow());
        assertSame(ticket, store.findByVehicleNumber("MP04ST1001").orElseThrow());
        assertEquals(1, store.size());
    }

    @Test
    void vehicleLookupUsesNormalizedRegistrationNumber() {
        ParkingSessionStore store = new ParkingSessionStore();
        ParkingTicket ticket = createTicket("MP04ST1002", 1, 102);
        store.register(ticket);

        assertSame(ticket, store.findByVehicleNumber("  mp04st1002  ").orElseThrow());
    }

    @Test
    void duplicateVehicleRegistrationDoesNotPartiallyUpdateIndexes() {
        ParkingSessionStore store = new ParkingSessionStore();
        ParkingTicket first = createTicket("MP04ST1003", 1, 103);
        ParkingTicket second = createTicket("mp04st1003", 2, 203);
        store.register(first);

        assertThrows(VehicleAlreadyParkedException.class, () -> store.register(second));

        assertEquals(1, store.size());
        assertSame(first, store.findByTicketNumber(first.getTicketNumber()).orElseThrow());
        assertSame(first, store.findByVehicleNumber("MP04ST1003").orElseThrow());
        assertTrue(store.findByTicketNumber(second.getTicketNumber()).isEmpty());
    }

    @Test
    void admissionReservationBlocksDirectRegistrationAndIsReleasedOnClose() {
        ParkingSessionStore store = new ParkingSessionStore();
        ParkingTicket ticket = createTicket("MP04ST1004", 1, 104);
        ParkingSessionStore.VehicleAdmissionReservation reservation =
                store.reserveVehicle(" mp04st1004 ");

        assertThrows(VehicleAlreadyParkedException.class, () -> store.register(ticket));
        reservation.close();

        assertDoesNotThrow(() -> store.register(ticket));
        assertEquals(1, store.size());
    }

    @Test
    void successfulRegistrationConsumesAdmissionReservation() {
        ParkingSessionStore store = new ParkingSessionStore();
        ParkingTicket ticket = createTicket("MP04ST1005", 1, 105);
        ParkingSessionStore.VehicleAdmissionReservation reservation =
                store.reserveVehicle("MP04ST1005");

        store.register(ticket, reservation);
        reservation.close();

        assertEquals(1, store.size());
        assertSame(ticket, store.findByVehicleNumber("MP04ST1005").orElseThrow());
        assertThrows(VehicleAlreadyParkedException.class,
                () -> store.reserveVehicle("MP04ST1005"));
    }

    @Test
    void reservationCannotRegisterTicketForAnotherVehicle() {
        ParkingSessionStore store = new ParkingSessionStore();
        ParkingTicket ticket = createTicket("MP04ST1007", 1, 107);
        ParkingSessionStore.VehicleAdmissionReservation reservation =
                store.reserveVehicle("MP04ST1006");

        try {
            assertThrows(ParkingSessionIntegrityException.class,
                    () -> store.register(ticket, reservation));
            assertEquals(0, store.size());
        } finally {
            reservation.close();
        }
    }

    @Test
    void removalDeletesBothIndexesForTheExactTicket() {
        ParkingSessionStore store = new ParkingSessionStore();
        ParkingTicket ticket = createTicket("MP04ST1008", 1, 108);
        store.register(ticket);

        store.remove(ticket);

        assertTrue(store.findByTicketNumber(ticket.getTicketNumber()).isEmpty());
        assertTrue(store.findByVehicleNumber("MP04ST1008").isEmpty());
        assertEquals(0, store.size());
    }

    @Test
    void findAllReturnsAnImmutablePointInTimeSnapshot() {
        ParkingSessionStore store = new ParkingSessionStore();
        ParkingTicket ticket = createTicket("MP04ST1009", 1, 109);
        store.register(ticket);
        Collection<ParkingTicket> snapshot = store.findAll();

        assertEquals(1, snapshot.size());
        assertThrows(UnsupportedOperationException.class, snapshot::clear);
        assertEquals(1, store.size());
    }

    @Test
    void vehicleLookupRejectsBlankRegistration() {
        ParkingSessionStore store = new ParkingSessionStore();

        assertThrows(IllegalArgumentException.class,
                () -> store.findByVehicleNumber("   "));
    }
}
