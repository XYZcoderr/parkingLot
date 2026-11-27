package com.parkengine.gate;

import com.parkengine.validation.ParkingValidation;

/** Identifies a physical vehicle-entry terminal. Business orchestration lives in an application service. */
public record EntryGate(int gateNumber) {
    public EntryGate {
        ParkingValidation.requirePositive(gateNumber, "Entry gate number");
    }
}
