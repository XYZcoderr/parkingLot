package com.parkengine.service;

import com.parkengine.validation.ParkingValidation;

import com.parkengine.model.ParkingAllocation;
import com.parkengine.model.ParkingTicket;
import java.util.Objects;

/** Result of admitting a vehicle through a particular entry gate. */
public record EntryParkingResult(int gateNumber, ParkingAllocation allocation, ParkingTicket ticket) {
    public EntryParkingResult {
        ParkingValidation.requirePositive(gateNumber, "Entry gate number");
        Objects.requireNonNull(allocation, "Parking allocation must not be null");
        Objects.requireNonNull(ticket, "Parking ticket must not be null");
    }
}
