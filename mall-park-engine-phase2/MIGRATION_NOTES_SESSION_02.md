# Phase 2 — Session 02 Migration Notes

## Scope completed

Migrated the original single-file domain types into the Maven package structure:

- `enums`: `VehicleType`, `SpotType`, `TicketStatus`
- `model`: `Vehicle`, `Bike`, `Car`, `Truck`, `ParkingSpot`, `BikeSpot`, `CarSpot`, `TruckSpot`, `ParkingFloor`, `ParkingTicket`
- `observer`: `ParkingObserver` (moved as a required dependency of `ParkingFloor`)

Each public top-level Java type now has its own source file. Package declarations and imports have been added. Field naming was normalized from `VehicleNumber` to `vehicleNumber`; this does not change the public getter contract.

## Deliberately not migrated yet

The following remain for their planned sessions:

- `VehicleFactory` — Session 03
- `ParkingDisplayBoard` and observer lifecycle improvements — Session 04
- `ParkingStrategy` and implementations — Session 05
- Pricing and payment strategies — Session 06
- Entry and exit workflow classes — Session 08
- `ParkingLot` and console application wiring — later workflow/application sessions

## Behavior-preservation note

This session is a structural migration, not a correctness-fix session. Known defects from the audit remain intentionally visible for their scheduled sessions. In particular:

- `ParkingSpot.parkVehicle()` still does not enforce `canFitVehicle()`.
- `ParkingSpot.removeVehicle()` still returns `null` after removal.
- `ParkingTicket` still uses the original static counter, `LocalDateTime`, and minute-based duration calculation.
- `ParkingFloor` retains the original observer and collection behavior.

These are tracked defects, not endorsements of the current behavior.

## Verification

- Compiled all migrated production Java sources with `javac --release 17` successfully.
- Maven is not installed in the execution environment, so `mvn test` could not be run here.
- The console application is not yet runnable because its factory, strategies, gates, central coordinator, display board, and `Main` entry point are intentionally scheduled for later migration sessions.
