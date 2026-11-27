package com.parkengine.model;

import com.parkengine.enums.PaymentStatus;
import com.parkengine.exception.InvalidParkingInputException;
import java.util.Objects;
import java.util.Optional;

/** Immutable result returned by a payment strategy. */
public record PaymentResult(
        PaymentStatus status,
        String transactionReference,
        String message) {

    public PaymentResult {
        Objects.requireNonNull(status, "Payment status must not be null");
        Objects.requireNonNull(message, "Payment message must not be null");
        if (transactionReference != null && transactionReference.isBlank()) {
            throw new InvalidParkingInputException("Transaction reference must not be blank");
        }
    }

    public static PaymentResult success(String reference, String message) {
        return new PaymentResult(PaymentStatus.SUCCESS, reference, message);
    }

    public static PaymentResult failed(String message) {
        return new PaymentResult(PaymentStatus.FAILED, null, message);
    }

    public static PaymentResult pending(String reference, String message) {
        return new PaymentResult(PaymentStatus.PENDING, reference, message);
    }

    public Optional<String> reference() {
        return Optional.ofNullable(transactionReference);
    }

    public boolean isSuccessful() {
        return status == PaymentStatus.SUCCESS;
    }
}
