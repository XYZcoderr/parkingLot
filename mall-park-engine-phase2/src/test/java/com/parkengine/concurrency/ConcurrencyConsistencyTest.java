package com.parkengine.concurrency;

import com.parkengine.exception.InvalidTicketStateException;
import com.parkengine.exception.PaymentOutcomePendingException;
import com.parkengine.exception.VehicleAlreadyParkedException;
import com.parkengine.gate.EntryGate;
import com.parkengine.gate.ExitGate;
import com.parkengine.model.Bike;
import com.parkengine.model.BikeSpot;
import com.parkengine.model.ParkingFloor;
import com.parkengine.model.ParkingTicket;
import com.parkengine.model.PaymentResult;
import com.parkengine.service.EntryParkingService;
import com.parkengine.service.ExitParkingService;
import com.parkengine.service.ParkingSessionStore;
import com.parkengine.strategy.parking.FirstAvailableParkingStrategy;
import com.parkengine.strategy.pricing.NormalPricingStrategy;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ConcurrencyConsistencyTest {

    @Test
    void exactlyOneThreadCanClaimOnePhysicalSpot() throws Exception {
        ParkingFloor floor = new ParkingFloor(1);
        BikeSpot spot = new BikeSpot(101);
        floor.addParkingSpot(spot);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> first = executor.submit(() -> claim(floor, spot, new Bike("MP04AA1001"), ready, start));
            Future<Boolean> second = executor.submit(() -> claim(floor, spot, new Bike("MP04AA1002"), ready, start));
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();
            boolean firstClaimed = first.get(5, TimeUnit.SECONDS);
            boolean secondClaimed = second.get(5, TimeUnit.SECONDS);
            assertTrue(firstClaimed ^ secondClaimed);
            assertTrue(spot.isOccupied());
            assertEquals(0, floor.getAvailableCount(com.parkengine.enums.SpotType.BIKE));
        } finally {
            executor.shutdownNow();
        }
    }

    private boolean claim(
            ParkingFloor floor,
            BikeSpot spot,
            Bike bike,
            CountDownLatch ready,
            CountDownLatch start) throws InterruptedException {
        ready.countDown();
        start.await();
        return floor.tryOccupySpot(spot, bike);
    }

    @Test
    void concurrentDifferentVehiclesAreAllocatedDifferentSpots() throws Exception {
        ParkingFloor floor = new ParkingFloor(1);
        floor.addParkingSpot(new BikeSpot(101));
        floor.addParkingSpot(new BikeSpot(102));
        ParkingSessionStore store = new ParkingSessionStore();
        EntryParkingService service = new EntryParkingService(
                List.of(floor), new FirstAvailableParkingStrategy(), store);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Integer> first = executor.submit(() -> {
                ready.countDown();
                start.await();
                return service.admitVehicle(new Bike("MP04BB2001"), new EntryGate(1))
                        .allocation().spot().getSpotNumber();
            });
            Future<Integer> second = executor.submit(() -> {
                ready.countDown();
                start.await();
                return service.admitVehicle(new Bike("MP04BB2002"), new EntryGate(2))
                        .allocation().spot().getSpotNumber();
            });
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();
            int firstSpot = first.get(5, TimeUnit.SECONDS);
            int secondSpot = second.get(5, TimeUnit.SECONDS);
            assertNotEquals(firstSpot, secondSpot);
            assertEquals(2, store.size());
            assertEquals(0, floor.getAvailableCount(com.parkengine.enums.SpotType.BIKE));
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void concurrentAdmissionForSameVehicleCreatesOnlyOneSession() throws Exception {
        ParkingFloor floor = new ParkingFloor(1);
        floor.addParkingSpot(new BikeSpot(101));
        floor.addParkingSpot(new BikeSpot(102));
        ParkingSessionStore store = new ParkingSessionStore();
        EntryParkingService service = new EntryParkingService(
                List.of(floor), new FirstAvailableParkingStrategy(), store);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger();
        AtomicInteger duplicates = new AtomicInteger();
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<?> first = executor.submit(() -> admitSameVehicle(
                    service, "MP04CC3001", ready, start, successes, duplicates));
            Future<?> second = executor.submit(() -> admitSameVehicle(
                    service, "mp04cc3001", ready, start, successes, duplicates));
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();
            first.get(5, TimeUnit.SECONDS);
            second.get(5, TimeUnit.SECONDS);
            assertEquals(1, successes.get());
            assertEquals(1, duplicates.get());
            assertEquals(1, store.size());
            assertEquals(1, floor.getAvailableCount(com.parkengine.enums.SpotType.BIKE));
        } finally {
            executor.shutdownNow();
        }
    }

    private void admitSameVehicle(
            EntryParkingService service,
            String registration,
            CountDownLatch ready,
            CountDownLatch start,
            AtomicInteger successes,
            AtomicInteger duplicates) {
        ready.countDown();
        awaitStart(start);
        try {
            service.admitVehicle(new Bike(registration), new EntryGate(1));
            successes.incrementAndGet();
        } catch (VehicleAlreadyParkedException expected) {
            duplicates.incrementAndGet();
        }
    }

    private void awaitStart(CountDownLatch start) {
        try {
            start.await();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Concurrency test interrupted", exception);
        }
    }

    @Test
    void ticketAllowsOnlyOneConcurrentPaymentAttemptClaim() throws Exception {
        ParkingFloor floor = new ParkingFloor(1);
        BikeSpot spot = new BikeSpot(101);
        floor.addParkingSpot(spot);
        Bike bike = new Bike("MP04DD4001");
        floor.occupySpot(spot, bike);
        ParkingTicket ticket = new ParkingTicket(bike, floor, spot);
        ticket.generateBill(new NormalPricingStrategy());

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger claimed = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<?> first = executor.submit(() -> claimPayment(ticket, ready, start, claimed, rejected));
            Future<?> second = executor.submit(() -> claimPayment(ticket, ready, start, claimed, rejected));
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();
            first.get(5, TimeUnit.SECONDS);
            second.get(5, TimeUnit.SECONDS);
            assertEquals(1, claimed.get());
            assertEquals(1, rejected.get());
            assertEquals(com.parkengine.enums.TicketStatus.PAYMENT_PROCESSING, ticket.getStatus());
        } finally {
            executor.shutdownNow();
        }
    }

    private void claimPayment(
            ParkingTicket ticket,
            CountDownLatch ready,
            CountDownLatch start,
            AtomicInteger claimed,
            AtomicInteger rejected) {
        ready.countDown();
        awaitStart(start);
        try {
            ticket.beginPaymentAttempt();
            claimed.incrementAndGet();
        } catch (InvalidTicketStateException expected) {
            rejected.incrementAndGet();
        }
    }

    @Test
    void sameSpotInstanceCanBeRegisteredOnOnlyOneFloorUnderConcurrency() throws Exception {
        ParkingFloor firstFloor = new ParkingFloor(1);
        ParkingFloor secondFloor = new ParkingFloor(2);
        BikeSpot sharedSpot = new BikeSpot(501);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger registered = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<?> first = executor.submit(() -> registerSharedSpot(
                    firstFloor, sharedSpot, ready, start, registered, rejected));
            Future<?> second = executor.submit(() -> registerSharedSpot(
                    secondFloor, sharedSpot, ready, start, registered, rejected));
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();
            first.get(5, TimeUnit.SECONDS);
            second.get(5, TimeUnit.SECONDS);
            assertEquals(1, registered.get());
            assertEquals(1, rejected.get());
            assertEquals(1, firstFloor.getParkingSpots().size()
                    + secondFloor.getParkingSpots().size());
        } finally {
            executor.shutdownNow();
        }
    }

    private void registerSharedSpot(
            ParkingFloor floor,
            BikeSpot spot,
            CountDownLatch ready,
            CountDownLatch start,
            AtomicInteger registered,
            AtomicInteger rejected) {
        ready.countDown();
        awaitStart(start);
        try {
            floor.addParkingSpot(spot);
            registered.incrementAndGet();
        } catch (IllegalArgumentException expected) {
            rejected.incrementAndGet();
        }
    }

    @Test
    void failedAdmissionReleasesVehicleReservationForLaterAttempt() {
        ParkingFloor floor = new ParkingFloor(1);
        ParkingSessionStore store = new ParkingSessionStore();
        EntryParkingService service = new EntryParkingService(
                List.of(floor), new FirstAvailableParkingStrategy(), store);
        Bike vehicle = new Bike("MP04FF6001");
        assertThrows(com.parkengine.exception.NoAvailableParkingSpotException.class,
                () -> service.admitVehicle(vehicle, new EntryGate(1)));

        floor.addParkingSpot(new BikeSpot(601));
        assertDoesNotThrow(() -> service.admitVehicle(vehicle, new EntryGate(1)));
        assertEquals(1, store.size());
    }

    @Test
    void exitCompletionIsClaimedOnceAndObserverRunsOutsideTicketMonitor() throws Exception {
        ParkingFloor floor = new ParkingFloor(1);
        BikeSpot spot = new BikeSpot(101);
        floor.addParkingSpot(spot);
        ParkingSessionStore store = new ParkingSessionStore();
        EntryParkingService entry = new EntryParkingService(
                List.of(floor), new FirstAvailableParkingStrategy(), store);
        ParkingTicket ticket = entry.admitVehicle(new Bike("MP04GG7001"), new EntryGate(1)).ticket();
        ticket.generateBill(new NormalPricingStrategy());
        ticket.beginPaymentAttempt();
        ticket.recordPaymentResult(PaymentResult.success("TX-EXIT-CLAIM", "Paid"));
        ticket.beginExitCompletion();

        CountDownLatch observerStarted = new CountDownLatch(1);
        CountDownLatch allowObserverToFinish = new CountDownLatch(1);
        floor.addObserver(() -> {
            if (!spot.isOccupied()) {
                observerStarted.countDown();
                try {
                    if (!allowObserverToFinish.await(5, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("Timed out waiting for observer release");
                    }
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("Observer test interrupted", exception);
                }
            }
        });

        ExitParkingService exit = new ExitParkingService(new NormalPricingStrategy(), store);
        ExecutorService executor = Executors.newSingleThreadExecutor();
        try {
            Future<?> firstExit = executor.submit(() -> exit.processExit(
                    ticket.getTicketNumber(), new ExitGate(1), amount -> {
                        throw new AssertionError("Payment must already be complete");
                    }));
            assertTrue(observerStarted.await(5, TimeUnit.SECONDS));

            // This must fail promptly while the first observer callback is still blocked.
            assertThrows(PaymentOutcomePendingException.class, () -> exit.processExit(
                    ticket.getTicketNumber(), new ExitGate(2), amount -> {
                        throw new AssertionError("A second payment must not be attempted");
                    }));

            allowObserverToFinish.countDown();
            firstExit.get(5, TimeUnit.SECONDS);
            assertEquals(com.parkengine.enums.TicketStatus.CLOSED, ticket.getStatus());
            assertEquals(0, store.size());
        } finally {
            allowObserverToFinish.countDown();
            executor.shutdownNow();
        }
    }

    @Test
    void concurrentExitRequestsSubmitPaymentOnlyOnce() throws Exception {
        ParkingFloor floor = new ParkingFloor(1);
        BikeSpot spot = new BikeSpot(101);
        floor.addParkingSpot(spot);
        ParkingSessionStore store = new ParkingSessionStore();
        EntryParkingService entry = new EntryParkingService(
                List.of(floor), new FirstAvailableParkingStrategy(), store);
        ParkingTicket ticket = entry.admitVehicle(new Bike("MP04EE5001"), new EntryGate(1)).ticket();
        ExitParkingService exit = new ExitParkingService(new NormalPricingStrategy(), store);

        CountDownLatch paymentStarted = new CountDownLatch(1);
        CountDownLatch allowPaymentToFinish = new CountDownLatch(1);
        AtomicInteger paymentCalls = new AtomicInteger();
        ExecutorService executor = Executors.newSingleThreadExecutor();
        try {
            Future<?> firstExit = executor.submit(() -> exit.processExit(
                    ticket.getTicketNumber(), new ExitGate(1), amount -> {
                        paymentCalls.incrementAndGet();
                        paymentStarted.countDown();
                        try {
                            if (!allowPaymentToFinish.await(5, TimeUnit.SECONDS)) {
                                throw new IllegalStateException("Timed out waiting to finish test payment");
                            }
                        } catch (InterruptedException exception) {
                            Thread.currentThread().interrupt();
                            throw new IllegalStateException("Payment test interrupted", exception);
                        }
                        return PaymentResult.success("TX-CONCURRENT", "Paid");
                    }));

            assertTrue(paymentStarted.await(5, TimeUnit.SECONDS));
            assertThrows(PaymentOutcomePendingException.class, () -> exit.processExit(
                    ticket.getTicketNumber(), new ExitGate(2), amount -> {
                        paymentCalls.incrementAndGet();
                        return PaymentResult.success("TX-DUPLICATE", "Must not execute");
                    }));
            allowPaymentToFinish.countDown();
            firstExit.get(5, TimeUnit.SECONDS);
            assertEquals(1, paymentCalls.get());
            assertEquals(com.parkengine.enums.TicketStatus.CLOSED, ticket.getStatus());
            assertFalse(spot.isOccupied());
        } finally {
            allowPaymentToFinish.countDown();
            executor.shutdownNow();
        }
    }

    @Test
    void manyConcurrentAdmissionsPreserveUniqueSpotsAndBothSessionIndexes() throws Exception {
        int vehicleCount = 12;
        ParkingFloor floor = new ParkingFloor(1);
        for (int spotNumber = 1; spotNumber <= vehicleCount; spotNumber++) {
            floor.addParkingSpot(new BikeSpot(spotNumber));
        }

        ParkingSessionStore store = new ParkingSessionStore();
        EntryParkingService service = new EntryParkingService(
                List.of(floor), new FirstAvailableParkingStrategy(), store);
        CountDownLatch ready = new CountDownLatch(vehicleCount);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(vehicleCount);
        List<Future<ParkingTicket>> admissions = new java.util.ArrayList<>();

        try {
            for (int index = 0; index < vehicleCount; index++) {
                final int vehicleIndex = index;
                admissions.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();
                    return service.admitVehicle(
                            new Bike("MP04LOAD" + String.format("%04d", vehicleIndex)),
                            new EntryGate(vehicleIndex + 1)).ticket();
                }));
            }

            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();

            java.util.Set<Integer> occupiedSpotNumbers = new java.util.HashSet<>();
            for (Future<ParkingTicket> admission : admissions) {
                ParkingTicket ticket = admission.get(10, TimeUnit.SECONDS);
                assertTrue(occupiedSpotNumbers.add(ticket.getSpot().getSpotNumber()));
                assertSame(ticket, store.findByTicketNumber(ticket.getTicketNumber()).orElseThrow());
                assertSame(ticket, store.findByVehicleNumber(
                        ticket.getVehicle().getVehicleNumber()).orElseThrow());
            }

            assertEquals(vehicleCount, occupiedSpotNumbers.size());
            assertEquals(vehicleCount, store.size());
            assertEquals(0, floor.getAvailableCount(com.parkengine.enums.SpotType.BIKE));
            assertEquals(vehicleCount, store.findAll().size());
        } finally {
            executor.shutdownNow();
        }
    }

}
