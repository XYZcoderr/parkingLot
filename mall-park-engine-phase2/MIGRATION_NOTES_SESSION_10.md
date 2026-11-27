# Phase 2 — Session 10: Concurrency, Transactions, and Consistency

## Scope completed

- Made `ParkingSpot` occupancy reads and mutations synchronized. Direct occupancy mutators are now package-private so application callers must go through `ParkingFloor` and cannot bypass floor-level coordination/observer notifications.
- Added a floor-level `ReentrantLock` to `ParkingFloor` to protect spot registration, spot collections, observer registration, availability reads, allocation claims, releases, and counts.
- Added `ParkingFloor.tryOccupySpot`. It verifies ownership and atomically claims a spot under the floor lock. It returns `false` when another request has already claimed the candidate.
- Kept `findAvailableSpot` explicitly as candidate selection, not a reservation. `EntryParkingService` retries selection after a lost claim race.
- Kept observer callbacks outside the floor lock. A snapshot is captured while protected, then callbacks execute after unlocking, avoiding arbitrary observer work while holding the floor lock.
- Made `ParkingSessionStore` thread-safe with `ReentrantReadWriteLock`. Both ticket indexes are updated/removed under one write lock; lookups and snapshots use the read lock.
- Added a `VehicleAdmissionReservation` to `ParkingSessionStore`. It reserves a normalized vehicle registration before allocation, preventing concurrent entry requests for the same vehicle from both progressing. The reservation is consumed by ticket registration or released automatically when the entry workflow exits.
- Made `ParkingTicket` lifecycle reads and transitions synchronized.
- Added `PAYMENT_PROCESSING` to `TicketStatus` and `beginPaymentAttempt()`. Exactly one in-process caller can claim the right to submit a payment attempt.
- External payment code executes outside the ticket monitor. A payment call that throws leaves the ticket in `PAYMENT_PROCESSING`, representing an uncertain outcome; the application must reconcile a provider result instead of blindly resubmitting.
- `recordPaymentResult` accepts a result from an in-process payment attempt or an authoritative asynchronous confirmation for a provider-pending attempt.
- Added `EXIT_PROCESSING` and an atomic exit-completion claim/release lifecycle. Concurrent exit requests cannot release/close the same ticket twice, and the ticket monitor is not held while floor observers execute.
- Added concurrency tests for atomic spot claims, concurrent allocation to distinct spots, duplicate same-vehicle admission, cross-floor spot ownership, admission-reservation cleanup, single payment-attempt claims, and concurrent exit requests.

## Core invariants protected

1. A physical spot can be occupied by at most one vehicle at a time.
2. A spot instance belongs to exactly one floor.
3. Concurrent requests for the same vehicle registration cannot both create active sessions in this process.
4. Ticket-number and vehicle-number indexes are changed atomically from the perspective of readers.
5. Only one caller can claim a payment attempt for a ticket at a time.
6. An uncertain payment attempt is not automatically resubmitted.
7. Only one exit-completion operation for a ticket runs at a time within this process.
8. A session is removed from both indexes only after ticket closure.

## Locking model

| Object | Synchronization | Protected state |
|---|---|---|
| `ParkingSpot` | synchronized methods | Occupying vehicle and floor ownership |
| `ParkingFloor` | `ReentrantLock` | Spot/observer collections and floor-level claim/release operations |
| `ParkingSessionStore` | `ReentrantReadWriteLock` | Both ticket indexes and admission reservations |
| `ParkingTicket` | synchronized lifecycle methods | Ticket status, bill, payment result, exit timestamps |
| `ExitParkingService` | `synchronized(ticket)` during completion | Release, close, and index removal sequence |

Observer callbacks and payment-provider calls are deliberately executed outside internal locks. They are external or potentially slow operations and should not hold domain locks while running.

## Transaction and consistency boundary

This is an in-memory, single-JVM implementation. Locks provide mutual exclusion and visibility inside this process; they do not provide durable transactions, rollback after process failure, or coordination across multiple application instances.

The entry workflow still uses a compensating release if ticket creation/registration fails after a spot has been claimed. The session store makes its two in-memory index updates atomic to concurrent readers through one write lock. The exit workflow remains resumable through ticket states and does not repeat an uncertain payment.

A database-backed implementation will need database transactions, unique constraints, conditional updates/optimistic version checks or row locks, durable payment-attempt records, and provider idempotency/reconciliation. Those are not claimed as implemented here and belong to Backend Engineering / distributed-systems work.

## Important limitations and trade-offs

- `ReentrantLock` is process-local and currently uses the default non-fair acquisition policy.
- A `ParkingStrategy` still selects a candidate before the floor atomically claims it. The entry service retries if another request wins the claim.
- `ParkingFloor` notifications can be observed in an interleaved order under concurrent updates. Observers read current state; strict ordered event delivery would need a serialized event dispatcher or durable event log.
- `ParkingTicket` synchronization protects state transitions in one process. `PAYMENT_PROCESSING` and `EXIT_PROCESSING` are explicit in-flight claims; failed exit completion can return to `EXIT_PENDING` for a later retry. This does not make the ticket durable or coordinate another JVM.
- Ticket identifiers use `AtomicLong`, which is safe for concurrent generation in one JVM but is not a distributed identifier strategy.
- If a payment strategy throws after a provider accepted the request, the ticket remains `PAYMENT_PROCESSING`. The provider result must be reconciled; a new payment must not be submitted blindly.
- A process crash can still lose all in-memory floor, session, and ticket state. Persistence and database transaction boundaries are deferred.

## Verification

- Java 17 production compilation with `-Xlint:all -Werror`: passed.
- All test source files compile against a temporary local JUnit-compatible API: passed.
- Local JUnit-compatible test harness: 88 passed, 0 failed. This is not the official JUnit engine.
- Concurrency stress harness: 800 executions passed, 0 failed (eight concurrency tests repeated 100 times).
- Maven/Surefire is not installed in the environment; official Maven/JUnit execution has not been run.
