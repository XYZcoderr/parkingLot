package com.parkengine.exception;

import java.util.Objects;

/** Safe, transport-independent error description for an application boundary. */
public record ParkingError(ParkingErrorCode code, String message) {
    public ParkingError {
        Objects.requireNonNull(code, "Error code must not be null");
        Objects.requireNonNull(message, "Error message must not be null");
    }

    /** Maps expected failures to safe messages and hides details of unexpected exceptions. */
    public static ParkingError from(Throwable failure) {
        Objects.requireNonNull(failure, "Failure must not be null");
        if (!(failure instanceof ParkingFailure parkingFailure)) {
            return new ParkingError(ParkingErrorCode.INTERNAL_ERROR,
                    "An unexpected error occurred. Please try again or contact support.");
        }

        ParkingErrorCode code = parkingFailure.errorCode();
        String safeMessage = switch (code) {
            case INVALID_INPUT -> "The supplied parking request is invalid.";
            case VEHICLE_ALREADY_PARKED -> "This vehicle already has an active parking session.";
            case NO_AVAILABLE_SPOT -> "No compatible parking spot is currently available.";
            case SPOT_UNAVAILABLE -> "The requested parking spot is not available.";
            case VEHICLE_NOT_COMPATIBLE_WITH_SPOT -> "This vehicle cannot use the selected parking spot.";
            case VEHICLE_NOT_OCCUPYING_SPOT -> "The ticket does not match the vehicle occupying the spot.";
            case RESOURCE_OWNERSHIP_VIOLATION -> "The requested parking resource is not valid for this operation.";
            case TICKET_NOT_FOUND -> "The requested parking ticket could not be found.";
            case INVALID_TICKET_STATE -> "The requested operation is not valid for the ticket's current state.";
            case PAYMENT_OUTCOME_PENDING -> "Payment is still being confirmed. Do not submit another payment yet.";
            case SESSION_INTEGRITY_VIOLATION -> "The parking session could not be completed. Please contact support.";
            case PRICING_CONFIGURATION_ERROR -> "Parking charges are temporarily unavailable.";
            case INTERNAL_ERROR -> "An unexpected error occurred. Please try again or contact support.";
        };
        return new ParkingError(code, safeMessage);
    }
}
