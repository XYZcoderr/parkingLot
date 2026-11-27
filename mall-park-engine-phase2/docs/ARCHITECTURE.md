# Architecture Overview

[Back to the root README](../README.md)

## 1. Architectural style

Mall ParkEngine is a small object-oriented domain/application core. It is not a full layered web application yet. The domain model owns the parking concepts and invariants; application services coordinate use cases; strategies supply replaceable policies; observer implementations react to availability changes; and the demo class manually wires the objects.

## 2. Runtime component view

```mermaid
flowchart TB
    subgraph Composition[Composition / Demo]
        APP[MallParkEngineDemo]
    end
    subgraph Application[Application services]
        ENTRY[EntryParkingService]
        EXIT[ExitParkingService]
        STORE[ParkingSessionStore]
    end
    subgraph Domain[Domain model and contracts]
        VEH[Vehicle hierarchy]
        FLOOR[ParkingFloor]
        SPOT[ParkingSpot hierarchy]
        TICKET[ParkingTicket]
        VALUE[Money / ParkingBill / PaymentResult]
        CONTRACTS[PricingStrategy / ParkingObserver]
    end
    subgraph Policies[Policy implementations]
        ALLOC[FirstAvailableParkingStrategy]
        PRICE[NormalPricingStrategy / WeekendPricingStrategy]
        PAY[Card / Cash / UPI simulated strategies]
    end
    subgraph Presentation[Observer implementation]
        BOARD[ParkingDisplayBoard]
    end
    APP --> ENTRY
    APP --> EXIT
    APP --> FLOOR
    APP --> STORE
    APP --> BOARD
    ENTRY --> STORE
    ENTRY --> ALLOC
    ENTRY --> FLOOR
    ENTRY --> TICKET
    EXIT --> STORE
    EXIT --> PRICE
    EXIT --> PAY
    EXIT --> TICKET
    FLOOR --> SPOT
    FLOOR --> CONTRACTS
    BOARD -. implements .-> CONTRACTS
    PRICE -. implements .-> CONTRACTS
```

## 3. Package responsibilities

| Package | Role | Main types |
|---|---|---|
| `app` | Runnable composition example | `MallParkEngineDemo` |
| `enums` | Closed sets of domain states and types | `VehicleType`, `SpotType`, `TicketStatus`, `PaymentStatus` |
| `model` | Entities, value objects, and domain-owned contracts | `Vehicle`, `ParkingSpot`, `ParkingFloor`, `ParkingTicket`, `Money`, `ParkingBill`, `PaymentResult`, `PricingStrategy`, `ParkingObserver` |
| `factory` | Vehicle construction | `VehicleFactory` |
| `gate` | Validated terminal identifiers | `EntryGate`, `ExitGate` |
| `service` | Application workflows and active-session indexing | `EntryParkingService`, `ExitParkingService`, `ParkingSessionStore`, result records |
| `strategy.parking` | Allocation policy | `ParkingStrategy`, `FirstAvailableParkingStrategy` |
| `strategy.pricing` | Pricing policy implementations | `NormalPricingStrategy`, `WeekendPricingStrategy` |
| `strategy.payment` | Payment contract and simulations | `PaymentStrategy`, `CardPaymentStrategy`, `CashPaymentStrategy`, `UPIPaymentStrategy` |
| `observer` | Display observer implementation | `ParkingDisplayBoard` |
| `exception` | Domain/application failures and safe error mapping | `ParkingFailure`, `ParkingError`, `ParkingErrorCode`, specific exceptions |
| `validation` | Reusable input validation | `ParkingValidation` |

Every package contains a local README with its detailed class list and relationships.

## 4. Main class relationships

```mermaid
classDiagram
    class Vehicle {
        <<abstract>>
        -String vehicleNumber
        -VehicleType vehicleType
        +getVehicleNumber()
        +getVehicleType()
    }
    Vehicle <|-- Bike
    Vehicle <|-- Car
    Vehicle <|-- Truck

    class ParkingSpot {
        <<abstract>>
        -int spotNumber
        -SpotType spotType
        -Vehicle vehicle
        +isOccupied()
        +tryParkVehicle(vehicle)
        +removeVehicle(expectedVehicle)
        +canFitVehicle(vehicle)*
    }
    ParkingSpot <|-- BikeSpot
    ParkingSpot <|-- CarSpot
    ParkingSpot <|-- TruckSpot

    ParkingFloor "1" o-- "many" ParkingSpot
    ParkingTicket "1" --> "1" Vehicle
    ParkingTicket "1" --> "1" ParkingFloor
    ParkingTicket "1" --> "1" ParkingSpot
    ParkingFloor ..> ParkingObserver : notifies
    ParkingDisplayBoard ..|> ParkingObserver
    NormalPricingStrategy ..|> PricingStrategy
    WeekendPricingStrategy ..|> PricingStrategy
    FirstAvailableParkingStrategy ..|> ParkingStrategy
    CardPaymentStrategy ..|> PaymentStrategy
    CashPaymentStrategy ..|> PaymentStrategy
    UPIPaymentStrategy ..|> PaymentStrategy
    EntryParkingService --> ParkingStrategy
    EntryParkingService --> ParkingSessionStore
    ExitParkingService --> ParkingSessionStore
    ExitParkingService --> PricingStrategy
    ExitParkingService --> PaymentStrategy
```

## 5. Dependency direction

The `model` package owns the `PricingStrategy` and `ParkingObserver` contracts. Implementations live outside the domain package and depend inward on these contracts. This avoids the earlier package cycles between `model` and the pricing/observer implementation packages.

The application services depend on policy abstractions for allocation, pricing, and payment. One known boundary remains: the services currently depend on the concrete in-memory `ParkingSessionStore`. Phase 3 should introduce a repository port so an in-memory adapter and a PostgreSQL adapter can be substituted.

## 6. Composition root

`MallParkEngineDemo` is the composition root for the example. It constructs:

1. A `ParkingFloor` and its spots.
2. A `ParkingDisplayBoard` and registers it as an observer.
3. A `ParkingSessionStore`.
4. An `EntryParkingService` with `FirstAvailableParkingStrategy`.
5. An `ExitParkingService` with `NormalPricingStrategy`.
6. A vehicle and a simulated payment strategy when invoking the use cases.

There is no dependency-injection framework in this phase. Explicit construction makes object ownership and dependencies visible for learning.

## 7. Design patterns and where they are used

| Pattern / principle | Application |
|---|---|
| Simple Factory | `VehicleFactory` selects the concrete vehicle class from `VehicleType`. |
| Strategy | Parking allocation, pricing, and payment behaviors are represented by contracts and interchangeable implementations. |
| Observer | `ParkingFloor` notifies registered `ParkingObserver` instances after successful occupancy changes. |
| State machine | `ParkingTicket` controls legal transitions through `TicketStatus`. |
| Value Object | `Money`, `ParkingBill`, `PaymentResult`, and `ParkingAllocation` model values and results. |
| Dependency Inversion | Application workflows consume policy interfaces; domain owns pricing and observer contracts. |
| Encapsulation / aggregate boundary | `ParkingFloor` controls spot ownership, atomic claim/release, and its observer collection. |

There is no Singleton implementation in the final refactored source. The original system review discussed it, but the current application composition is explicit and the store/floor instances are created by the caller.

## 8. Important boundaries

- `ParkingFloor` is the owner of its registered spot instances.
- `ParkingSpot` protects its own occupancy state; floor methods coordinate ownership and observer notifications.
- `ParkingTicket` protects its lifecycle transitions.
- `ParkingSessionStore` owns active-session indexes and admission reservations.
- Application services coordinate workflows but do not make the system durable.
- The payment implementations are simulations only.
