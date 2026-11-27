# Complete Project Structure

[Back to the root README](../README.md)

This tree is generated from the Phase 2 project directory and excludes Maven build output (`target/`). It includes package-level READMEs added during the documentation handover.

```text
mall-park-engine-phase2/
├── docs/
│   ├── ARCHITECTURE.md
│   ├── CLASS_CATALOG.md
│   ├── CONCURRENCY.md
│   ├── DECISIONS_AND_LIMITATIONS.md
│   ├── PROJECT_STRUCTURE.md
│   ├── TESTING.md
│   └── WORKFLOWS.md
├── src/
│   ├── main/
│   │   └── java/
│   │       └── com/
│   │           └── parkengine/
│   │               ├── app/
│   │               │   ├── MallParkEngineDemo.java
│   │               │   └── README.md
│   │               ├── enums/
│   │               │   ├── PaymentStatus.java
│   │               │   ├── README.md
│   │               │   ├── SpotType.java
│   │               │   ├── TicketStatus.java
│   │               │   └── VehicleType.java
│   │               ├── exception/
│   │               │   ├── InvalidParkingInputException.java
│   │               │   ├── InvalidTicketStateException.java
│   │               │   ├── NoAvailableParkingSpotException.java
│   │               │   ├── ParkingError.java
│   │               │   ├── ParkingErrorCode.java
│   │               │   ├── ParkingFailure.java
│   │               │   ├── ParkingResourceOwnershipException.java
│   │               │   ├── ParkingSessionIntegrityException.java
│   │               │   ├── ParkingSpotUnavailableException.java
│   │               │   ├── ParkingTicketNotFoundException.java
│   │               │   ├── PaymentOutcomePendingException.java
│   │               │   ├── PricingConfigurationException.java
│   │               │   ├── README.md
│   │               │   ├── VehicleAlreadyParkedException.java
│   │               │   ├── VehicleNotCompatibleWithSpotException.java
│   │               │   └── VehicleNotOccupyingSpotException.java
│   │               ├── factory/
│   │               │   ├── README.md
│   │               │   └── VehicleFactory.java
│   │               ├── gate/
│   │               │   ├── EntryGate.java
│   │               │   ├── ExitGate.java
│   │               │   └── README.md
│   │               ├── model/
│   │               │   ├── Bike.java
│   │               │   ├── BikeSpot.java
│   │               │   ├── Car.java
│   │               │   ├── CarSpot.java
│   │               │   ├── Money.java
│   │               │   ├── ParkingAllocation.java
│   │               │   ├── ParkingBill.java
│   │               │   ├── ParkingFloor.java
│   │               │   ├── ParkingObserver.java
│   │               │   ├── ParkingSpot.java
│   │               │   ├── ParkingTicket.java
│   │               │   ├── PaymentResult.java
│   │               │   ├── PricingStrategy.java
│   │               │   ├── README.md
│   │               │   ├── Truck.java
│   │               │   ├── TruckSpot.java
│   │               │   └── Vehicle.java
│   │               ├── observer/
│   │               │   ├── ParkingDisplayBoard.java
│   │               │   └── README.md
│   │               ├── service/
│   │               │   ├── EntryParkingResult.java
│   │               │   ├── EntryParkingService.java
│   │               │   ├── ExitParkingResult.java
│   │               │   ├── ExitParkingService.java
│   │               │   ├── ParkingSessionStore.java
│   │               │   └── README.md
│   │               ├── strategy/
│   │               │   ├── parking/
│   │               │   │   ├── FirstAvailableParkingStrategy.java
│   │               │   │   ├── ParkingStrategy.java
│   │               │   │   └── README.md
│   │               │   ├── payment/
│   │               │   │   ├── CardPaymentStrategy.java
│   │               │   │   ├── CashPaymentStrategy.java
│   │               │   │   ├── PaymentStrategy.java
│   │               │   │   ├── README.md
│   │               │   │   └── UPIPaymentStrategy.java
│   │               │   ├── pricing/
│   │               │   │   ├── NormalPricingStrategy.java
│   │               │   │   ├── README.md
│   │               │   │   └── WeekendPricingStrategy.java
│   │               │   └── README.md
│   │               └── validation/
│   │                   ├── ParkingValidation.java
│   │                   └── README.md
│   └── test/
│       └── java/
│           └── com/
│               └── parkengine/
│                   ├── concurrency/
│                   │   ├── ConcurrencyConsistencyTest.java
│                   │   └── README.md
│                   ├── exception/
│                   │   ├── ParkingErrorTest.java
│                   │   └── README.md
│                   ├── factory/
│                   │   ├── README.md
│                   │   └── VehicleFactoryTest.java
│                   ├── model/
│                   │   ├── MoneyTest.java
│                   │   ├── ParkingFloorTest.java
│                   │   ├── ParkingSpotTest.java
│                   │   ├── ParkingTicketTest.java
│                   │   ├── README.md
│                   │   └── VehicleTest.java
│                   ├── observer/
│                   │   ├── ParkingDisplayBoardTest.java
│                   │   └── README.md
│                   ├── service/
│                   │   ├── ParkingApplicationServiceTest.java
│                   │   ├── ParkingSessionStoreTest.java
│                   │   ├── ParkingWorkflowIntegrationTest.java
│                   │   └── README.md
│                   ├── strategy/
│                   │   ├── parking/
│                   │   │   ├── FirstAvailableParkingStrategyTest.java
│                   │   │   └── README.md
│                   │   ├── payment/
│                   │   │   ├── PaymentStrategyTest.java
│                   │   │   └── README.md
│                   │   ├── pricing/
│                   │   │   ├── PricingStrategyTest.java
│                   │   │   └── README.md
│                   │   └── README.md
│                   └── README.md
├── .gitignore
├── DOCUMENTATION_HANDOVER.md
├── MIGRATION_NOTES_SESSION_02.md
├── MIGRATION_NOTES_SESSION_03.md
├── MIGRATION_NOTES_SESSION_04.md
├── MIGRATION_NOTES_SESSION_05.md
├── MIGRATION_NOTES_SESSION_06.md
├── MIGRATION_NOTES_SESSION_07.md
├── MIGRATION_NOTES_SESSION_08.md
├── MIGRATION_NOTES_SESSION_09.md
├── MIGRATION_NOTES_SESSION_10.md
├── MIGRATION_NOTES_SESSION_11.md
├── MIGRATION_NOTES_SESSION_12.md
├── pom.xml
└── README.md
```

## Top-level files

| Path | Purpose |
|---|---|
| `.gitignore` | Excludes Maven output and common IDE metadata from version control. |
| `pom.xml` | Maven coordinates, Java 17 compiler target, JUnit Jupiter test dependency, and Surefire configuration. |
| `README.md` | Main project guide, quick start, workflows, links, limitations, and learning path. |
| `DOCUMENTATION_HANDOVER.md` | Records the documentation deliverables and verification performed in this handover. |
| `MIGRATION_NOTES_SESSION_02.md` … `MIGRATION_NOTES_SESSION_12.md` | Session-by-session migration decisions, code changes, and verification notes. |
| `docs/` | Architecture, workflow, concurrency, testing, structure, class catalogue, and decision documentation. |
| `src/main/java/` | Production domain/application code and runnable demo. |
| `src/test/java/` | JUnit test source organized by production responsibility. |

## How to navigate the source

- Start at `app/MallParkEngineDemo.java` to see how objects are wired.
- Follow `service/EntryParkingService.java` for vehicle admission.
- Follow `service/ExitParkingService.java` for billing, payment, and exit.
- Follow `model/ParkingFloor.java` and `model/ParkingSpot.java` for resource ownership and concurrency boundaries.
- Follow `model/ParkingTicket.java` for ticket lifecycle transitions.
- Open the matching package README for a local explanation.
