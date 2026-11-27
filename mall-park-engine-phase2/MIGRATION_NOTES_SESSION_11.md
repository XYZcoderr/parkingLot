# Phase 2 — Session 11: Unit, Integration, and Concurrency Tests

## Scope completed

- Reviewed the existing 88-test baseline from Session 10 before adding new coverage.
- Added `ParkingSessionStoreTest` with nine tests for dual-index registration, normalized vehicle lookup, duplicate registration protection, admission reservation lifecycle, reservation ownership, index removal, immutable snapshots, and blank lookup validation.
- Added `ParkingWorkflowIntegrationTest` with five end-to-end/failure-recovery tests for complete entry-to-exit, pricing failure isolation, protection against releasing a spot occupied by another vehicle, uncertain/null payment outcomes, and recovery of interrupted session-index cleanup.
- Expanded `ConcurrencyConsistencyTest` with a twelve-thread admission scenario. It verifies unique physical spot allocation and consistent ticket-number and vehicle-number lookups for every admitted vehicle.
- Kept tests deterministic where possible by coordinating concurrent starts with `CountDownLatch`, collecting worker outcomes with `Future`, and using bounded waits.
- Retained the existing unit tests for domain models, factories, strategies, observers, error mapping, and application services.

## Test organization

| Test area | Main responsibility | Representative classes |
|---|---|---|
| Domain unit tests | Validate one object's invariants and state transitions | `MoneyTest`, `ParkingSpotTest`, `ParkingTicketTest`, `VehicleTest` |
| Strategy/factory/observer unit tests | Validate replaceable policies and collaboration contracts | `VehicleFactoryTest`, `FirstAvailableParkingStrategyTest`, `PricingStrategyTest`, `PaymentStrategyTest`, `ParkingDisplayBoardTest` |
| Application and store tests | Validate orchestration, indexing, and failure behavior | `ParkingApplicationServiceTest`, `ParkingSessionStoreTest`, `ParkingWorkflowIntegrationTest` |
| Concurrency tests | Validate invariants under simultaneous operations | `ConcurrencyConsistencyTest` |

## Additional business invariants covered

1. Registering a session makes both ticket and vehicle indexes available consistently.
2. A vehicle registration is normalized before lookup and reservation.
3. A duplicate vehicle registration cannot partially register a second ticket.
4. An admission reservation blocks competing registration and is released when abandoned.
5. A reservation can register only a ticket for the reserved vehicle.
6. Removing a session removes both indexes for the exact ticket instance.
7. Returned session snapshots cannot mutate internal store state.
8. A pricing failure does not start payment or release the vehicle's spot.
9. Exit completion does not release a spot that has been occupied by a different vehicle.
10. A failed exit completion returns to a resumable state without repeating payment.
11. A null/uncertain payment response is not blindly resubmitted.
12. A closed ticket can be used to finish session-index cleanup after an interrupted workflow.
13. Twelve simultaneous admissions receive twelve distinct spots and remain correctly indexed.

## Verification

- Java 17 production compilation with `-Xlint:all -Werror`: passed.
- All test source files compiled against the temporary local JUnit-compatible API: passed.
- Local JUnit-compatible test harness: **103 passed, 0 failed**.
- Concurrency stress harness: **900 executions passed, 0 failed** (nine concurrency tests repeated 100 times).
- The observer-isolation test intentionally emits a warning when a deliberately failing observer is exercised; the test passes and verifies that later observers still run.
- Maven/Surefire is not installed in this environment. The official JUnit 5 engine has not been run here. Run `mvn clean test` in an environment with Maven and dependency resolution available before treating the official build as verified.
- No line-coverage percentage is claimed; JaCoCo or another coverage instrumentation tool has not been configured.

## Recommended commands in a Maven-enabled environment

Run the complete suite:

```bash
mvn clean test
```

Run only the concurrency suite:

```bash
mvn -Dtest=ConcurrencyConsistencyTest test
```

Run the new session-store and workflow integration tests:

```bash
mvn -Dtest=ParkingSessionStoreTest,ParkingWorkflowIntegrationTest test
```

## Testing boundaries

- These tests validate the current in-memory, single-JVM application.
- They do not prove correctness across multiple server instances or a database.
- They do not replace database integration tests, provider contract tests, load tests, chaos tests, or production observability.
- Stress repetition is useful for exposing timing-sensitive defects but is not a mathematical proof that every thread interleaving is safe.
- Official JUnit/Surefire execution remains an environment-level verification task because Maven is unavailable here.
