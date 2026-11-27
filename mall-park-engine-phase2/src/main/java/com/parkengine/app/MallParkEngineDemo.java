package com.parkengine.app;

import com.parkengine.enums.VehicleType;
import com.parkengine.factory.VehicleFactory;
import com.parkengine.gate.EntryGate;
import com.parkengine.gate.ExitGate;
import com.parkengine.model.BikeSpot;
import com.parkengine.model.CarSpot;
import com.parkengine.model.ParkingFloor;
import com.parkengine.model.ParkingTicket;
import com.parkengine.model.TruckSpot;
import com.parkengine.model.Vehicle;
import com.parkengine.observer.ParkingDisplayBoard;
import com.parkengine.service.EntryParkingResult;
import com.parkengine.service.EntryParkingService;
import com.parkengine.service.ExitParkingResult;
import com.parkengine.service.ExitParkingService;
import com.parkengine.service.ParkingSessionStore;
import com.parkengine.strategy.parking.FirstAvailableParkingStrategy;
import com.parkengine.strategy.payment.UPIPaymentStrategy;
import com.parkengine.strategy.pricing.NormalPricingStrategy;
import java.util.List;

/**
 * Runnable composition example for the in-memory Mall ParkEngine domain core.
 * This is a demonstration entry point, not a production server bootstrap.
 */
public final class MallParkEngineDemo {

    private MallParkEngineDemo() {
    }

    public static void main(String[] args) {
        System.out.println("========== MALL PARKENGINE DEMO ==========");

        // 1. Create a floor and register its physical parking resources.
        ParkingFloor groundFloor = new ParkingFloor(1);
        groundFloor.addParkingSpot(new BikeSpot(101));
        groundFloor.addParkingSpot(new CarSpot(201));
        groundFloor.addParkingSpot(new TruckSpot(301));

        // 2. Attach a display observer. It receives updates after occupancy changes.
        ParkingDisplayBoard displayBoard = new ParkingDisplayBoard(groundFloor);
        groundFloor.addObserver(displayBoard);

        // 3. Compose application services with replaceable policies and in-memory state.
        ParkingSessionStore sessionStore = new ParkingSessionStore();
        EntryParkingService entryService = new EntryParkingService(
                List.of(groundFloor),
                new FirstAvailableParkingStrategy(),
                sessionStore);
        ExitParkingService exitService = new ExitParkingService(
                new NormalPricingStrategy(),
                sessionStore);

        // 4. Create a vehicle and admit it through an entry gate.
        Vehicle vehicle = VehicleFactory.createVehicle(
                VehicleType.BIKE,
                "DEMO-BIKE-1001");
        EntryParkingResult entry = entryService.admitVehicle(
                vehicle,
                new EntryGate(1));
        ParkingTicket ticket = entry.ticket();

        System.out.println("\n--- ENTRY CONFIRMED ---");
        System.out.println("Entry gate       : " + entry.gateNumber());
        System.out.println("Vehicle          : " + ticket.getVehicle().getVehicleNumber());
        System.out.println("Floor            : " + entry.allocation().floor().getFloorNumber());
        System.out.println("Spot             : " + entry.allocation().spot().getSpotNumber());
        System.out.println("Ticket number    : " + ticket.getTicketNumber());
        System.out.println("Ticket status    : " + ticket.getStatus());

        // 5. Process exit. UPI is simulated; no real provider or money movement is involved.
        ExitParkingResult exit = exitService.processExit(
                ticket.getTicketNumber(),
                new ExitGate(1),
                new UPIPaymentStrategy());

        System.out.println("\n--- EXIT RESULT ---");
        System.out.println("Exit gate        : " + exit.gateNumber());
        System.out.println("Billable hours   : " + exit.bill().billableHours());
        System.out.println("Amount           : " + exit.bill().amount());
        System.out.println("Payment status   : "
                + exit.paymentOutcome().map(result -> result.status().name()).orElse("UNKNOWN"));
        System.out.println("Exit completed   : " + exit.completed());
        System.out.println("Ticket status    : " + ticket.getStatus());
        System.out.println("Active sessions  : " + sessionStore.size());
        System.out.println("Available bikes  : "
                + groundFloor.getAvailableCount(com.parkengine.enums.SpotType.BIKE));
        System.out.println("\n========== DEMO FINISHED ==========");
    }
}
