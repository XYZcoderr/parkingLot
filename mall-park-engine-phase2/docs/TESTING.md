# Build and Testing Guide

[Back to the root README](../README.md)

## 1. Prerequisites

- Java Development Kit 17 or newer.
- Apache Maven 3.9 or compatible for the standard build/test lifecycle.
- Internet access on the first Maven build if dependencies are not cached.

Check:

```bash
java -version
javac -version
mvn -version
```

## 2. Compile and run the demonstration without Maven

From the repository root:

```bash
rm -rf target/classes
mkdir -p target/classes
find src/main/java -name "*.java" -print0 \
  | xargs -0 javac --release 17 -Xlint:all -Werror -d target/classes
java -cp target/classes com.parkengine.app.MallParkEngineDemo
```

This compiles production sources only. JUnit is a test-scope dependency and is not needed to run the demo.

## 3. Standard Maven commands

```bash
# Compile production and test code, run tests.
mvn clean test

# Run one test class.
mvn -Dtest=ParkingFloorTest test

# Run all tests in the service package by selecting classes explicitly.
mvn -Dtest=ParkingApplicationServiceTest,ParkingSessionStoreTest,ParkingWorkflowIntegrationTest test

# Run concurrency tests.
mvn -Dtest=ConcurrencyConsistencyTest test

# Build the project artifact after tests.
mvn clean package
```

JUnit Jupiter 5.11.4 is configured in `pom.xml`; Surefire 3.5.2 runs the tests.

## 4. Test inventory

There are 15 test classes and 104 test methods in the documented Phase 2 inventory.

| Test class | Main coverage |
|---|---|
| `VehicleTest` | Vehicle construction and identity validation |
| `ParkingSpotTest` | Spot compatibility, occupancy, release, and expected-vehicle protection |
| `ParkingFloorTest` | Spot ownership, allocation, observer registration, availability, and floor coordination |
| `ParkingTicketTest` | Ticket lifecycle, billing, payment transitions, and exit states |
| `MoneyTest` | Currency and exact decimal amount invariants |
| `VehicleFactoryTest` | Supported vehicle construction |
| `FirstAvailableParkingStrategyTest` | Candidate selection and floor order |
| `PricingStrategyTest` | Normal and weekend rate behavior |
| `PaymentStrategyTest` | Simulated payment implementations and result behavior |
| `ParkingDisplayBoardTest` | Observer display behavior and isolation |
| `ParkingErrorTest` | Safe error mapping and stable error codes |
| `ParkingApplicationServiceTest` | Entry/exit application service behavior and expected failures |
| `ParkingSessionStoreTest` | Both indexes, admission reservations, duplicate protection, and cleanup |
| `ParkingWorkflowIntegrationTest` | End-to-end workflows and failure recovery |
| `ConcurrencyConsistencyTest` | Concurrent spot claims, admissions, payment claims, and exit completion |

## 5. How to read a test

Tests generally follow Arrange–Act–Assert:

1. **Arrange:** create the domain objects and dependencies needed for the scenario.
2. **Act:** invoke the public operation under test.
3. **Assert:** verify the returned result, thrown exception, and all relevant state invariants.

A strong test checks more than the method's return value. For example, a failed exit should not remove a replacement vehicle from a parking spot, should not submit payment again, and should preserve a resumable ticket state.

## 6. Concurrency tests

Concurrency tests use Java concurrency primitives such as executors, latches, barriers, and bounded waits. A typical test coordinates multiple workers so they begin competing at approximately the same time, then checks the final invariants rather than assuming a particular thread wins.

Concurrency test success is evidence for the tested scenarios, not a mathematical proof that every possible interleaving is safe. Keep tests bounded and deterministic where possible, and run them repeatedly in continuous integration.

## 7. Verification provenance and limitations

The Phase 2 implementation environment did not have Maven installed. Historical verification used:

- Java 17-target production compilation with `-Xlint:all -Werror`.
- Compilation of test sources against a temporary local JUnit-compatible API.
- Execution using a temporary local JUnit-compatible harness.
- Repeated concurrency stress executions.

This is not official JUnit 5 engine or Maven Surefire execution. The standard `mvn clean test` command remains the authoritative next verification step in an environment with Maven and dependency resolution available.

No line coverage percentage is claimed; JaCoCo or another coverage tool is not configured.
