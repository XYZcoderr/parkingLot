package com.parkengine.service;

import com.parkengine.enums.TicketStatus;
import com.parkengine.exception.NoAvailableParkingSpotException;
import com.parkengine.exception.PaymentOutcomePendingException;
import com.parkengine.exception.ParkingTicketNotFoundException;
import com.parkengine.exception.VehicleAlreadyParkedException;
import com.parkengine.gate.EntryGate;
import com.parkengine.gate.ExitGate;
import com.parkengine.model.Bike;
import com.parkengine.model.BikeSpot;
import com.parkengine.model.ParkingFloor;
import com.parkengine.model.ParkingTicket;
import com.parkengine.model.PaymentResult;
import com.parkengine.strategy.parking.FirstAvailableParkingStrategy;
import com.parkengine.strategy.pricing.NormalPricingStrategy;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ParkingApplicationServiceTest {
    private static final class Fixture {
        final ParkingFloor floor = new ParkingFloor(1);
        final BikeSpot spot = new BikeSpot(101);
        final ParkingSessionStore store = new ParkingSessionStore();
        final EntryParkingService entryService;
        final ExitParkingService exitService =
                new ExitParkingService(new NormalPricingStrategy(), store);

        Fixture() {
            floor.addParkingSpot(spot);
            entryService = new EntryParkingService(
                    List.of(floor), new FirstAvailableParkingStrategy(), store);
        }

        ParkingTicket admit(String registration) {
            return entryService.admitVehicle(new Bike(registration), new EntryGate(1)).ticket();
        }
    }

    @Test
    void entryServiceAllocatesOccupiesCreatesTicketAndIndexesSession() {
        Fixture fixture = new Fixture();
        EntryParkingResult result = fixture.entryService.admitVehicle(
                new Bike("MP04AB1234"), new EntryGate(2));

        assertEquals(2, result.gateNumber());
        assertSame(fixture.floor, result.allocation().floor());
        assertSame(fixture.spot, result.allocation().spot());
        assertSame(result.ticket(),
                fixture.store.findByTicketNumber(result.ticket().getTicketNumber()).orElseThrow());
        assertEquals(TicketStatus.ACTIVE, result.ticket().getStatus());
        assertEquals(1, fixture.store.size());
    }

    @Test
    void entryServiceRejectsDuplicateVehicleWithoutConsumingAnotherSpot() {
        Fixture fixture = new Fixture();
        fixture.admit("MP04AB1234");
        assertThrows(VehicleAlreadyParkedException.class,
                () -> fixture.entryService.admitVehicle(new Bike("mp04ab1234"), new EntryGate(1)));
        assertTrue(fixture.spot.isOccupied());
        assertEquals(1, fixture.store.size());
    }

    @Test
    void entryServiceDoesNotMutateWhenNoCompatibleSpotExists() {
        ParkingFloor floor = new ParkingFloor(1);
        ParkingSessionStore store = new ParkingSessionStore();
        EntryParkingService service = new EntryParkingService(
                List.of(floor), new FirstAvailableParkingStrategy(), store);
        assertThrows(NoAvailableParkingSpotException.class,
                () -> service.admitVehicle(new Bike("MP04AB1234"), new EntryGate(1)));
        assertEquals(0, store.size());
    }

    @Test
    void successfulExitChargesReleasesSpotClosesTicketAndRemovesIndexes() {
        Fixture fixture = new Fixture();
        ParkingTicket ticket = fixture.admit("MP04AB1234");

        ExitParkingResult result = fixture.exitService.processExit(
                ticket.getTicketNumber(), new ExitGate(4), amount -> PaymentResult.success("TX-1", "Paid"));

        assertTrue(result.completed());
        assertEquals(4, result.gateNumber());
        assertEquals(TicketStatus.CLOSED, ticket.getStatus());
        assertFalse(fixture.spot.isOccupied());
        assertEquals(0, fixture.store.size());
        assertTrue(fixture.store.findByTicketNumber(ticket.getTicketNumber()).isEmpty());
        assertTrue(fixture.store.findByVehicleNumber("MP04AB1234").isEmpty());
    }

    @Test
    void failedPaymentKeepsVehicleParkedAndRetryUsesFrozenBill() {
        Fixture fixture = new Fixture();
        ParkingTicket ticket = fixture.admit("MP04AB1234");
        AtomicInteger calls = new AtomicInteger();

        ExitParkingResult failed = fixture.exitService.processExit(
                ticket.getTicketNumber(), new ExitGate(1), amount -> {
                    calls.incrementAndGet();
                    return PaymentResult.failed("Declined");
                });

        assertFalse(failed.completed());
        assertEquals(TicketStatus.PAYMENT_FAILED, ticket.getStatus());
        assertTrue(fixture.spot.isOccupied());
        assertEquals(1, fixture.store.size());

        var frozenBill = ticket.getBill().orElseThrow();
        ExitParkingResult succeeded = fixture.exitService.processExit(
                ticket.getTicketNumber(), new ExitGate(1), amount -> {
                    calls.incrementAndGet();
                    assertEquals(frozenBill.amount(), amount);
                    return PaymentResult.success("TX-2", "Paid");
                });

        assertTrue(succeeded.completed());
        assertSame(frozenBill, succeeded.bill());
        assertEquals(2, calls.get());
        assertEquals(TicketStatus.CLOSED, ticket.getStatus());
        assertFalse(fixture.spot.isOccupied());
    }

    @Test
    void pendingPaymentIsNotSubmittedAgainAutomatically() {
        Fixture fixture = new Fixture();
        ParkingTicket ticket = fixture.admit("MP04AB1234");
        AtomicInteger calls = new AtomicInteger();
        ExitParkingResult pending = fixture.exitService.processExit(
                ticket.getTicketNumber(), new ExitGate(1), amount -> {
                    calls.incrementAndGet();
                    return PaymentResult.pending("TX-PENDING", "Awaiting provider confirmation");
                });

        assertFalse(pending.completed());
        assertEquals(TicketStatus.PAYMENT_PENDING, ticket.getStatus());
        assertThrows(PaymentOutcomePendingException.class, () -> fixture.exitService.processExit(
                ticket.getTicketNumber(), new ExitGate(1), amount -> {
                    calls.incrementAndGet();
                    return PaymentResult.success("TX-DUPLICATE", "Should not be called");
                }));
        assertEquals(1, calls.get());
        assertTrue(fixture.spot.isOccupied());
    }

    @Test
    void asynchronousPaymentConfirmationCanCompletePendingExitWithoutAnotherCharge() {
        Fixture fixture = new Fixture();
        ParkingTicket ticket = fixture.admit("MP04AB1234");
        AtomicInteger paymentCalls = new AtomicInteger();

        fixture.exitService.processExit(ticket.getTicketNumber(), new ExitGate(1), amount -> {
            paymentCalls.incrementAndGet();
            return PaymentResult.pending("TX-WEBHOOK", "Waiting for provider");
        });

        fixture.exitService.recordPaymentConfirmation(
                ticket.getTicketNumber(), PaymentResult.success("TX-WEBHOOK", "Provider confirmed"));

        ExitParkingResult completed = fixture.exitService.processExit(
                ticket.getTicketNumber(), new ExitGate(1), amount -> {
                    paymentCalls.incrementAndGet();
                    return PaymentResult.failed("Must not be called");
                });

        assertTrue(completed.completed());
        assertEquals(1, paymentCalls.get());
        assertEquals(TicketStatus.CLOSED, ticket.getStatus());
        assertFalse(fixture.spot.isOccupied());
    }

    @Test
    void paymentExceptionLeavesTicketPendingAndPreventsBlindResubmission() {
        Fixture fixture = new Fixture();
        ParkingTicket ticket = fixture.admit("MP04AB1234");
        AtomicInteger calls = new AtomicInteger();
        assertThrows(IllegalStateException.class, () -> fixture.exitService.processExit(
                ticket.getTicketNumber(), new ExitGate(1), amount -> {
                    calls.incrementAndGet();
                    throw new IllegalStateException("Connection lost after request");
                }));
        assertEquals(TicketStatus.PAYMENT_PROCESSING, ticket.getStatus());
        assertThrows(IllegalStateException.class, () -> fixture.exitService.processExit(
                ticket.getTicketNumber(), new ExitGate(1), amount -> {
                    calls.incrementAndGet();
                    return PaymentResult.success("TX-RETRY", "Paid");
                }));
        assertEquals(1, calls.get());
        assertTrue(fixture.spot.isOccupied());
    }

    @Test
    void uncertainPaymentCallCanBeReconciledWithoutResubmitting() {
        Fixture fixture = new Fixture();
        ParkingTicket ticket = fixture.admit("MP04AB9876");
        AtomicInteger calls = new AtomicInteger();

        assertThrows(IllegalStateException.class, () -> fixture.exitService.processExit(
                ticket.getTicketNumber(), new ExitGate(1), amount -> {
                    calls.incrementAndGet();
                    throw new IllegalStateException("Connection lost after provider accepted request");
                }));
        assertEquals(TicketStatus.PAYMENT_PROCESSING, ticket.getStatus());

        fixture.exitService.recordPaymentConfirmation(
                ticket.getTicketNumber(), PaymentResult.success("TX-RECOVERED", "Provider confirmed"));

        ExitParkingResult result = fixture.exitService.processExit(
                ticket.getTicketNumber(), new ExitGate(1), amount -> {
                    calls.incrementAndGet();
                    return PaymentResult.failed("Must not submit again");
                });

        assertTrue(result.completed());
        assertEquals(1, calls.get());
        assertEquals(TicketStatus.CLOSED, ticket.getStatus());
        assertFalse(fixture.spot.isOccupied());
    }

    @Test
    void exitPendingTicketCanFinishWhenSpotWasAlreadyReleased() {
        Fixture fixture = new Fixture();
        ParkingTicket ticket = fixture.admit("MP04AB1234");
        ticket.generateBill(new NormalPricingStrategy());
        ticket.beginPaymentAttempt();
        ticket.recordPaymentResult(PaymentResult.success("TX-1", "Paid"));
        ticket.beginExitCompletion();
        fixture.floor.releaseSpot(fixture.spot);

        ExitParkingResult result = fixture.exitService.processExit(
                ticket.getTicketNumber(), new ExitGate(1), amount -> fail("Payment must not be repeated"));

        assertTrue(result.completed());
        assertEquals(TicketStatus.CLOSED, ticket.getStatus());
        assertEquals(0, fixture.store.size());
    }

    @Test
    void exitServiceReportsMissingTicketWithSpecificDomainException() {
        Fixture fixture = new Fixture();
        assertThrows(ParkingTicketNotFoundException.class,
                () -> fixture.exitService.processExit(999_999L, new ExitGate(1),
                        amount -> PaymentResult.success("TX-MISSING", "Paid")));
    }

    @Test
    void rejectsInvalidGateNumbers() {
        assertThrows(IllegalArgumentException.class, () -> new EntryGate(0));
        assertThrows(IllegalArgumentException.class, () -> new ExitGate(-1));
    }
}
