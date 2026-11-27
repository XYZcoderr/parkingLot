# Domain Enumerations

This package contains finite sets of values used by the domain model.

| Enum | Meaning | Used by |
|---|---|---|
| `VehicleType` | Supported vehicle categories: `BIKE`, `CAR`, `TRUCK` | Vehicles, factory, pricing |
| `SpotType` | Supported physical parking spot categories | Spot subclasses, availability counts |
| `TicketStatus` | Parking visit, payment, and exit lifecycle | `ParkingTicket`, `ExitParkingService` |
| `PaymentStatus` | Payment outcome: `SUCCESS`, `FAILED`, `PENDING` | `PaymentResult` and exit workflow |

`TicketStatus` is a lifecycle state machine, not merely a display label. Review [workflow diagrams](../../../../../../docs/WORKFLOWS.md) before adding a state. Any new state needs legal transitions, service behavior, and tests.
