# Domain Model Tests

- `VehicleTest`: vehicle identity and validation.
- `ParkingSpotTest`: compatibility, occupancy, and expected-vehicle release.
- `ParkingFloorTest`: spot ownership, candidate lookup, atomic claim/release, observers, and counts.
- `ParkingTicketTest`: billing and legal lifecycle transitions.
- `MoneyTest`: exact decimal amount and currency invariants.

These tests should focus on externally observable domain behavior and invariants, not private implementation details.
