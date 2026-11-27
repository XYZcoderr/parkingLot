# Phase 2 — Session 08 Migration Notes

## Scope

Refactor the entry and exit workflow into thin gate identifiers and application services. Connect the previously migrated vehicle factory/domain models, parking allocation strategy, ticket lifecycle, pricing strategy, payment strategy, and floor operations.

## New production source

- `gate/EntryGate.java`: validated physical entry-gate identity.
- `gate/ExitGate.java`: validated physical exit-gate identity.
- `service/ParkingSessionStore.java`: in-memory active-ticket indexes by ticket number and normalized vehicle registration.
- `service/EntryParkingService.java`: coordinates duplicate-vehicle validation, allocation, spot occupancy, ticket creation, and session registration.
- `service/EntryParkingResult.java`: captures entry gate, allocation, and issued ticket.
- `service/ExitParkingService.java`: coordinates bill generation, payment attempts, payment confirmation, spot release, ticket closure, and session removal.
- `service/ExitParkingResult.java`: captures exit gate, bill, payment result, and completion outcome.

## Important design decisions

1. Gates are boundary identities, not application orchestrators. Use cases live in application services.
2. `ParkingStrategy` selects a `ParkingAllocation`; the entry service owns the side effect of occupying the selected spot.
3. Entry is compensating: if ticket creation or session indexing fails after spot occupation, the service releases the spot before propagating the failure.
4. The session store maintains both ticket-number and vehicle-number indexes and removes both only if they reference the same ticket instance.
5. Exit generates the bill once. A failed payment retry reuses the same immutable bill.
6. A pending payment is not blindly resubmitted. `recordPaymentConfirmation` accepts an authoritative asynchronous provider result after external verification.
7. `TicketStatus.EXIT_PENDING` separates payment success from completion of physical spot release. This permits an interrupted release/close workflow to resume without another payment attempt.
8. If the spot is already empty while the ticket is `EXIT_PENDING`, the exit service treats release as already completed and continues closing the ticket.
9. The services and in-memory store are intentionally not thread-safe. Concurrent admissions/exits, durable persistence, transactions, and payment idempotency are deferred to Session 10 and Phase 3.
10. Payment strategies remain simulations; no real payment provider integration is claimed.

## Ticket lifecycle extension

`PAID -> EXIT_PENDING -> CLOSED`

`beginExitCompletion()` transitions a paid ticket into exit completion. `closeTicket()` now requires `EXIT_PENDING`, because the application service must release the physical spot before closing the visit.

## Verification

- Java 17 production sources compile with `javac --release 17 -Xlint:all`.
- Standalone Session 08 smoke test passes for admission, failed payment, successful retry, spot release, active-session cleanup, and pending-payment resubmission protection.
- JUnit test methods: 75 across 11 test classes.
- Maven/JUnit execution was not performed because Maven is unavailable in the environment.

## Deferred

- Thread safety and atomic reservation: Session 10.
- Database-backed session repository and transaction boundaries: Phase 3.
- Durable payment attempts, idempotency keys, provider signature verification, webhook authentication, and reconciliation: Phase 3.
- Domain exception hierarchy: Session 09.
