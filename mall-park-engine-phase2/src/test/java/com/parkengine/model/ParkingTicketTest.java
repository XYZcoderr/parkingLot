package com.parkengine.model;

import com.parkengine.enums.TicketStatus;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ParkingTicketTest {
    private static final Instant ENTRY = Instant.parse("2026-11-18T10:00:00Z");

    private ParkingTicket createTicket(Clock clock) {
        ParkingFloor floor = new ParkingFloor(1);
        ParkingSpot spot = new BikeSpot(101);
        floor.addParkingSpot(spot);
        Vehicle vehicle = new Bike("MP04AB1234");
        floor.occupySpot(spot, vehicle);
        return new ParkingTicket(vehicle, floor, spot, clock);
    }

    private PricingStrategy fixedPrice() {
        return (vehicle, hours) -> Money.inr("50.00").multiply(hours);
    }

    @Test
    void createsActiveTicketWithImmutableVisitIdentity() {
        ParkingTicket ticket = createTicket(Clock.fixed(ENTRY, ZoneOffset.UTC));
        assertEquals(TicketStatus.ACTIVE, ticket.getStatus());
        assertEquals(ENTRY, ticket.getEntryTime());
        assertTrue(ticket.getExitTime().isEmpty());
        assertTrue(ticket.getBill().isEmpty());
        assertTrue(ticket.getTicketNumber() > 1000);
    }

    @Test
    void rejectsNullConstructorArgumentsAndInvalidSpotOwnership() {
        assertThrows(NullPointerException.class,
                () -> new ParkingTicket(null, new ParkingFloor(1), new BikeSpot(1)));
        assertThrows(NullPointerException.class,
                () -> new ParkingTicket(new Bike("MP04AB1234"), null, new BikeSpot(1)));

        ParkingFloor first = new ParkingFloor(1);
        ParkingFloor second = new ParkingFloor(2);
        ParkingSpot spot = new BikeSpot(1);
        first.addParkingSpot(spot);
        first.occupySpot(spot, new Bike("MP04AB1234"));
        assertThrows(IllegalArgumentException.class,
                () -> new ParkingTicket(spot.getVehicle(), second, spot));
    }

    @Test
    void rejectsTicketWhenSpotIsNotOccupiedBySameVehicle() {
        ParkingFloor floor = new ParkingFloor(1);
        ParkingSpot spot = new BikeSpot(1);
        floor.addParkingSpot(spot);
        assertThrows(IllegalArgumentException.class,
                () -> new ParkingTicket(new Bike("MP04AB1234"), floor, spot));
    }

    @Test
    void roundsAnyStartedHourUpAndAppliesMinimumOneHour() {
        ParkingTicket ticket = createTicket(Clock.fixed(ENTRY, ZoneOffset.UTC));
        assertEquals(1, ticket.generateBill(fixedPrice(), ENTRY).billableHours());

        ParkingTicket second = createTicket(Clock.fixed(ENTRY, ZoneOffset.UTC));
        assertEquals(1, second.generateBill(fixedPrice(), ENTRY.plus(Duration.ofMinutes(60))).billableHours());

        ParkingTicket third = createTicket(Clock.fixed(ENTRY, ZoneOffset.UTC));
        assertEquals(2, third.generateBill(fixedPrice(), ENTRY.plus(Duration.ofMinutes(61))).billableHours());

        ParkingTicket fourth = createTicket(Clock.fixed(ENTRY, ZoneOffset.UTC));
        assertEquals(2, fourth.generateBill(fixedPrice(), ENTRY.plus(Duration.ofHours(2))).billableHours());
    }

    @Test
    void generatesImmutableBillAndMovesTicketToPaymentPending() {
        ParkingTicket ticket = createTicket(Clock.fixed(ENTRY, ZoneOffset.UTC));
        ParkingBill bill = ticket.generateBill(fixedPrice(), ENTRY.plus(Duration.ofMinutes(75)));

        assertEquals(TicketStatus.PAYMENT_PENDING, ticket.getStatus());
        assertEquals(2, bill.billableHours());
        assertEquals(Money.inr("100.00"), bill.amount());
        assertEquals(Duration.ofMinutes(75), bill.parkingDuration());
        assertEquals(ENTRY.plus(Duration.ofMinutes(75)), ticket.getExitTime().orElseThrow());
    }

    @Test
    void rejectsBillGenerationMoreThanOnce() {
        ParkingTicket ticket = createTicket(Clock.fixed(ENTRY, ZoneOffset.UTC));
        ticket.generateBill(fixedPrice(), ENTRY.plusSeconds(60));
        assertThrows(IllegalStateException.class,
                () -> ticket.generateBill(fixedPrice(), ENTRY.plus(Duration.ofHours(3))));
    }

    @Test
    void rejectsExitBeforeEntryAndLeavesTicketActive() {
        ParkingTicket ticket = createTicket(Clock.fixed(ENTRY, ZoneOffset.UTC));
        assertThrows(IllegalArgumentException.class,
                () -> ticket.generateBill(fixedPrice(), ENTRY.minusSeconds(1)));
        assertEquals(TicketStatus.ACTIVE, ticket.getStatus());
        assertTrue(ticket.getBill().isEmpty());
    }

    @Test
    void failedPaymentCanBeRetriedAgainstSameFrozenBill() {
        ParkingTicket ticket = createTicket(Clock.fixed(ENTRY, ZoneOffset.UTC));
        ParkingBill firstBill = ticket.generateBill(fixedPrice(), ENTRY.plus(Duration.ofHours(2)));
        ticket.beginPaymentAttempt();
        ticket.recordPaymentResult(PaymentResult.failed("Issuer declined"));
        assertEquals(TicketStatus.PAYMENT_FAILED, ticket.getStatus());

        ParkingBill retryBill = ticket.retryPayment();
        assertSame(firstBill, retryBill);
        assertEquals(TicketStatus.PAYMENT_PENDING, ticket.getStatus());
        assertEquals(firstBill.amount(), retryBill.amount());
    }

    @Test
    void pendingPaymentDoesNotCloseTicketAndCanLaterBecomeSuccessful() {
        ParkingTicket ticket = createTicket(Clock.fixed(ENTRY, ZoneOffset.UTC));
        ticket.generateBill(fixedPrice(), ENTRY.plusSeconds(30));
        ticket.beginPaymentAttempt();
        ticket.recordPaymentResult(PaymentResult.pending("TX-1", "Awaiting confirmation"));
        assertEquals(TicketStatus.PAYMENT_PENDING, ticket.getStatus());
        assertThrows(IllegalStateException.class, ticket::closeTicket);

        ticket.recordPaymentResult(PaymentResult.success("TX-1", "Confirmed"));
        assertEquals(TicketStatus.PAID, ticket.getStatus());
    }

    @Test
    void successfulPaymentIsRequiredBeforeTicketCanClose() {
        AtomicReference<Instant> now = new AtomicReference<>(ENTRY);
        Clock clock = new Clock() {
            @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
            @Override public Clock withZone(java.time.ZoneId zone) { return this; }
            @Override public Instant instant() { return now.get(); }
        };

        ParkingTicket ticket = createTicket(clock);
        ticket.generateBill(fixedPrice(), ENTRY.plus(Duration.ofMinutes(20)));
        assertThrows(IllegalStateException.class, ticket::closeTicket);

        ticket.beginPaymentAttempt();
        ticket.recordPaymentResult(PaymentResult.success("TX-2", "Paid"));
        now.set(ENTRY.plus(Duration.ofMinutes(21)));
        ticket.beginExitCompletion();
        assertEquals(TicketStatus.EXIT_PENDING, ticket.getStatus());
        ticket.claimExitCompletion();
        assertEquals(TicketStatus.EXIT_PROCESSING, ticket.getStatus());
        ticket.closeTicket();
        assertEquals(TicketStatus.CLOSED, ticket.getStatus());
        assertEquals(ENTRY.plus(Duration.ofMinutes(21)), ticket.getClosedAt().orElseThrow());
        assertThrows(IllegalStateException.class, ticket::closeTicket);
    }

    @Test
    void rejectsPaymentResultOutsidePendingState() {
        ParkingTicket ticket = createTicket(Clock.fixed(ENTRY, ZoneOffset.UTC));
        assertThrows(IllegalStateException.class,
                () -> ticket.recordPaymentResult(PaymentResult.success("TX-3", "Paid")));
    }

    @Test
    void pricingFailureDoesNotPartiallyMutateTicket() {
        ParkingTicket ticket = createTicket(Clock.fixed(ENTRY, ZoneOffset.UTC));
        PricingStrategy brokenPricing = (vehicle, hours) -> null;
        assertThrows(NullPointerException.class,
                () -> ticket.generateBill(brokenPricing, ENTRY.plusSeconds(30)));
        assertEquals(TicketStatus.ACTIVE, ticket.getStatus());
        assertTrue(ticket.getExitTime().isEmpty());
        assertTrue(ticket.getBill().isEmpty());
    }
}
