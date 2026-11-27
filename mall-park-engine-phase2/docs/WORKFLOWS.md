# Business Workflows and Diagrams

[Back to the root README](../README.md)

## 1. Vehicle entry — sequence diagram

```mermaid
sequenceDiagram
    actor Driver
    participant Demo as Caller / Gate
    participant Entry as EntryParkingService
    participant Store as ParkingSessionStore
    participant Strategy as ParkingStrategy
    participant Floor as ParkingFloor
    participant Spot as ParkingSpot
    participant Ticket as ParkingTicket

    Driver->>Demo: Arrive with vehicle
    Demo->>Entry: admitVehicle(vehicle, entryGate)
    Entry->>Store: reserveVehicle(registration)
    Store-->>Entry: Admission reservation
    Entry->>Strategy: findAllocation(floors, vehicle)
    Strategy->>Floor: findAvailableSpot(vehicle)
    Floor-->>Strategy: Candidate spot
    Strategy-->>Entry: ParkingAllocation
    Entry->>Floor: tryOccupySpot(spot, vehicle)
    Floor->>Spot: tryParkVehicle(vehicle)
    Spot-->>Floor: Claimed
    Floor-->>Entry: true
    Entry->>Ticket: new ParkingTicket(vehicle, floor, spot)
    Entry->>Store: register(ticket, reservation)
    Store-->>Entry: Both indexes updated
    Entry-->>Demo: EntryParkingResult
    Demo-->>Driver: Ticket and spot details
```

### Entry activity diagram

```mermaid
flowchart TD
    A([Vehicle arrives]) --> B[Validate vehicle and gate]
    B --> C[Reserve vehicle registration]
    C --> D[Ask allocation strategy for candidate]
    D --> E{Candidate found?}
    E -->|No| X[Raise no available spot]
    E -->|Yes| F[Verify selected floor belongs to configured lot]
    F --> G[Atomically claim spot]
    G --> H{Claim won?}
    H -->|No| D
    H -->|Yes| I[Create ticket]
    I --> J[Register ticket in both indexes]
    J --> K{Registration successful?}
    K -->|Yes| L([Return entry result])
    K -->|No| M[Conditionally release expected vehicle]
    M --> N[Preserve original failure; attach compensation failure if any]
    N --> X
```

The strategy only selects a candidate. `ParkingFloor.tryOccupySpot` is the atomic claim boundary. A candidate can become occupied after selection, so the application service retries selection when the claim returns `false`.

## 2. Vehicle exit — sequence diagram

```mermaid
sequenceDiagram
    actor Driver
    participant Exit as ExitParkingService
    participant Store as ParkingSessionStore
    participant Ticket as ParkingTicket
    participant Pricing as PricingStrategy
    participant Payment as PaymentStrategy
    participant Floor as ParkingFloor
    participant Spot as ParkingSpot

    Driver->>Exit: processExit(ticketNumber, exitGate, paymentStrategy)
    Exit->>Store: findByTicketNumber(ticketNumber)
    Store-->>Exit: Ticket
    Exit->>Ticket: generateBill(pricingStrategy)
    Ticket->>Pricing: calculatePrice(vehicle, billableHours)
    Pricing-->>Ticket: Money
    Ticket-->>Exit: Immutable ParkingBill
    Exit->>Ticket: beginPaymentAttempt()
    Note over Exit,Ticket: Ticket moves to PAYMENT_PROCESSING
    Exit->>Payment: pay(bill.amount)
    Payment-->>Exit: PaymentResult
    Exit->>Ticket: recordPaymentResult(result)
    alt Payment successful
        Exit->>Ticket: beginExitCompletion / claimExitCompletion
        Note over Exit,Ticket: Ticket moves to EXIT_PROCESSING
        Exit->>Floor: releaseSpot(spot, expectedVehicle)
        Floor->>Spot: removeVehicle(expectedVehicle)
        Spot-->>Floor: Released only if identity matches
        Floor-->>Exit: Release result
        Exit->>Ticket: closeTicket()
        Exit->>Store: remove(ticket)
        Exit-->>Driver: completed ExitParkingResult
    else Payment failed or pending
        Exit-->>Driver: Non-completed result / reconciliation required
    end
```

### Exit activity diagram

```mermaid
flowchart TD
    A([Exit request]) --> B[Find active ticket]
    B --> C{Ticket already CLOSED?}
    C -->|Yes| D[Retry session-index cleanup]
    D --> Z([Return completed result])
    C -->|No| E[Generate or recover existing bill]
    E --> F{Payment state}
    F -->|PAYMENT_PROCESSING| P[Do not submit again; reconcile]
    F -->|PAYMENT_PENDING| G[Claim payment attempt]
    F -->|PAYMENT_FAILED| H[Retry same bill]
    F -->|PAID / EXIT_PENDING| J[Continue exit completion]
    G --> I[Call payment implementation outside ticket monitor]
    H --> I
    I --> K{Payment outcome}
    K -->|Failed| L([Return not completed])
    K -->|Pending / uncertain| P
    K -->|Success| J
    J --> M[Claim EXIT_PROCESSING]
    M --> N[Release spot only for ticket's expected vehicle]
    N --> O[Close ticket]
    O --> Q[Remove both session indexes]
    Q --> Z
```

## 3. Payment failure and uncertainty

A payment failure and an unknown payment outcome are not equivalent.

- `FAILED` means the payment implementation/provider reported a failure. The ticket can enter `PAYMENT_FAILED`; retry uses the existing bill.
- `PENDING` means the provider has not finalized the result. The ticket remains pending and requires an authoritative confirmation.
- An exception thrown during a provider call can mean the request was accepted but the response was lost. The ticket remains `PAYMENT_PROCESSING`, preventing blind resubmission.

The application method `recordPaymentConfirmation` assumes the caller has already authenticated and verified the provider confirmation. Webhook authentication and reconciliation jobs are not implemented in this project.

## 4. Observer notification

```mermaid
sequenceDiagram
    participant Caller
    participant Floor as ParkingFloor
    participant Spot as ParkingSpot
    participant Board as ParkingDisplayBoard

    Caller->>Floor: tryOccupySpot / releaseSpot
    Floor->>Floor: Acquire floor lock
    Floor->>Spot: Atomic occupancy change
    Floor->>Floor: Copy observer snapshot
    Floor->>Floor: Release floor lock
    Floor->>Board: update()
    Board->>Floor: getAvailableCount(...)
    Floor-->>Board: Availability counts
    Board-->>Caller: Display output (through callback)
```

Callbacks run after the floor lock is released. An observer exception is logged and isolated so it does not undo the already-completed occupancy change or prevent later observers from being notified.
