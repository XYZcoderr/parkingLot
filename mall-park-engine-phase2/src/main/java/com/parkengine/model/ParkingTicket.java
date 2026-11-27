package com.parkengine.model;

import com.parkengine.enums.PaymentStatus;
import com.parkengine.enums.TicketStatus;
import com.parkengine.exception.InvalidTicketStateException;
import com.parkengine.exception.InvalidParkingInputException;
import com.parkengine.exception.ParkingResourceOwnershipException;
import com.parkengine.exception.VehicleNotOccupyingSpotException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/** Represents one vehicle's complete parking visit and its synchronized lifecycle. */
public final class ParkingTicket {
    private static final AtomicLong COUNTER = new AtomicLong(1000);

    private final long ticketNumber;
    private final Vehicle vehicle;
    private final ParkingFloor floor;
    private final ParkingSpot spot;
    private final Instant entryTime;
    private final Clock clock;

    private Instant exitTime;
    private Instant closedAt;
    private TicketStatus status;
    private ParkingBill bill;
    private PaymentResult latestPaymentResult;

    public ParkingTicket(Vehicle vehicle, ParkingFloor floor, ParkingSpot spot) {
        this(vehicle, floor, spot, Clock.systemUTC());
    }

    /** Clock injection makes lifecycle and billing tests deterministic. */
    public ParkingTicket(Vehicle vehicle, ParkingFloor floor, ParkingSpot spot, Clock clock) {
        this.vehicle = Objects.requireNonNull(vehicle, "Vehicle must not be null");
        this.floor = Objects.requireNonNull(floor, "Floor must not be null");
        this.spot = Objects.requireNonNull(spot, "Spot must not be null");
        this.clock = Objects.requireNonNull(clock, "Clock must not be null");

        if (!spot.belongsToFloor(floor)) {
            throw new ParkingResourceOwnershipException("Parking spot does not belong to the supplied floor");
        }
        if (spot.getVehicle() != vehicle) {
            throw new VehicleNotOccupyingSpotException("Parking spot must already be occupied by this vehicle");
        }

        this.ticketNumber = COUNTER.incrementAndGet();
        this.entryTime = clock.instant();
        this.status = TicketStatus.ACTIVE;
    }

    public long getTicketNumber() { return ticketNumber; }
    public Vehicle getVehicle() { return vehicle; }
    public ParkingFloor getFloor() { return floor; }
    public ParkingSpot getSpot() { return spot; }
    public Instant getEntryTime() { return entryTime; }

    public synchronized Optional<Instant> getExitTime() {
        return Optional.ofNullable(exitTime);
    }

    public synchronized Optional<Instant> getClosedAt() {
        return Optional.ofNullable(closedAt);
    }

    public synchronized TicketStatus getStatus() {
        return status;
    }

    public synchronized Optional<ParkingBill> getBill() {
        return Optional.ofNullable(bill);
    }

    public synchronized Optional<PaymentResult> getLatestPaymentResult() {
        return Optional.ofNullable(latestPaymentResult);
    }

    /** Calculates and freezes the bill once. */
    public ParkingBill generateBill(PricingStrategy pricingStrategy) {
        return generateBill(pricingStrategy, clock.instant());
    }

    /** Overload accepting an explicit exit instant for deterministic tests. */
    public synchronized ParkingBill generateBill(
            PricingStrategy pricingStrategy,
            Instant requestedExitTime) {
        Objects.requireNonNull(pricingStrategy, "Pricing strategy must not be null");
        Objects.requireNonNull(requestedExitTime, "Exit time must not be null");
        requireStatus(TicketStatus.ACTIVE, "A bill can only be generated for an active ticket");

        if (requestedExitTime.isBefore(entryTime)) {
            throw new InvalidParkingInputException("Exit time cannot be before entry time");
        }

        Duration duration = Duration.between(entryTime, requestedExitTime);
        long hours = calculateBillableHours(duration);
        Money amount = Objects.requireNonNull(
                pricingStrategy.calculatePrice(vehicle, hours),
                "Pricing strategy returned a null amount");

        ParkingBill generatedBill = new ParkingBill(
                entryTime, requestedExitTime, duration, hours, amount);
        this.exitTime = requestedExitTime;
        this.bill = generatedBill;
        this.status = TicketStatus.PAYMENT_PENDING;
        return generatedBill;
    }

    /** Claims the right to submit one payment request; only one caller can win. */
    public synchronized void beginPaymentAttempt() {
        requireStatus(TicketStatus.PAYMENT_PENDING,
                "A payment attempt can only begin while payment is ready");
        if (latestPaymentResult != null) {
            throw new InvalidTicketStateException(
                    "A payment result already exists; reconcile it instead of starting another attempt");
        }
        if (bill == null) {
            throw new InvalidTicketStateException("Cannot start payment without a generated bill");
        }
        status = TicketStatus.PAYMENT_PROCESSING;
    }

    /**
     * Records a provider result. A result can arrive synchronously while processing,
     * or asynchronously after the provider previously returned PENDING.
     */
    public synchronized void recordPaymentResult(PaymentResult paymentResult) {
        Objects.requireNonNull(paymentResult, "Payment result must not be null");

        boolean synchronousAttempt = status == TicketStatus.PAYMENT_PROCESSING;
        boolean asynchronousPendingAttempt = status == TicketStatus.PAYMENT_PENDING
                && latestPaymentResult != null
                && latestPaymentResult.status() == PaymentStatus.PENDING;

        if (!synchronousAttempt && !asynchronousPendingAttempt) {
            throw new InvalidTicketStateException(
                    "A payment result can only be recorded for a processing or provider-pending attempt. Current status: "
                            + status);
        }

        latestPaymentResult = paymentResult;
        switch (paymentResult.status()) {
            case SUCCESS -> status = TicketStatus.PAID;
            case FAILED -> status = TicketStatus.PAYMENT_FAILED;
            case PENDING -> status = TicketStatus.PAYMENT_PENDING;
        }
    }

    /** Reopens payment for the same immutable bill after a confirmed failed attempt. */
    public synchronized ParkingBill retryPayment() {
        requireStatus(TicketStatus.PAYMENT_FAILED,
                "Payment can only be retried after a failed attempt");
        if (bill == null) {
            throw new InvalidTicketStateException("Cannot retry payment without a generated bill");
        }
        latestPaymentResult = null;
        status = TicketStatus.PAYMENT_PENDING;
        return bill;
    }

    public synchronized void beginExitCompletion() {
        requireStatus(TicketStatus.PAID,
                "Exit completion can only begin after successful payment");
        status = TicketStatus.EXIT_PENDING;
    }

    /** Claims the physical exit-completion work without holding a monitor during callbacks. */
    public synchronized void claimExitCompletion() {
        requireStatus(TicketStatus.EXIT_PENDING,
                "Exit completion can only be claimed while exit is pending");
        status = TicketStatus.EXIT_PROCESSING;
    }

    /** Releases a failed exit-completion claim so a later request can resume it. */
    public synchronized void releaseExitCompletionClaim() {
        if (status == TicketStatus.EXIT_PROCESSING) {
            status = TicketStatus.EXIT_PENDING;
        }
    }

    public synchronized void closeTicket() {
        requireStatus(TicketStatus.EXIT_PROCESSING,
                "A ticket can only be closed after physical exit completion has been claimed");
        Instant closingInstant = clock.instant();
        if (closingInstant.isBefore(exitTime)) {
            throw new InvalidTicketStateException("Closing time cannot be before the recorded exit time");
        }
        closedAt = closingInstant;
        status = TicketStatus.CLOSED;
    }

    public synchronized long calculateHours() {
        Instant end = exitTime == null ? clock.instant() : exitTime;
        if (end.isBefore(entryTime)) {
            throw new InvalidTicketStateException("Current time is before the ticket entry time");
        }
        return calculateBillableHours(Duration.between(entryTime, end));
    }

    private static long calculateBillableHours(Duration duration) {
        if (duration.isNegative()) {
            throw new InvalidParkingInputException("Parking duration must not be negative");
        }
        long seconds = duration.getSeconds();
        long wholeHours = seconds / 3600;
        boolean hasRemainder = seconds % 3600 != 0 || duration.getNano() != 0;
        long roundedHours = wholeHours + (hasRemainder ? 1 : 0);
        return Math.max(1, roundedHours);
    }

    private void requireStatus(TicketStatus expected, String message) {
        if (status != expected) {
            throw new InvalidTicketStateException(message + ". Current status: " + status);
        }
    }

    public synchronized void displayTicket() {
        TicketStatus currentStatus = getStatus();
        Optional<Instant> currentExit = getExitTime();
        Optional<ParkingBill> currentBill = getBill();
        Optional<PaymentResult> currentPayment = getLatestPaymentResult();

        System.out.println();
        System.out.println("---------------------------------");
        System.out.println("---------- Parking Ticket -------");
        System.out.println("---------------------------------");
        System.out.println("Ticket Number : " + ticketNumber);
        System.out.println("Vehicle Number : " + vehicle.getVehicleNumber());
        System.out.println("Vehicle Type : " + vehicle.getVehicleType());
        System.out.println("Floor Number : " + floor.getFloorNumber());
        System.out.println("Spot Number : " + spot.getSpotNumber());
        System.out.println("Entry Time : " + entryTime);
        System.out.println("Exit Time : " + currentExit.map(Instant::toString).orElse("Not exited"));
        System.out.println("Ticket Status : " + currentStatus);
        currentBill.ifPresent(value -> {
            System.out.println("Billable Hours : " + value.billableHours());
            System.out.println("Parking Charges : " + value.amount());
        });
        currentPayment.ifPresent(value -> System.out.println("Payment Status : " + value.status()));
        System.out.println("---------------------------------");
        System.out.println();
    }
}
