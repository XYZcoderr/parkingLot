# Application Services and Session Store

This package coordinates business use cases. It should orchestrate domain objects rather than duplicate their invariants.

## `EntryParkingService`

`admitVehicle(vehicle, entryGate)` reserves the vehicle registration, asks the allocation strategy for a candidate, validates floor ownership, atomically claims the spot, creates a ticket, and registers the ticket. If ticket/session registration fails after occupancy, it attempts an expected-vehicle conditional release.

## `ExitParkingService`

`processExit(ticketNumber, exitGate, paymentStrategy)` finds the ticket, creates or reuses the bill, claims a payment attempt, calls the payment strategy outside the ticket monitor, records the result, claims exit completion, conditionally releases the expected vehicle, closes the ticket, and removes the session. `recordPaymentConfirmation` applies an authoritative result after the caller verifies authenticity.

## `ParkingSessionStore`

The in-memory store maintains two indexes: ticket number to ticket and normalized vehicle registration to ticket. It also manages vehicle admission reservations. Its read/write lock protects index and reservation operations.

## Result records

- `EntryParkingResult` returns gate, allocation, and ticket.
- `ExitParkingResult` returns gate, ticket, bill, optional payment outcome, and completion flag.

The store is not durable and is not a repository abstraction yet. Phase 3 should introduce a repository port before adding PostgreSQL. See [concurrency](../../../../../../docs/CONCURRENCY.md) and [workflow diagrams](../../../../../../docs/WORKFLOWS.md).
