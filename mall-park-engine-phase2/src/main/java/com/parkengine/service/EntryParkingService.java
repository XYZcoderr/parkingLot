package com.parkengine.service;

import com.parkengine.exception.NoAvailableParkingSpotException;
import com.parkengine.exception.InvalidParkingInputException;
import com.parkengine.exception.ParkingResourceOwnershipException;
import com.parkengine.gate.EntryGate;
import com.parkengine.model.ParkingAllocation;
import com.parkengine.model.ParkingFloor;
import com.parkengine.model.ParkingSpot;
import com.parkengine.model.ParkingTicket;
import com.parkengine.model.Vehicle;
import com.parkengine.strategy.parking.ParkingStrategy;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** Application use case that coordinates vehicle admission and ticket creation. */
public final class EntryParkingService {
    private final List<ParkingFloor> floors;
    private final ParkingStrategy parkingStrategy;
    private final ParkingSessionStore sessionStore;
    private final int maximumAllocationAttempts;

    public EntryParkingService(
            List<ParkingFloor> floors,
            ParkingStrategy parkingStrategy,
            ParkingSessionStore sessionStore) {
        Objects.requireNonNull(floors, "Parking floors must not be null");
        this.floors = List.copyOf(floors);
        this.parkingStrategy = Objects.requireNonNull(parkingStrategy, "Parking strategy must not be null");
        this.sessionStore = Objects.requireNonNull(sessionStore, "Parking session store must not be null");

        Set<Integer> floorNumbers = new HashSet<>();
        int spotCount = 0;
        for (ParkingFloor floor : this.floors) {
            Objects.requireNonNull(floor, "Parking floor list must not contain null");
            if (!floorNumbers.add(floor.getFloorNumber())) {
                throw new InvalidParkingInputException("Duplicate floor number: " + floor.getFloorNumber());
            }
            spotCount += floor.getParkingSpots().size();
        }
        this.maximumAllocationAttempts = Math.max(1, spotCount + 1);
    }

    /**
     * Reserves the vehicle identity, selects a candidate, atomically claims it,
     * creates the ticket, and indexes the session. A lost spot race causes a fresh search.
     */
    public EntryParkingResult admitVehicle(Vehicle vehicle, EntryGate entryGate) {
        Objects.requireNonNull(vehicle, "Vehicle must not be null");
        Objects.requireNonNull(entryGate, "Entry gate must not be null");

        try (ParkingSessionStore.VehicleAdmissionReservation reservation =
                     sessionStore.reserveVehicle(vehicle.getVehicleNumber())) {
            for (int attempt = 0; attempt < maximumAllocationAttempts; attempt++) {
                ParkingAllocation allocation = parkingStrategy.findAllocation(floors, vehicle)
                        .orElseThrow(() -> new NoAvailableParkingSpotException(
                                "No compatible parking spot is available for vehicle "
                                        + vehicle.getVehicleNumber()));

                if (!floors.contains(allocation.floor())) {
                    throw new ParkingResourceOwnershipException(
                            "Parking strategy selected a floor outside this parking lot");
                }

                ParkingFloor floor = allocation.floor();
                ParkingSpot spot = allocation.spot();

                // This is the atomic check-and-claim operation. A false result means
                // another entry request won the race after strategy selection.
                if (!floor.tryOccupySpot(spot, vehicle)) {
                    continue;
                }

                try {
                    ParkingTicket ticket = new ParkingTicket(vehicle, floor, spot);
                    sessionStore.register(ticket, reservation);
                    return new EntryParkingResult(entryGate.gateNumber(), allocation, ticket);
                } catch (RuntimeException failure) {
                    try {
                        // The expected-vehicle check and release are atomic at the floor boundary.
                        // A stale compensation must never release a replacement vehicle.
                        floor.releaseSpot(spot, vehicle);
                    } catch (RuntimeException compensationFailure) {
                        failure.addSuppressed(compensationFailure);
                    }
                    throw failure;
                }
            }
        }

        throw new NoAvailableParkingSpotException(
                "No compatible parking spot could be claimed after concurrent allocation retries");
    }
}
