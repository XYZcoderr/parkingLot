# Concurrency, Transactions, and Consistency

[Back to the root README](../README.md)

## 1. Why synchronization is needed

Two entry gates can inspect the same available spot before either has occupied it. Candidate selection and resource claiming must therefore be separate operations:

- `ParkingFloor.findAvailableSpot(vehicle)` finds a candidate; it does not reserve it.
- `ParkingFloor.tryOccupySpot(spot, vehicle)` performs the atomic claim.

Only one thread can successfully claim a given spot through the floor's lock and the spot's synchronized occupancy method. A losing thread searches again.

## 2. Synchronization map

| Shared state | Protection | Reason |
|---|---|---|
| One spot's vehicle reference | Synchronized `ParkingSpot` methods | Protect occupancy and identity-checked removal |
| Floor spot/observer collections and claim/release operations | `ReentrantLock` in `ParkingFloor` | Coordinate ownership, occupancy changes, snapshots, and observer registration |
| Ticket lifecycle and payment/exit claims | Synchronized `ParkingTicket` methods | Serialize legal state transitions |
| Session ticket and vehicle indexes; admission reservations | `ReentrantReadWriteLock` in `ParkingSessionStore` | Allow concurrent reads and exclusive consistent updates |

## 3. Atomic spot claiming

The allocation strategy returns a `ParkingAllocation` candidate. The floor then validates that the spot belongs to it and claims it while holding the floor lock. The spot itself also synchronizes its occupancy operation. The service retries after a lost race.

## 4. Conditional release and stale work

An old exit workflow must not release a spot after another vehicle has occupied it. The final implementation uses:

- `ParkingSpot.removeVehicle(expectedVehicle)`
- `ParkingFloor.releaseSpot(spot, expectedVehicle)`

The expected vehicle identity comparison and removal happen while the floor lock is held. An empty spot returns `false` to support safe retries. A different occupying vehicle causes `VehicleNotOccupyingSpotException` and is not removed.

The same conditional release is used by entry compensation so stale cleanup cannot remove a replacement vehicle.

## 5. Duplicate vehicle admission

`ParkingSessionStore.reserveVehicle(registration)` creates an admission reservation before the entry workflow allocates a spot. A second concurrent request for the same normalized registration cannot reserve it. The reservation is consumed when the ticket is registered and automatically released when the reservation scope closes without successful registration.

The try-with-resources pattern in `EntryParkingService` ensures reservation cleanup on exceptional paths.

## 6. Ticket lifecycle claims

The ticket uses explicit intermediate states:

- `PAYMENT_PROCESSING` claims the payment submission.
- `EXIT_PROCESSING` claims physical exit completion.

The state transition is synchronized, but external payment calls and observer callbacks happen outside internal locks. This keeps critical sections short and prevents application callbacks from running while a ticket or floor lock is held.

## 7. Locking versus transactions

These are different mechanisms:

| Mechanism | Scope | What it provides | What it does not provide |
|---|---|---|---|
| Java monitor / `synchronized` | One object in one JVM | Mutual exclusion and visibility for synchronized access | Durability or cross-process coordination |
| `ReentrantLock` | Shared object in one JVM | Explicit lock acquisition/release and mutual exclusion | Database atomicity or cross-instance coordination |
| `ReadWriteLock` | Shared object in one JVM | Concurrent readers and exclusive writers | Persistence |
| Database transaction | Database transaction | Atomic commit/rollback and isolation according to database configuration | Automatic coordination with arbitrary external providers |
| Distributed lock | Participating processes | Cross-process coordination when correctly designed | A substitute for database constraints and durable invariants |

The current application is single-JVM and in-memory. The locks do not coordinate separate server processes.

## 8. Compensation versus database rollback

Entry admission can occupy a spot and then fail while creating/registering a ticket. The service attempts a compensating release. If compensation also fails, the original exception remains primary and the compensation failure is attached as a suppressed exception.

This is not a database transaction. It is an in-memory recovery technique. In Phase 3, persistent allocation and ticket registration should be protected by database transactions, conditional updates, unique constraints, and/or optimistic version checks.

## 9. Invariants to preserve

1. A spot belongs to one floor only.
2. A spot holds at most one vehicle.
3. A vehicle has at most one active or in-progress admission in one session store.
4. A successful admission creates a ticket and updates both session indexes.
5. A ticket's generated bill is immutable.
6. Only one in-process payment attempt is claimed at a time.
7. Uncertain payment outcomes are reconciled, not blindly resubmitted.
8. Only a paid ticket proceeds to exit completion.
9. Only one in-process exit completion is claimed at a time.
10. A ticket can release only its expected vehicle from its spot.
11. Removing a session requires both indexes to refer to the exact ticket.
12. Observer failures do not roll back a successful spot change.

## 10. Production scaling boundary

With multiple application instances, each process has its own Java locks and heap. A lock in Instance A cannot block Instance B. A production backend should rely on shared durable coordination such as database conditional updates, row locks, unique constraints, and optimistic versioning. Distributed locks may be evaluated for specific workflows but should not replace durable data invariants.
