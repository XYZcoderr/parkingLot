package com.parkengine.model;

import com.parkengine.enums.SpotType;
import com.parkengine.exception.ParkingResourceOwnershipException;
import com.parkengine.exception.ParkingSpotUnavailableException;
import com.parkengine.exception.VehicleNotCompatibleWithSpotException;
import com.parkengine.exception.VehicleNotOccupyingSpotException;
import com.parkengine.validation.ParkingValidation;
import java.util.Objects;

/** Base domain object for a parking spot. Individual occupancy changes are atomic. */
public abstract class ParkingSpot {
    private final int spotNumber;
    private final SpotType spotType;
    /* The vehicle reference is the single source of truth for occupancy. */
    private Vehicle vehicle;
    /* A physical spot belongs to exactly one floor for its lifetime. */
    private ParkingFloor owningFloor;

    protected ParkingSpot(int spotNumber, SpotType spotType) {
        this.spotNumber = ParkingValidation.requirePositive(spotNumber, "Spot number");
        this.spotType = Objects.requireNonNull(spotType, "Spot type must not be null");
    }

    public final int getSpotNumber() {
        return spotNumber;
    }

    public final SpotType getSpotType() {
        return spotType;
    }

    public final synchronized boolean isOccupied() {
        return vehicle != null;
    }

    public final synchronized Vehicle getVehicle() {
        return vehicle;
    }

    /** Claims this spot for one floor. Synchronization protects cross-floor registration races. */
    final synchronized void assignToFloor(ParkingFloor floor) {
        Objects.requireNonNull(floor, "Parking floor must not be null");
        if (owningFloor != null && owningFloor != floor) {
            throw new ParkingResourceOwnershipException(
                    "Parking spot " + spotNumber + " already belongs to floor "
                            + owningFloor.getFloorNumber());
        }
        if (owningFloor == floor) {
            throw new ParkingResourceOwnershipException(
                    "Parking spot " + spotNumber + " is already registered on this floor");
        }
        owningFloor = floor;
    }

    final synchronized boolean belongsToFloor(ParkingFloor floor) {
        return owningFloor == floor;
    }

    /** Parks a compatible vehicle. The method is atomic for direct callers as well. */
    final synchronized void parkVehicle(Vehicle vehicle) {
        Objects.requireNonNull(vehicle, "Vehicle must not be null");
        if (this.vehicle != null) {
            throw new ParkingSpotUnavailableException("Parking spot " + spotNumber + " is already occupied");
        }
        if (!canFitVehicle(vehicle)) {
            throw new VehicleNotCompatibleWithSpotException(
                    "Spot " + spotNumber + " of type " + spotType
                            + " cannot accommodate vehicle type " + vehicle.getVehicleType());
        }
        this.vehicle = vehicle;
    }

    /**
     * Atomic non-throwing occupancy claim used by ParkingFloor after it has
     * validated ownership under the floor lock. Returns false if already occupied.
     */
    final synchronized boolean tryParkVehicle(Vehicle vehicle) {
        Objects.requireNonNull(vehicle, "Vehicle must not be null");
        if (this.vehicle != null) {
            return false;
        }
        if (!canFitVehicle(vehicle)) {
            throw new VehicleNotCompatibleWithSpotException(
                    "Spot " + spotNumber + " of type " + spotType
                            + " cannot accommodate vehicle type " + vehicle.getVehicleType());
        }
        this.vehicle = vehicle;
        return true;
    }

    /** Removes and returns the vehicle that was occupying this spot. */
    final synchronized Vehicle removeVehicle() {
        if (vehicle == null) {
            throw new ParkingSpotUnavailableException("Parking spot " + spotNumber + " is already empty");
        }
        Vehicle removedVehicle = vehicle;
        vehicle = null;
        return removedVehicle;
    }

    /**
     * Releases the spot only when the expected vehicle still occupies it.
     * Returns false when the spot is already empty and never removes a replacement vehicle.
     */
    final synchronized boolean removeVehicle(Vehicle expectedVehicle) {
        Objects.requireNonNull(expectedVehicle, "Expected vehicle must not be null");
        if (vehicle == null) {
            return false;
        }
        if (vehicle != expectedVehicle) {
            throw new VehicleNotOccupyingSpotException(
                    "Vehicle " + expectedVehicle.getVehicleNumber()
                            + " is not occupying parking spot " + spotNumber);
        }
        vehicle = null;
        return true;
    }

    /** Returns whether this spot can accommodate the supplied vehicle. */
    public abstract boolean canFitVehicle(Vehicle vehicle);

    public void display() {
        Vehicle currentVehicle = getVehicle();
        System.out.println(" Spot : " + spotNumber + " [" + spotType + "]");
        if (currentVehicle != null) {
            System.out.println("Occupied by : " + currentVehicle.getVehicleNumber());
        } else {
            System.out.println("Spot is available");
        }
    }
}
