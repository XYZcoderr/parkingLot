package com.parkengine.service;

import com.parkengine.enums.TicketStatus;
import com.parkengine.exception.VehicleNotOccupyingSpotException;
import com.parkengine.exception.PaymentOutcomePendingException;
import com.parkengine.exception.PricingConfigurationException;
import com.parkengine.gate.EntryGate;
import com.parkengine.gate.ExitGate;
import com.parkengine.model.Bike;
import com.parkengine.model.BikeSpot;
import com.parkengine.model.Money;
import com.parkengine.model.ParkingFloor;
import com.parkengine.model.ParkingTicket;
import com.parkengine.model.PaymentResult;
import com.parkengine.strategy.parking.FirstAvailableParkingStrategy;
import com.parkengine.strategy.pricing.NormalPricingStrategy;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ParkingWorkflowIntegrationTest {

    private static final class Fixture {
        final ParkingFloor floor = new ParkingFloor(1);
        final BikeSpot spot = new BikeSpot(101);
        final ParkingSessionStore store = new ParkingSessionStore();
        final EntryParkingService entryService;
        final ExitParkingService exitService;

        Fixture() {
            floor.addParkingSpot(spot);
            entryService = new EntryParkingService(
                    List.of(floor), new FirstAvailableParkingStrategy(), store);
            exitService = new ExitParkingService(new NormalPricingStrategy(), store);
        }

        ParkingTicket admit(String registration) {
            EntryParkingResult result = entryService.admitVehicle(
                    new Bike(registration), new EntryGate(1));
            return result.ticket();
        }
    }

    @Test
    void completeVehicleJourneyMaintainsAllBusinessInvariants() {
        Fixture fixture = new Fixture();
        EntryParkingResult entry = fixture.entryService.admitVehicle(
                new Bike("MP04IN2001"), new EntryGate(3));
        ParkingTicket ticket = entry.ticket();

        assertTrue(fixture.spot.isOccupied());
        assertSame(ticket, fixture.store.findByTicketNumber(ticket.getTicketNumber()).orElseThrow());
        assertSame(ticket, fixture.store.findByVehicleNumber("MP04IN2001").orElseThrow());

        AtomicInteger paymentCalls = new AtomicInteger();
        ExitParkingResult exit = fixture.exitService.processExit(
                ticket.getTicketNumber(), new ExitGate(7), amount -> {
                    paymentCalls.incrementAndGet();
                    assertEquals(Money.inr("20.00"), amount);
                    return PaymentResult.success("TX-INTEGRATION-1", "Paid");
                });

        assertTrue(exit.completed());
        assertEquals(1, paymentCalls.get());
        assertEquals(TicketStatus.CLOSED, ticket.getStatus());
        assertFalse(fixture.spot.isOccupied());
        assertEquals(0, fixture.store.size());
        assertTrue(fixture.store.findByTicketNumber(ticket.getTicketNumber()).isEmpty());
        assertTrue(fixture.store.findByVehicleNumber("MP04IN2001").isEmpty());
    }

    @Test
    void pricingFailureLeavesEntrySessionAndPhysicalOccupancyUnchanged() {
        Fixture fixture = new Fixture();
        ParkingTicket ticket = fixture.admit("MP04IN2002");
        ExitParkingService brokenPricingExit = new ExitParkingService(
                (vehicle, hours) -> {
                    throw new PricingConfigurationException("Pricing configuration unavailable");
                }, fixture.store);
        AtomicInteger paymentCalls = new AtomicInteger();

        assertThrows(PricingConfigurationException.class,
                () -> brokenPricingExit.processExit(ticket.getTicketNumber(), new ExitGate(1), amount -> {
                    paymentCalls.incrementAndGet();
                    return PaymentResult.success("TX-NEVER", "Must not be called");
                }));

        assertEquals(TicketStatus.ACTIVE, ticket.getStatus());
        assertTrue(ticket.getBill().isEmpty());
        assertTrue(fixture.spot.isOccupied());
        assertSame(ticket, fixture.store.findByVehicleNumber("MP04IN2002").orElseThrow());
        assertEquals(0, paymentCalls.get());
    }

    @Test
    void exitDoesNotReleaseSpotThatHasBeenTakenByAnotherVehicleAndCanResumeLater() {
        Fixture fixture = new Fixture();
        ParkingTicket ticket = fixture.admit("MP04IN2003");
        ticket.generateBill(new NormalPricingStrategy());
        ticket.beginPaymentAttempt();
        ticket.recordPaymentResult(PaymentResult.success("TX-INTEGRATION-2", "Paid"));
        ticket.beginExitCompletion();

        fixture.floor.releaseSpot(fixture.spot);
        Bike replacementVehicle = new Bike("MP04IN2999");
        fixture.floor.occupySpot(fixture.spot, replacementVehicle);

        assertThrows(VehicleNotOccupyingSpotException.class,
                () -> fixture.exitService.processExit(ticket.getTicketNumber(), new ExitGate(2),
                        amount -> fail("Payment must not be submitted again")));

        assertEquals(TicketStatus.EXIT_PENDING, ticket.getStatus());
        assertSame(replacementVehicle, fixture.spot.getVehicle());
        assertSame(ticket, fixture.store.findByTicketNumber(ticket.getTicketNumber()).orElseThrow());

        fixture.floor.releaseSpot(fixture.spot);
        ExitParkingResult resumed = fixture.exitService.processExit(
                ticket.getTicketNumber(), new ExitGate(2),
                amount -> fail("Previously confirmed payment must not be repeated"));

        assertTrue(resumed.completed());
        assertEquals(TicketStatus.CLOSED, ticket.getStatus());
        assertEquals(0, fixture.store.size());
        assertFalse(fixture.spot.isOccupied());
    }

    @Test
    void nullPaymentResultLeavesAttemptInProcessingForReconciliation() {
        Fixture fixture = new Fixture();
        ParkingTicket ticket = fixture.admit("MP04IN2004");
        AtomicInteger paymentCalls = new AtomicInteger();

        assertThrows(NullPointerException.class,
                () -> fixture.exitService.processExit(ticket.getTicketNumber(), new ExitGate(1), amount -> {
                    paymentCalls.incrementAndGet();
                    return null;
                }));

        assertEquals(TicketStatus.PAYMENT_PROCESSING, ticket.getStatus());
        assertTrue(fixture.spot.isOccupied());
        assertEquals(1, paymentCalls.get());
        assertThrows(PaymentOutcomePendingException.class,
                () -> fixture.exitService.processExit(ticket.getTicketNumber(), new ExitGate(1), amount -> {
                    paymentCalls.incrementAndGet();
                    return PaymentResult.success("TX-DUPLICATE", "Must not be called");
                }));
        assertEquals(1, paymentCalls.get());
    }

    @Test
    void closedTicketCanBeUsedToFinishInterruptedSessionIndexCleanup() {
        Fixture fixture = new Fixture();
        ParkingTicket ticket = fixture.admit("MP04IN2005");
        ticket.generateBill(new NormalPricingStrategy());
        ticket.beginPaymentAttempt();
        ticket.recordPaymentResult(PaymentResult.success("TX-INTEGRATION-3", "Paid"));
        ticket.beginExitCompletion();
        ticket.claimExitCompletion();
        fixture.floor.releaseSpot(fixture.spot);
        ticket.closeTicket();

        assertEquals(1, fixture.store.size());
        ExitParkingResult recovered = fixture.exitService.processExit(
                ticket.getTicketNumber(), new ExitGate(5),
                amount -> fail("Closed ticket must not trigger payment"));

        assertTrue(recovered.completed());
        assertEquals(TicketStatus.CLOSED, ticket.getStatus());
        assertEquals(0, fixture.store.size());
        assertTrue(fixture.store.findByVehicleNumber("MP04IN2005").isEmpty());
    }
}
