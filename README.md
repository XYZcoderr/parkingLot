# Parking Lot System — Evolution by Phases

This repository documents the deliberate evolution of a Java parking-lot system: from a single-file console program to a modular application core, then to a backend service, and finally to high-level system design. It is intended as a learning project for Java, object-oriented design, low-level design (LLD), and system-design thinking.

## Project status

| Phase | Focus | Status | Location |
| --- | --- | --- | --- |
| 1 | Build the complete domain flow in one Java file | Complete | [`mall-park-engine-phase1`](mall-park-engine-phase1) |
| 2 | Refactor the Phase 1 design into packages, services, tests, and Maven | Complete | [`mall-park-engine-phase2`](mall-park-engine-phase2) |
| 3 | Expose the modular core through a backend and REST APIs | Planned | To be added |
| 4 | Document high-level design (HLD), scalability, deployment, and trade-offs | Planned | To be added |

> The phases are intentionally kept side by side. This makes the design journey visible: readers can compare the original single-file implementation with the modular version before the backend is introduced.

## What the system models

The parking-lot domain currently supports vehicle admission, compatible spot allocation, ticket creation, billing, simulated payment, vehicle exit, and availability updates. It covers bikes, cars, and trucks across parking floors.

Key concepts include:

- vehicle and parking-spot hierarchies;
- automatic allocation of a compatible available spot;
- ticket lifecycle and parking-bill generation;
- normal and weekend pricing policies;
- cash, card, and UPI payment strategy simulations;
- entry and exit gates;
- duplicate-vehicle prevention and active-session tracking;
- observer-driven parking display updates.

## Phase-by-phase journey

### Phase 1 — one-file Java implementation

Phase 1 proves the parking-lot use case end to end in [`ParkingLotProject.java`](mall-park-engine-phase1/ParkingLotProject.java). All classes live in one source file so a reader can focus on the object model and workflows without navigating packages or build tooling.

It demonstrates OOP fundamentals—abstraction, inheritance, interfaces, polymorphism, and encapsulation—alongside Singleton, Factory, Strategy, and Observer patterns. It is a console application with options to park a vehicle, exit a vehicle, search for a vehicle, and view parking availability.

Run it with a JDK:

```bash
cd mall-park-engine-phase1
javac ParkingLotProject.java
java ParkingLotProject
```

See the [Phase 1 guide](mall-park-engine-phase1/README.md) for the menu and design-pattern details.

### Phase 2 — modular Java application core

Phase 2 preserves the business behavior while separating responsibilities into a standard Maven layout. The result is a Java 17 application core with domain models, services, strategies, factories, observers, validation, error mapping, tests, and an executable demo.

The important refactoring moves are:

1. Extract domain entities and value objects from the monolithic file.
2. Isolate policies behind interfaces, so parking allocation, pricing, and payment methods can vary independently.
3. Move orchestration into entry and exit services instead of placing it in UI-facing code.
4. Add an in-memory session store, validation, domain-specific failures, and lifecycle protections.
5. Add unit, workflow/integration, and concurrency-consistency tests.
6. Use Maven and Java packages to make the codebase easier to navigate, test, and extend.

Run the demo or tests:

```bash
cd mall-park-engine-phase2

# Compile and run the executable demo without Maven.
mkdir -p target/classes
find src/main/java -name "*.java" -print0 | xargs -0 javac --release 17 -Xlint:all -Werror -d target/classes
java -cp target/classes com.parkengine.app.MallParkEngineDemo

# Or run the Maven test suite.
mvn clean test
```

Start with the [Phase 2 guide](mall-park-engine-phase2/README.md). It links to the architecture, workflows, test strategy, concurrency notes, class catalogue, and refactoring-session history.

Current Phase 2 boundary: it is a single-process, in-memory Java core. It does not yet provide HTTP endpoints, authentication, database persistence, real payment-provider integration, or deployment configuration.

### Phase 3 — backend and APIs (planned)

Phase 3 will turn the Phase 2 application core into a backend service. The plan is to keep the domain rules in the core and add adapters at the application boundary.

Planned scope:

- Spring Boot application bootstrap and configuration;
- REST controllers for vehicle entry, ticket lookup, billing, payment, exit, and availability;
- request/response DTOs plus input validation and consistent error responses;
- repository abstractions with PostgreSQL persistence and transactions;
- API documentation, integration tests, and environment-based configuration;
- authentication/authorization and observability decisions as the API surface matures.

The exact endpoints, schema, and provider contracts will be documented with the Phase 3 implementation. None of these capabilities should be assumed to exist yet.

### Phase 4 — high-level design (planned)

Phase 4 will describe how the backend evolves from one service instance into a production-oriented system. The emphasis will be architecture and trade-offs rather than merely adding code.

Planned HLD topics:

- component and deployment diagrams;
- API, database, cache, and asynchronous-event boundaries;
- scalability, availability, and multi-instance concurrency;
- idempotency, payment reconciliation, and failure recovery;
- data model, indexing, retention, and migration strategy;
- security, monitoring, logging, alerting, and operational runbooks;
- load assumptions, bottlenecks, alternatives, and design decisions.

## Repository layout

```text
parkingLot/
├── README.md                         # This roadmap and entry point
├── .gitignore                        # Repository-wide local/build exclusions
├── mall-park-engine-phase1/
│   ├── ParkingLotProject.java         # Single-file console implementation
│   ├── README.md
│   └── .gitignore
└── mall-park-engine-phase2/
    ├── pom.xml                        # Java 17 Maven build
    ├── src/main/java/com/parkengine/  # Modular application code
    ├── src/test/java/com/parkengine/  # JUnit tests
    ├── docs/                          # Architecture, workflows, testing, etc.
    ├── README.md
    └── .gitignore
```

## Suggested learning path

1. Run Phase 1 and read the one source file from top to bottom.
2. Compare its responsibilities with the Phase 2 package structure.
3. Run the Phase 2 demo and test suite.
4. Read Phase 2's architecture and workflow documents before designing Phase 3 APIs.
5. Use the planned Phase 3 boundaries to keep web, persistence, and provider concerns outside the domain model.
6. Capture Phase 4 HLD decisions as the backend design becomes concrete.

## GitHub checklist

Before committing, verify that only source, documentation, and intentional configuration files are staged:

```bash
git status
git add README.md .gitignore mall-park-engine-phase1 mall-park-engine-phase2
git diff --cached --check
```

The `.gitignore` files exclude compiled classes, Maven output, IDE metadata, operating-system files, logs, and local environment overrides. Do not commit `target/`, `*.class`, `.idea/`, `.vscode/`, `.DS_Store`, or credentials.

## Requirements

- Phase 1: a JDK compatible with the source (JDK 21 is recommended by its local README).
- Phase 2: JDK 17+; Maven 3.9+ for the standard test lifecycle.

## Contributing to the next phase

Keep each phase independently runnable and document the transition it makes. When adding Phase 3 or Phase 4, update this table, add the new directory to the layout, and link the new phase's own README here.

