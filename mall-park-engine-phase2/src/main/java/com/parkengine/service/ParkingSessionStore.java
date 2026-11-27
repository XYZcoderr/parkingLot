package com.parkengine.service;

import com.parkengine.exception.ParkingSessionIntegrityException;
import com.parkengine.exception.VehicleAlreadyParkedException;
import com.parkengine.enums.TicketStatus;
import com.parkengine.model.ParkingTicket;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Thread-safe in-memory index of active visits. Both ticket indexes are updated
 * under one write lock so readers never observe a half-updated registration.
 */
public final class ParkingSessionStore {
    private final Map<Long, ParkingTicket> ticketsByNumber = new LinkedHashMap<>();
    private final Map<String, ParkingTicket> ticketsByVehicleNumber = new LinkedHashMap<>();
    private final Map<String, Object> admissionReservations = new LinkedHashMap<>();
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();

    /**
     * Reserves one vehicle identity while an entry request allocates and creates
     * its ticket. Close releases an unconsumed reservation; registration consumes it.
     */
    public final class VehicleAdmissionReservation implements AutoCloseable {
        private final String vehicleNumber;
        private final Object token;
        private boolean completed;

        private VehicleAdmissionReservation(String vehicleNumber, Object token) {
            this.vehicleNumber = vehicleNumber;
            this.token = token;
        }

        public String vehicleNumber() {
            return vehicleNumber;
        }

        @Override
        public void close() {
            lock.writeLock().lock();
            try {
                if (!completed && admissionReservations.get(vehicleNumber) == token) {
                    admissionReservations.remove(vehicleNumber);
                }
                completed = true;
            } finally {
                lock.writeLock().unlock();
            }
        }
    }

    /** Claims a vehicle registration number before doing the more expensive entry workflow. */
    public VehicleAdmissionReservation reserveVehicle(String vehicleNumber) {
        String normalized = normalizeVehicleNumber(vehicleNumber);
        lock.writeLock().lock();
        try {
            if (ticketsByVehicleNumber.containsKey(normalized)
                    || admissionReservations.containsKey(normalized)) {
                throw new VehicleAlreadyParkedException(
                        "Vehicle already has an active or in-progress parking admission: " + normalized);
            }
            Object token = new Object();
            admissionReservations.put(normalized, token);
            return new VehicleAdmissionReservation(normalized, token);
        } finally {
            lock.writeLock().unlock();
        }
    }

    /** Registers a ticket while consuming the matching admission reservation. */
    public void register(ParkingTicket ticket, VehicleAdmissionReservation reservation) {
        Objects.requireNonNull(ticket, "Parking ticket must not be null");
        Objects.requireNonNull(reservation, "Admission reservation must not be null");
        String vehicleNumber = ticket.getVehicle().getVehicleNumber();

        lock.writeLock().lock();
        try {
            if (!reservation.vehicleNumber.equals(vehicleNumber)
                    || reservation.completed
                    || admissionReservations.get(vehicleNumber) != reservation.token) {
                throw new ParkingSessionIntegrityException(
                        "Ticket registration does not own the vehicle admission reservation");
            }
            registerIndexes(ticket, vehicleNumber);
            admissionReservations.remove(vehicleNumber);
            reservation.completed = true;
        } finally {
            lock.writeLock().unlock();
        }
    }

    /** Direct registration for fixtures and controlled callers without an admission workflow. */
    public void register(ParkingTicket ticket) {
        Objects.requireNonNull(ticket, "Parking ticket must not be null");
        String vehicleNumber = ticket.getVehicle().getVehicleNumber();
        lock.writeLock().lock();
        try {
            if (admissionReservations.containsKey(vehicleNumber)) {
                throw new VehicleAlreadyParkedException(
                        "Vehicle admission is already in progress: " + vehicleNumber);
            }
            registerIndexes(ticket, vehicleNumber);
        } finally {
            lock.writeLock().unlock();
        }
    }

    private void registerIndexes(ParkingTicket ticket, String vehicleNumber) {
        if (ticket.getStatus() != TicketStatus.ACTIVE) {
            throw new ParkingSessionIntegrityException(
                    "Only an active parking ticket can be registered");
        }
        if (ticketsByNumber.containsKey(ticket.getTicketNumber())) {
            throw new ParkingSessionIntegrityException(
                    "Ticket number is already registered: " + ticket.getTicketNumber());
        }
        if (ticketsByVehicleNumber.containsKey(vehicleNumber)) {
            throw new VehicleAlreadyParkedException(
                    "Vehicle already has an active parking ticket: " + vehicleNumber);
        }
        // Both writes occur under the same lock: readers see either neither or both indexes.
        ticketsByNumber.put(ticket.getTicketNumber(), ticket);
        ticketsByVehicleNumber.put(vehicleNumber, ticket);
    }

    public Optional<ParkingTicket> findByTicketNumber(long ticketNumber) {
        lock.readLock().lock();
        try {
            return Optional.ofNullable(ticketsByNumber.get(ticketNumber));
        } finally {
            lock.readLock().unlock();
        }
    }

    public Optional<ParkingTicket> findByVehicleNumber(String vehicleNumber) {
        String normalized = normalizeVehicleNumber(vehicleNumber);
        lock.readLock().lock();
        try {
            return Optional.ofNullable(ticketsByVehicleNumber.get(normalized));
        } finally {
            lock.readLock().unlock();
        }
    }

    /** Removes both indexes only when they still point to this exact ticket. */
    public void remove(ParkingTicket ticket) {
        Objects.requireNonNull(ticket, "Parking ticket must not be null");
        lock.writeLock().lock();
        try {
            ParkingTicket indexedByNumber = ticketsByNumber.get(ticket.getTicketNumber());
            ParkingTicket indexedByVehicle = ticketsByVehicleNumber.get(ticket.getVehicle().getVehicleNumber());
            if (indexedByNumber != ticket || indexedByVehicle != ticket) {
                throw new ParkingSessionIntegrityException(
                        "Parking session indexes do not consistently reference this ticket");
            }
            ticketsByNumber.remove(ticket.getTicketNumber());
            ticketsByVehicleNumber.remove(ticket.getVehicle().getVehicleNumber());
        } finally {
            lock.writeLock().unlock();
        }
    }

    public Collection<ParkingTicket> findAll() {
        lock.readLock().lock();
        try {
            return List.copyOf(ticketsByNumber.values());
        } finally {
            lock.readLock().unlock();
        }
    }

    public int size() {
        lock.readLock().lock();
        try {
            return ticketsByNumber.size();
        } finally {
            lock.readLock().unlock();
        }
    }

    private static String normalizeVehicleNumber(String vehicleNumber) {
        Objects.requireNonNull(vehicleNumber, "Vehicle number must not be null");
        String normalized = vehicleNumber.trim().toUpperCase(java.util.Locale.ROOT);
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("Vehicle number must not be blank");
        }
        return normalized;
    }
}
