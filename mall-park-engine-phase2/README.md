# Mall ParkEngine — Complete Project Guide

A Java 17 Low-Level Design project for a mall parking-lot automation domain. This repository contains the refactored domain and application core, an executable in-memory demonstration (`MallParkEngineDemo`), package-level documentation, architecture diagrams, and unit, integration, failure-recovery, and concurrency tests.

> **Current scope:** this is a single-process Java application core with in-memory session storage and simulated payment strategies. It is not yet a Spring Boot web service, does not persist data to a database, and does not contact real payment providers.

## 1. Start here

If you are new to the repository, read these documents in order:

1. [Architecture overview](docs/ARCHITECTURE.md) — the layers, package responsibilities, dependency direction, and important design choices.
2. [Project structure](docs/PROJECT_STRUCTURE.md) — the complete source and test tree, with an explanation of each folder.
3. [Class catalogue](docs/CLASS_CATALOG.md) — what every production Java class is responsible for.
4. [Workflow diagrams](docs/WORKFLOWS.md) — entry, exit, payment, and failure paths with sequence and activity diagrams.
5. [Concurrency and consistency](docs/CONCURRENCY.md) — locks, reservations, invariants, and the limits of in-process synchronization.
6. [Build and testing guide](docs/TESTING.md) — commands to compile, run the demo, and execute tests.
7. [Decisions and limitations](docs/DECISIONS_AND_LIMITATIONS.md) — design trade-offs and work intentionally deferred to later phases.

Each production package and each test package also has a local `README.md`. Open the README inside a package when you are working in that section.

## 2. Prerequisites

| Requirement | Version / notes |
|---|---|
| Java Development Kit | Java 17 or newer; source and bytecode target are Java 17 |
| Apache Maven | Maven 3.9 or compatible; required for the standard test lifecycle |
| IDE (optional) | IntelliJ IDEA, Eclipse, or Visual Studio Code with Java support |
| Git (optional) | Useful for version control and reviewing the session-by-session changes |

Verify the tools:

```bash
java -version
javac -version
mvn -version
```

The Maven build uses JUnit Jupiter 5.11.4 for tests. Maven resolves the test dependency using the `pom.xml` file.

## 3. Get the project running

Run these commands from the repository root — the directory containing `pom.xml`.

### Option A: run the complete demonstration (JDK only)

The demo is an executable composition example. It creates a floor, registers bike/car/truck spots, attaches a display observer, creates the application services, admits a bike, calculates a bill, performs a simulated UPI payment, completes exit, and prints the resulting state.

```bash
# Compile all production source files for Java 17.
mkdir -p target/classes
find src/main/java -name "*.java" -print0 \
  | xargs -0 javac --release 17 -Xlint:all -Werror -d target/classes

# Run the demonstration.
java -cp target/classes com.parkengine.app.MallParkEngineDemo
```

Expected high-level result:

- Vehicle `DEMO-BIKE-1001` is admitted through entry gate 1.
- The first available bike spot (101) is allocated.
- A ticket is created.
- The normal pricing policy calculates a one-hour minimum charge.
- The simulated UPI strategy returns `SUCCESS`.
- The ticket reaches `CLOSED`.
- The active session store becomes empty and the spot becomes available again.

The exact ticket number is generated at runtime and may differ between runs. The demo does not charge real money.

### Option B: run the Maven test suite

```bash
mvn clean test
```

Useful targeted commands:

```bash
# Run only one test class.
mvn -Dtest=ParkingTicketTest test

# Run all concurrency consistency tests.
mvn -Dtest=ConcurrencyConsistencyTest test

# Run the application workflow tests.
mvn -Dtest=ParkingApplicationServiceTest,ParkingWorkflowIntegrationTest test

# Package the project after tests.
mvn clean package
```

### Option C: open it in an IDE

1. Open the directory containing `pom.xml` as a Maven project.
2. Set the project language level and SDK to Java 17 or newer.
3. Allow Maven to import dependencies.
4. Run `com.parkengine.app.MallParkEngineDemo` to see the end-to-end demonstration.
5. Run tests under `src/test/java` using the IDE's JUnit 5 runner.

## 4. How the application is wired together

The demo class is the composition root for this in-memory example. It manually constructs the domain objects and injects policies and stores into the application services.

```mermaid
flowchart TD
    Demo[ MallParkEngineDemo ] --> Floor[ ParkingFloor ]
    Demo --> Store[ ParkingSessionStore ]
    Demo --> Entry[ EntryParkingService ]
    Demo --> Exit[ ExitParkingService ]
    Demo --> Observer[ ParkingDisplayBoard ]
    Demo --> VehicleFactory[ VehicleFactory ]
    Entry --> ParkingPolicy[ FirstAvailableParkingStrategy ]
    Entry --> Store
    Entry --> Floor
    Exit --> Pricing[ NormalPricingStrategy ]
    Exit --> Payment[ UPIPaymentStrategy ]
    Exit --> Store
    Floor --> Spot[ ParkingSpot hierarchy ]
    Floor --> Observer
    Entry --> Ticket[ ParkingTicket ]
    Exit --> Ticket
```

Important distinction: `ParkingStrategy`, `PricingStrategy`, `PaymentStrategy`, and `ParkingObserver` are contracts. The demo chooses concrete implementations. A different allocation, pricing, payment, or observer implementation can be supplied without rewriting the complete entry/exit workflow.

## 5. Main business capabilities

| Capability | Main entry point | Supporting classes |
|---|---|---|
| Create a vehicle | `VehicleFactory.createVehicle(...)` | `Vehicle`, `Bike`, `Car`, `Truck`, `VehicleType` |
| Configure a floor | `ParkingFloor.addParkingSpot(...)` | `ParkingSpot`, `BikeSpot`, `CarSpot`, `TruckSpot` |
| Find an allocation candidate | `ParkingStrategy.findAllocation(...)` | `FirstAvailableParkingStrategy`, `ParkingAllocation` |
| Admit a vehicle | `EntryParkingService.admitVehicle(...)` | `ParkingSessionStore`, `ParkingTicket`, `EntryGate` |
| Calculate a bill | `ParkingTicket.generateBill(...)` | `PricingStrategy`, `NormalPricingStrategy`, `WeekendPricingStrategy`, `Money`, `ParkingBill` |
| Process payment | `ExitParkingService.processExit(...)` | `PaymentStrategy`, `PaymentResult`, `TicketStatus` |
| Complete vehicle exit | `ExitParkingService.processExit(...)` | `ParkingFloor.releaseSpot(...)`, `ParkingSessionStore.remove(...)` |
| Observe availability | `ParkingObserver.update()` | `ParkingDisplayBoard` |
| Map expected errors | `ParkingError.from(...)` | `ParkingFailure`, `ParkingErrorCode`, domain exceptions |

## 6. Ticket lifecycle

```mermaid
stateDiagram-v2
    [*] --> ACTIVE: Entry is registered
    ACTIVE --> PAYMENT_PENDING: Bill generated
    PAYMENT_PENDING --> PAYMENT_PROCESSING: Payment attempt claimed
    PAYMENT_PROCESSING --> PAID: Provider reports success
    PAYMENT_PROCESSING --> PAYMENT_FAILED: Provider reports failure
    PAYMENT_PROCESSING --> PAYMENT_PENDING: Provider reports pending
    PAYMENT_FAILED --> PAYMENT_PENDING: Retry same bill
    PAID --> EXIT_PENDING: Exit completion begins
    EXIT_PENDING --> EXIT_PROCESSING: Exit claim acquired
    EXIT_PROCESSING --> CLOSED: Expected vehicle released
    EXIT_PROCESSING --> EXIT_PENDING: Recoverable exit failure
```

A provider result that is uncertain must be reconciled; it must not trigger an automatic duplicate payment submission. See [workflow diagrams](docs/WORKFLOWS.md) and [concurrency notes](docs/CONCURRENCY.md).

## 7. Project layout

The complete file-by-file tree is maintained in [docs/PROJECT_STRUCTURE.md](docs/PROJECT_STRUCTURE.md). At the top level:

```text
mall-park-engine-phase2/
├── README.md
├── pom.xml
├── docs/
├── MIGRATION_NOTES_SESSION_02.md ... MIGRATION_NOTES_SESSION_12.md
└── src/
    ├── main/java/com/parkengine/
    └── test/java/com/parkengine/
```

## 8. Repository inventory

- 54 production Java source files, including the runnable demo.
- 15 test classes and 104 test methods.
- 24 package-level README files across production and test packages.
- 7 focused documents under `docs/`, in addition to the root guide and session migration notes.

The Session 12 migration note records the 53 production files that existed before the documentation handover added `MallParkEngineDemo`.

## 8. Test strategy

The test suite is organized around behavior, not only around implementation classes:

- **Unit tests:** domain values, vehicles, spots, floors, tickets, factories, pricing, payment, observers, and error mapping.
- **Application tests:** admission, exit, active-session registration, payment state transitions, cleanup, and failure recovery.
- **Concurrency tests:** simultaneous spot claims, duplicate vehicle admission, payment claims, and exit completion.
- **Regression tests:** previously discovered bugs remain covered, including a stale exit attempt not releasing a replacement vehicle.

See [docs/TESTING.md](docs/TESTING.md) for the class-by-class test inventory and recommended commands.

## 10. Important engineering boundaries

- The active-session store is in-memory. Restarting the process loses active sessions.
- Java locks coordinate threads in this one JVM only. They do not coordinate multiple application instances.
- Card, cash, and UPI strategies are simulations; no real provider integration or money movement occurs.
- Payment confirmation is documented as an authoritative result that must be authenticated by the caller. Webhook signature verification is not implemented here.
- There is no Spring Boot bootstrap, HTTP API, database, Redis, authentication, or deployment configuration in this phase.
- Console display methods remain in some domain classes and are documented as presentation-layer cleanup for a future phase.
- Official Maven/JUnit execution must be run in a Maven-enabled environment. Historical Phase 2 verification used a temporary local JUnit-compatible harness because Maven was unavailable in the implementation environment. Do not interpret that harness as the official JUnit engine.

See [docs/DECISIONS_AND_LIMITATIONS.md](docs/DECISIONS_AND_LIMITATIONS.md).

## 11. Documentation handover

The documentation consolidation and runnable demo were completed after the twelve refactoring sessions. See [DOCUMENTATION_HANDOVER.md](DOCUMENTATION_HANDOVER.md) for its scope and verification record.

## 12. Phase 2 history

All twelve Phase 2 refactoring sessions are complete. Session-by-session decisions are preserved in:

- `MIGRATION_NOTES_SESSION_02.md`
- `MIGRATION_NOTES_SESSION_03.md`
- `MIGRATION_NOTES_SESSION_04.md`
- `MIGRATION_NOTES_SESSION_05.md`
- `MIGRATION_NOTES_SESSION_06.md`
- `MIGRATION_NOTES_SESSION_07.md`
- `MIGRATION_NOTES_SESSION_08.md`
- `MIGRATION_NOTES_SESSION_09.md`
- `MIGRATION_NOTES_SESSION_10.md`
- `MIGRATION_NOTES_SESSION_11.md`
- `MIGRATION_NOTES_SESSION_12.md`

## 13. Suggested learning path

1. Start with `Vehicle`, `Bike`, `Car`, and `Truck` to understand inheritance and domain identity.
2. Read `ParkingSpot` and its subclasses to understand encapsulation and polymorphic compatibility.
3. Read `ParkingFloor` to understand aggregate ownership, locking, and observer notification.
4. Read `ParkingStrategy` and `FirstAvailableParkingStrategy` to understand Strategy.
5. Read `ParkingSessionStore` to understand indexed state and admission reservations.
6. Read `ParkingTicket` to understand lifecycle state machines and billing.
7. Read `EntryParkingService` and `ExitParkingService` to understand application orchestration.
8. Run the demo and follow the sequence diagrams.
9. Read the matching tests and deliberately change a rule to observe which tests protect it.

**Next architectural phase:** introduce a Spring Boot composition root, repository abstraction, PostgreSQL persistence and transactions, REST controllers, request/response models, and real provider adapters. Do not assume those capabilities already exist in this repository.
