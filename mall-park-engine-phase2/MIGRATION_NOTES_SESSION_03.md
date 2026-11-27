# Phase 2 — Session 03: VehicleFactory and ParkingSpot Refactoring

## Scope
- Added `com.parkengine.factory.VehicleFactory` as a non-instantiable Simple Factory.
- Added null validation for the requested vehicle type.
- Made vehicle identity fields immutable and validated vehicle registration numbers.
- Normalized registration numbers by trimming surrounding whitespace and converting to uppercase using `Locale.ROOT`.
- Made parking spot identity fields immutable and validated positive spot numbers.
- Removed the redundant `occupied` boolean. Occupancy is now derived from whether a vehicle reference exists.
- Made `parkVehicle` enforce non-null input, unoccupied state, and vehicle/spot compatibility.
- Fixed `removeVehicle` to return the removed vehicle.
- Made spot state-transition methods final so subclasses cannot bypass the base invariants.
- Simplified compatibility checks and made them null-safe.
- Added JUnit 5 tests for factory creation, input validation, compatibility, occupancy, and removal.

## Deliberately deferred
- Custom domain exceptions remain for Session 09.
- Floor ownership and duplicate spot registration remain for Session 04.
- Allocation result redesign remains for Session 05.
- Ticket, pricing, payment, concurrency, and application workflow changes remain in their dedicated sessions.

## Compatibility note
Registration numbers are now normalized to uppercase and trimmed. This prevents case/whitespace variants from being treated as different vehicle identifiers in future lookup maps. The accepted registration format is not restricted by a country-specific regular expression.

## Verification
Production sources were compiled with Java 17 using `javac --release 17`. A standalone smoke test exercised the factory and all parking spot state transitions. Maven/JUnit execution depends on Maven being installed and dependency resolution being available in the build environment.
