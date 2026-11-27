package com.parkengine.model;

import com.parkengine.enums.SpotType;
import com.parkengine.exception.ParkingResourceOwnershipException;
import com.parkengine.exception.ParkingSpotUnavailableException;
import com.parkengine.validation.ParkingValidation;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.locks.ReentrantLock;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Manages one floor's spots and observers. A floor lock protects its collections
 * and coordinates allocation/release operations. Observer callbacks run outside the lock.
 */
public class ParkingFloor {
    private static final Logger LOGGER = Logger.getLogger(ParkingFloor.class.getName());

    private final int floorNumber;
    private final List<ParkingSpot> parkingSpots = new ArrayList<>();
    private final Set<Integer> registeredSpotNumbers = new LinkedHashSet<>();
    private final Set<ParkingSpot> registeredSpotInstances =
            Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<ParkingObserver> observers = new LinkedHashSet<>();
    private final ReentrantLock lock = new ReentrantLock();

    public ParkingFloor(int floorNumber) {
        this.floorNumber = ParkingValidation.requirePositive(floorNumber, "Floor number");
    }

    public int getFloorNumber() {
        return floorNumber;
    }

    /** Registers a spot once; spot numbers must be unique within this floor. */
    public void addParkingSpot(ParkingSpot spot) {
        Objects.requireNonNull(spot, "Parking spot must not be null");
        lock.lock();
        try {
            if (registeredSpotNumbers.contains(spot.getSpotNumber())) {
                throw new ParkingResourceOwnershipException(
                        "Spot number " + spot.getSpotNumber() + " is already registered on floor " + floorNumber);
            }
            if (registeredSpotInstances.contains(spot)) {
                throw new ParkingResourceOwnershipException("This parking spot instance is already registered");
            }
            // assignToFloor is synchronized too, preventing the same instance being claimed by two floors.
            spot.assignToFloor(this);
            parkingSpots.add(spot);
            registeredSpotNumbers.add(spot.getSpotNumber());
            registeredSpotInstances.add(spot);
        } finally {
            lock.unlock();
        }
    }

    /** Returns an immutable point-in-time snapshot. */
    public List<ParkingSpot> getParkingSpots() {
        lock.lock();
        try {
            return List.copyOf(parkingSpots);
        } finally {
            lock.unlock();
        }
    }

    public boolean addObserver(ParkingObserver observer) {
        Objects.requireNonNull(observer, "Parking observer must not be null");
        lock.lock();
        try {
            return observers.add(observer);
        } finally {
            lock.unlock();
        }
    }

    public boolean removeObserver(ParkingObserver observer) {
        Objects.requireNonNull(observer, "Parking observer must not be null");
        lock.lock();
        try {
            return observers.remove(observer);
        } finally {
            lock.unlock();
        }
    }

    private void notifyObservers(List<ParkingObserver> snapshot) {
        for (ParkingObserver observer : snapshot) {
            try {
                observer.update();
            } catch (RuntimeException exception) {
                LOGGER.log(Level.WARNING,
                        "Parking observer failed while updating floor " + floorNumber, exception);
            }
        }
    }

    /**
     * Finds a candidate only; this method does not reserve it. The subsequent
     * tryOccupySpot operation is the atomic claim boundary.
     */
    public ParkingSpot findAvailableSpot(Vehicle vehicle) {
        Objects.requireNonNull(vehicle, "Vehicle must not be null");
        lock.lock();
        try {
            for (ParkingSpot spot : parkingSpots) {
                if (!spot.isOccupied() && spot.canFitVehicle(vehicle)) {
                    return spot;
                }
            }
            return null;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Atomically verifies ownership and claims the spot. Returns false if another
     * request occupied the candidate after it was discovered.
     */
    public boolean tryOccupySpot(ParkingSpot spot, Vehicle vehicle) {
        Objects.requireNonNull(vehicle, "Vehicle must not be null");
        List<ParkingObserver> snapshot;
        lock.lock();
        try {
            requireOwnedSpot(spot);
            if (!spot.tryParkVehicle(vehicle)) {
                return false;
            }
            snapshot = List.copyOf(observers);
        } finally {
            lock.unlock();
        }
        notifyObservers(snapshot);
        return true;
    }

    /** Occupies a spot or throws when another request has already claimed it. */
    public void occupySpot(ParkingSpot spot, Vehicle vehicle) {
        if (!tryOccupySpot(spot, vehicle)) {
            throw new ParkingSpotUnavailableException(
                    "Parking spot " + spot.getSpotNumber() + " was claimed by another request");
        }
    }

    public void releaseSpot(ParkingSpot spot) {
        List<ParkingObserver> snapshot;
        lock.lock();
        try {
            requireOwnedSpot(spot);
            spot.removeVehicle();
            snapshot = List.copyOf(observers);
        } finally {
            lock.unlock();
        }
        notifyObservers(snapshot);
    }

    /**
     * Releases a spot only if the expected vehicle still occupies it.
     * The identity check and removal happen under the floor lock, preventing
     * a stale exit or compensation operation from removing a replacement vehicle.
     * Returns false when the spot is already empty, allowing safe recovery retries.
     */
    public boolean releaseSpot(ParkingSpot spot, Vehicle expectedVehicle) {
        Objects.requireNonNull(expectedVehicle, "Expected vehicle must not be null");
        List<ParkingObserver> snapshot;
        lock.lock();
        try {
            requireOwnedSpot(spot);
            if (!spot.removeVehicle(expectedVehicle)) {
                return false;
            }
            snapshot = List.copyOf(observers);
        } finally {
            lock.unlock();
        }
        notifyObservers(snapshot);
        return true;
    }

    private void requireOwnedSpot(ParkingSpot spot) {
        Objects.requireNonNull(spot, "Parking spot must not be null");
        if (!registeredSpotInstances.contains(spot) || !spot.belongsToFloor(this)) {
            throw new ParkingResourceOwnershipException(
                    "Parking spot " + spot.getSpotNumber() + " does not belong to floor " + floorNumber);
        }
    }

    public int getAvailableCount(SpotType type) {
        Objects.requireNonNull(type, "Spot type must not be null");
        lock.lock();
        try {
            int count = 0;
            for (ParkingSpot spot : parkingSpots) {
                if (spot.getSpotType() == type && !spot.isOccupied()) {
                    count++;
                }
            }
            return count;
        } finally {
            lock.unlock();
        }
    }

    public void displayFloor() {
        List<ParkingSpot> snapshot = getParkingSpots();
        System.out.println();
        System.out.println("Floor : " + floorNumber);
        for (ParkingSpot spot : snapshot) {
            spot.display();
        }
    }
}
