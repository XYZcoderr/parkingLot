package com.parkengine.service;

import com.parkengine.validation.ParkingValidation;

import com.parkengine.model.ParkingBill;
import com.parkengine.model.ParkingTicket;
import com.parkengine.model.PaymentResult;
import java.util.Objects;
import java.util.Optional;

/** Describes the outcome of an exit request, including unsuccessful or pending payment. */
public record ExitParkingResult(
        int gateNumber,
        ParkingTicket ticket,
        ParkingBill bill,
        PaymentResult paymentResult,
        boolean completed) {

    public ExitParkingResult {
        ParkingValidation.requirePositive(gateNumber, "Exit gate number");
        Objects.requireNonNull(ticket, "Parking ticket must not be null");
        Objects.requireNonNull(bill, "Parking bill must not be null");
    }

    public Optional<PaymentResult> paymentOutcome() {
        return Optional.ofNullable(paymentResult);
    }
}
