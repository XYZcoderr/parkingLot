# Application Service Tests

- `ParkingApplicationServiceTest`: entry/exit service behavior and domain failure paths.
- `ParkingSessionStoreTest`: two-index consistency, reservations, duplicate protection, and cleanup.
- `ParkingWorkflowIntegrationTest`: end-to-end entry/payment/exit and recovery scenarios.

These tests verify collaboration across domain and service classes. Keep assertions on final state as well as returned results.
