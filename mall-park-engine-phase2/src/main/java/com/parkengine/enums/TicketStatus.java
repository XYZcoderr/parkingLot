package com.parkengine.enums;

/** Lifecycle state of one parking visit and its payment/exit completion. */
public enum TicketStatus {
    ACTIVE,
    PAYMENT_PENDING,
    PAYMENT_PROCESSING,
    PAYMENT_FAILED,
    PAID,
    EXIT_PENDING,
    EXIT_PROCESSING,
    CLOSED
}
