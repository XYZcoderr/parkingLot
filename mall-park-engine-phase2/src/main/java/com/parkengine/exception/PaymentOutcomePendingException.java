package com.parkengine.exception;

/** Indicates that a payment outcome is uncertain and must be reconciled, not resubmitted. */
public final class PaymentOutcomePendingException extends IllegalStateException implements ParkingFailure {
    private static final long serialVersionUID = 1L;

    public PaymentOutcomePendingException(String message) {
        super(message);
    }

    @Override
    public ParkingErrorCode errorCode() {
        return ParkingErrorCode.PAYMENT_OUTCOME_PENDING;
    }
}
