# Parking Allocation Strategy

- `ParkingStrategy` defines `findAllocation(List<ParkingFloor>, Vehicle)` and returns an optional `ParkingAllocation` candidate. The contract explicitly says selection does not occupy or reserve the spot.
- `FirstAvailableParkingStrategy` searches floors in supplied order and returns the first compatible available spot.

The application service must call `ParkingFloor.tryOccupySpot` after selection. If another thread wins the race, the service retries. This separation is essential for concurrent correctness.
