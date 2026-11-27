package com.parkengine.gate;

import com.parkengine.validation.ParkingValidation;

/** Identifies a physical vehicle-exit terminal. Business orchestration lives in an application service. */
public record ExitGate(int gateNumber) {
    public ExitGate {
        ParkingValidation.requirePositive(gateNumber, "Exit gate number");
    }
}
