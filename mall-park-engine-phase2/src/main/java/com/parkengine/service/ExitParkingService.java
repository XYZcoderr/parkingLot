package com.parkengine.service;

import com.parkengine.enums.TicketStatus;
import com.parkengine.exception.InvalidTicketStateException;
import com.parkengine.exception.ParkingTicketNotFoundException;
import com.parkengine.exception.PaymentOutcomePendingException;
import com.parkengine.gate.ExitGate;
import com.parkengine.model.ParkingBill;
import com.parkengine.model.ParkingTicket;
import com.parkengine.model.PricingStrategy;
import com.parkengine.model.PaymentResult;
import com.parkengine.strategy.payment.PaymentStrategy;
import java.util.Objects;

/** Application use case that coordinates billing, payment, spot release, and session completion. */
public final class ExitParkingService {
    private final PricingStrategy pricingStrategy;
    private final ParkingSessionStore sessionStore;

    public ExitParkingService(PricingStrategy pricingStrategy, ParkingSessionStore sessionStore) {
        this.pricingStrategy = Objects.requireNonNull(pricingStrategy, "Pricing strategy must not be null");
        this.sessionStore = Objects.requireNonNull(sessionStore, "Parking session store must not be null");
    }

    /** Applies an authoritative provider result after the caller verifies its authenticity. */
    public void recordPaymentConfirmation(long ticketNumber, PaymentResult confirmation) {
        Objects.requireNonNull(confirmation, "Payment confirmation must not be null");
        ParkingTicket ticket = sessionStore.findByTicketNumber(ticketNumber)
                .orElseThrow(() -> new ParkingTicketNotFoundException(
                        "No active parking ticket: " + ticketNumber));
        ticket.recordPaymentResult(confirmation);
    }

    /**
     * Processes an exit. Payment submission is claimed atomically on the ticket,
     * performed outside its monitor, and recorded afterward. Exit work is claimed
     * as a lifecycle state so no ticket monitor is held while observers execute.
     */
    public ExitParkingResult processExit(
            long ticketNumber,
            ExitGate exitGate,
            PaymentStrategy paymentStrategy) {
        Objects.requireNonNull(exitGate, "Exit gate must not be null");
        Objects.requireNonNull(paymentStrategy, "Payment strategy must not be null");

        ParkingTicket ticket = sessionStore.findByTicketNumber(ticketNumber)
                .orElseThrow(() -> new ParkingTicketNotFoundException(
                        "No active parking ticket: " + ticketNumber));

        if (ticket.getStatus() == TicketStatus.CLOSED) {
            removeSessionIfStillIndexed(ticket);
            return completedResultForAlreadyClosed(ticket, exitGate);
        }

        ParkingBill bill = obtainBillForCurrentState(ticket);
        PaymentResult paymentResult = ticket.getLatestPaymentResult().orElse(null);

        if (ticket.getStatus() == TicketStatus.PAYMENT_PENDING) {
            if (paymentResult != null) {
                throw new PaymentOutcomePendingException(
                        "The provider has not finalized the existing payment attempt; reconcile it instead of resubmitting");
            }

            boolean paymentClaimed = false;
            try {
                ticket.beginPaymentAttempt();
                paymentClaimed = true;
            } catch (InvalidTicketStateException concurrentClaim) {
                TicketStatus current = ticket.getStatus();
                if (current == TicketStatus.PAYMENT_PROCESSING
                        || (current == TicketStatus.PAYMENT_PENDING
                        && ticket.getLatestPaymentResult().isPresent())) {
                    throw new PaymentOutcomePendingException(
                            "Another request owns the current payment attempt");
                }
                if (current != TicketStatus.PAID
                        && current != TicketStatus.EXIT_PENDING
                        && current != TicketStatus.EXIT_PROCESSING
                        && current != TicketStatus.CLOSED) {
                    throw concurrentClaim;
                }
            }

            if (paymentClaimed) {
                // Never hold the ticket monitor while calling an external payment implementation.
                // If this call throws after the provider received the request, PAYMENT_PROCESSING
                // is retained so a retry cannot blindly submit a duplicate charge.
                paymentResult = Objects.requireNonNull(
                        paymentStrategy.pay(bill.amount()),
                        "Payment strategy returned a null result");
                ticket.recordPaymentResult(paymentResult);

                if (!paymentResult.isSuccessful()) {
                    return new ExitParkingResult(exitGate.gateNumber(), ticket, bill, paymentResult, false);
                }
            } else {
                paymentResult = ticket.getLatestPaymentResult().orElse(null);
            }
        } else if (ticket.getStatus() == TicketStatus.PAYMENT_PROCESSING) {
            throw new PaymentOutcomePendingException(
                    "A payment request is already being processed or its outcome is uncertain");
        }

        TicketStatus currentStatus = ticket.getStatus();
        if (currentStatus == TicketStatus.PAID) {
            try {
                ticket.beginExitCompletion();
            } catch (InvalidTicketStateException concurrentCompletion) {
                currentStatus = ticket.getStatus();
                if (currentStatus != TicketStatus.EXIT_PENDING
                        && currentStatus != TicketStatus.EXIT_PROCESSING
                        && currentStatus != TicketStatus.CLOSED) {
                    throw concurrentCompletion;
                }
            }
        }

        currentStatus = ticket.getStatus();
        if (currentStatus == TicketStatus.CLOSED) {
            removeSessionIfStillIndexed(ticket);
            return completedResultForAlreadyClosed(ticket, exitGate);
        }
        if (currentStatus == TicketStatus.EXIT_PROCESSING) {
            throw new PaymentOutcomePendingException("Another request is completing this vehicle's exit");
        }
        if (currentStatus != TicketStatus.EXIT_PENDING) {
            throw new InvalidTicketStateException(
                    "Ticket is not ready for physical exit: " + currentStatus);
        }

        try {
            // Atomic state claim serializes exit completion. No Java monitor is held
            // while floor observers run during releaseSpot().
            ticket.claimExitCompletion();
        } catch (InvalidTicketStateException concurrentClaim) {
            TicketStatus afterClaim = ticket.getStatus();
            if (afterClaim == TicketStatus.EXIT_PROCESSING) {
                throw new PaymentOutcomePendingException("Another request is completing this vehicle's exit");
            }
            if (afterClaim == TicketStatus.CLOSED) {
                removeSessionIfStillIndexed(ticket);
                return completedResultForAlreadyClosed(ticket, exitGate);
            }
            throw concurrentClaim;
        }

        try {
            // The floor performs the expected-vehicle check and release atomically.
            // An empty spot means a previous attempt already completed the release;
            // a different vehicle is never removed by this ticket's exit workflow.
            ticket.getFloor().releaseSpot(ticket.getSpot(), ticket.getVehicle());
            ticket.closeTicket();
        } catch (RuntimeException failure) {
            // Restore resumable state if physical release/closure did not finish.
            ticket.releaseExitCompletionClaim();
            throw failure;
        }

        // The ticket is closed before its active indexes are removed. If index cleanup
        // fails, a subsequent request can find the closed ticket and retry cleanup.
        sessionStore.remove(ticket);
        return new ExitParkingResult(exitGate.gateNumber(), ticket, bill, paymentResult, true);
    }

    private ParkingBill obtainBillForCurrentState(ParkingTicket ticket) {
        TicketStatus observed = ticket.getStatus();
        try {
            return switch (observed) {
                case ACTIVE -> ticket.generateBill(pricingStrategy);
                case PAYMENT_FAILED -> ticket.retryPayment();
                case PAYMENT_PENDING -> {
                    if (ticket.getLatestPaymentResult().isPresent()) {
                        throw new PaymentOutcomePendingException(
                                "The provider has not finalized the existing payment attempt");
                    }
                    yield ticket.getBill().orElseThrow(
                            () -> new InvalidTicketStateException("Payment is pending but no bill exists"));
                }
                case PAYMENT_PROCESSING -> throw new PaymentOutcomePendingException(
                        "A payment request is already being processed or its outcome is uncertain");
                case PAID, EXIT_PENDING, EXIT_PROCESSING -> ticket.getBill().orElseThrow(
                        () -> new InvalidTicketStateException("Ticket has no bill"));
                case CLOSED -> ticket.getBill().orElseThrow(
                        () -> new InvalidTicketStateException("Closed ticket has no bill"));
            };
        } catch (InvalidTicketStateException concurrentTransition) {
            // Another request may have advanced the lifecycle after our initial read.
            TicketStatus current = ticket.getStatus();
            if (current == TicketStatus.PAYMENT_PROCESSING) {
                throw new PaymentOutcomePendingException(
                        "Another request owns the current payment attempt");
            }
            if (current == TicketStatus.PAYMENT_PENDING
                    || current == TicketStatus.PAID
                    || current == TicketStatus.EXIT_PENDING
                    || current == TicketStatus.EXIT_PROCESSING
                    || current == TicketStatus.CLOSED) {
                if (current == TicketStatus.PAYMENT_PENDING
                        && ticket.getLatestPaymentResult().isPresent()) {
                    throw new PaymentOutcomePendingException(
                            "The provider has not finalized the existing payment attempt");
                }
                return ticket.getBill().orElseThrow(
                        () -> new InvalidTicketStateException("Concurrent ticket transition has no bill"));
            }
            throw concurrentTransition;
        }
    }

    private void removeSessionIfStillIndexed(ParkingTicket ticket) {
        ParkingTicket indexed = sessionStore.findByTicketNumber(ticket.getTicketNumber()).orElse(null);
        if (indexed == ticket) {
            sessionStore.remove(ticket);
        }
    }

    private ExitParkingResult completedResultForAlreadyClosed(
            ParkingTicket ticket,
            ExitGate exitGate) {
        ParkingBill bill = ticket.getBill().orElseThrow(
                () -> new InvalidTicketStateException("Closed ticket has no bill"));
        PaymentResult paymentResult = ticket.getLatestPaymentResult().orElseThrow(
                () -> new InvalidTicketStateException("Closed ticket has no payment result"));
        return new ExitParkingResult(exitGate.gateNumber(), ticket, bill, paymentResult, true);
    }
}
