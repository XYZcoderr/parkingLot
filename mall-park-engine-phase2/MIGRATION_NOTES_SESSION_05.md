# Phase 2 — Session 05 Migration Notes

## Scope

Refactored parking allocation policy into a dedicated Strategy abstraction. The migrated project does not yet contain `ParkingLot` or `EntryGate`; application-level wiring remains for the later application-service/gate migration session.

## Changes

- Added `strategy/parking/ParkingStrategy` as a functional interface.
- Added `strategy/parking/FirstAvailableParkingStrategy` as the default first-available allocation policy.
- Changed the strategy result from a bare `ParkingSpot` concept to `Optional<ParkingAllocation>`, preserving both the selected floor and spot.
- Added immutable `model/ParkingAllocation` record. It validates non-null references and verifies that the spot belongs to the selected floor.
- Kept `ParkingFloor.findAvailableSpot(Vehicle)` as a floor-local capability: it finds the first available compatible spot on that floor.
- The strategy traverses floors in the supplied order and delegates spot compatibility/availability checks to each floor.
- Strategy selection does not mutate or reserve a spot. Occupancy remains an explicit floor/spot operation.
- Added JUnit tests for ordering, compatibility, occupied spots, no availability, null inputs, ownership consistency, non-mutating selection, and strategy substitution.

## Design decisions

- `Optional<ParkingAllocation>` makes the no-allocation outcome explicit rather than using `null`.
- Returning floor and spot together avoids the original second scan through all floors to rediscover the selected floor.
- The strategy does not own the parking data and does not perform occupancy mutation. It only chooses a candidate.
- First-available order is defined by the order of the supplied floors and each floor's registered spot order.
- Nearest-spot and best-fit strategies are not added because the current model has no distance, coordinates, dimensions, or capacity attributes to support those policies meaningfully.
- Selection followed by occupation is still vulnerable to a race between choosing and claiming a spot. Atomic reservation/locking is deferred to Session 10 (concurrency, transactions, consistency).
- `ParkingLot` integration is deferred because that class has not yet been migrated into the Phase 2 project. The strategy contract is ready for that integration.

## Verification

- Production sources compiled with Java 17.
- A standalone smoke test verified first-available selection, floor/spot result consistency, no-mutation selection, and no-capacity behavior.
- JUnit tests were added but not executed because Maven is unavailable in the environment.
