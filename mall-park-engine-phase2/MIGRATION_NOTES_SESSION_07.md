# Phase 2 — Session 07: Ticket Lifecycle, Billing, and State Management

## Scope

Refactored `ParkingTicket` into a lifecycle-aware domain entity. Added an immutable bill snapshot, deterministic time handling, validated state transitions, payment outcome recording, and safe retry behavior. Pricing and payment strategies remain separate contracts.

## Changed production classes

- `enums/TicketStatus.java`: expanded ticket states to `ACTIVE`, `PAYMENT_PENDING`, `PAYMENT_FAILED`, `PAID`, and `CLOSED`.
- `model/ParkingTicket.java`: immutable visit identity; validates vehicle/floor/spot relationships; uses `Instant` and injectable `Clock`; creates one bill snapshot; records payment outcomes; allows retry after failure; permits closure only after confirmed payment.
- `model/ParkingBill.java`: immutable billing snapshot containing entry/exit instants, actual duration, billable hours, and `Money` amount.

## Lifecycle

```text
ACTIVE
  | generateBill(pricingStrategy)
  v
PAYMENT_PENDING
  | payment SUCCESS          | payment FAILED          | payment PENDING
  v                          v                         v
PAID                    PAYMENT_FAILED             PAYMENT_PENDING
  | retryPayment() from PAYMENT_FAILED                |
  |------------------------------> PAYMENT_PENDING    |
  | closeTicket()                                      |
  v                                                    |
CLOSED                                                 |
```

A failed payment can be retried against the same immutable bill. A pending payment must be resolved before closure. A ticket cannot be closed before payment success.

## Billing rules

- The original minimum-one-hour rule is preserved.
- Any started hour is rounded up: 60 minutes = 1 billable hour; 61 minutes = 2 billable hours.
- `Instant` represents absolute timestamps; `Duration` measures elapsed time.
- The exit instant and bill amount are frozen when the bill is generated, so payment retries do not extend the parking duration or change the amount.
- The pricing strategy is called once per ticket bill generation. If it throws or returns null, the ticket remains `ACTIVE` and no partial bill state is stored.

## Design decisions

1. `ParkingTicket` owns the visit lifecycle and its state invariants; it does not invoke payment providers itself.
2. Payment processing remains an application orchestration responsibility. The application calls `PaymentStrategy`, then records its `PaymentResult` on the ticket.
3. `ParkingBill` is a value snapshot and cannot be modified after generation.
4. `Clock` injection makes time-dependent tests deterministic.
5. Ticket identifiers use `AtomicLong` to avoid duplicate increments from concurrent threads, although full ticket lifecycle concurrency control remains deferred to Session 10.
6. The constructor verifies that the selected spot belongs to the supplied floor and is occupied by the exact supplied vehicle instance.
7. Ticket closure records `closedAt`; it does not release the parking spot. Spot release and exit workflow orchestration belong to Session 08.

## Tests added

`ParkingTicketTest` covers active initialization, invalid construction, exact vehicle/spot association, minimum and ceiling billing, immutable bill generation, duplicate billing rejection, invalid exit timestamps, failed payment retry, pending-to-success transition, close-after-success, duplicate close, invalid payment transitions, and no partial mutation on pricing failure.

## Verification

- Production sources compiled with `javac --release 17`.
- Standalone Session 07 smoke test passed.
- JUnit tests were authored but not executed because Maven is not installed in the environment.

## Deferred

- ExitGate and application service orchestration, including releasing the spot after payment: Session 08.
- Domain-specific exception taxonomy: Session 09.
- Atomic payment/ticket transitions, duplicate requests, idempotency, and concurrent close attempts: Session 10.
- Full integration and concurrency tests: Session 11.
- Durable payment attempt history, database persistence, gateway callbacks, reconciliation, refunds, and outbox/event processing: Backend Engineering phase.
