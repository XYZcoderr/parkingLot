# Production Class Catalogue

[Back to the root README](../README.md)

This catalogue explains the responsibility and collaboration of every production Java type in the current project. For package-level guidance, also open the `README.md` inside the relevant source directory.

## `app`

| Type | Responsibility and connections |
|---|---|
| `MallParkEngineDemo` | Runnable composition root. Constructs floors/spots, observer, store, strategies, application services, and executes one entry-to-exit scenario. |

## `enums`

| Type | Responsibility and connections |
|---|---|
| `VehicleType` | Supported vehicle categories used by vehicles, factory, and pricing policies. |
| `SpotType` | Supported physical spot categories used by spot subclasses and floor availability counts. |
| `TicketStatus` | Ticket lifecycle state, including payment and exit in-progress states. |
| `PaymentStatus` | Provider/payment outcome: success, failure, or pending. |

## `model`

| Type | Responsibility and connections |
|---|---|
| `Vehicle` | Abstract base for immutable vehicle registration and type. |
| `Bike` | Concrete bike vehicle. |
| `Car` | Concrete car vehicle. |
| `Truck` | Concrete truck vehicle. |
| `ParkingSpot` | Abstract parking resource. Owns occupancy, spot identity, and floor assignment; exposes synchronized occupancy operations. |
| `BikeSpot` | Accepts compatible bike vehicles. |
| `CarSpot` | Accepts compatible car vehicles. |
| `TruckSpot` | Accepts compatible truck vehicles. |
| `ParkingFloor` | Owns registered spots and observers; coordinates atomic claim/release, candidate lookup, and availability counts. |
| `ParkingTicket` | Represents one vehicle visit, bill, payment outcome, and synchronized lifecycle. |
| `ParkingAllocation` | Immutable candidate pair of floor and spot returned by the parking strategy. |
| `Money` | Currency-aware exact decimal monetary value. |
| `ParkingBill` | Immutable billing snapshot containing entry/exit time, duration, billable hours, and amount. |
| `PaymentResult` | Immutable payment outcome with status and optional reference/message. |
| `PricingStrategy` | Domain-owned contract for calculating a `Money` amount from vehicle and billable hours. |
| `ParkingObserver` | Domain-owned notification contract called after floor availability changes. |

## `factory`

| Type | Responsibility and connections |
|---|---|
| `VehicleFactory` | Simple Factory that maps `VehicleType` to `Bike`, `Car`, or `Truck`. |

## `gate`

| Type | Responsibility and connections |
|---|---|
| `EntryGate` | Validated positive entry terminal identifier carried in the entry result. |
| `ExitGate` | Validated positive exit terminal identifier carried in the exit result. |

## `service`

| Type | Responsibility and connections |
|---|---|
| `EntryParkingService` | Admission use case: reserves vehicle identity, selects candidate, claims spot, creates ticket, and registers session. |
| `ExitParkingService` | Exit use case: generates/reuses bill, claims payment, records outcome, claims exit, releases expected vehicle, closes ticket, and removes session. |
| `ParkingSessionStore` | In-memory active-session store with ticket and normalized vehicle indexes plus admission reservations. |
| `EntryParkingResult` | Immutable entry result containing gate, allocation, and ticket. |
| `ExitParkingResult` | Immutable exit result containing gate, ticket, bill, payment outcome, and completion flag. |

## `strategy.parking`

| Type | Responsibility and connections |
|---|---|
| `ParkingStrategy` | Contract for selecting a candidate allocation. Selection must not occupy the spot. |
| `FirstAvailableParkingStrategy` | Searches floors in order and returns the first compatible available spot. |

## `strategy.pricing`

| Type | Responsibility and connections |
|---|---|
| `NormalPricingStrategy` | Normal-day hourly rates using `BigDecimal`; implements model-owned `PricingStrategy`. |
| `WeekendPricingStrategy` | Weekend hourly rates using `BigDecimal`; implements model-owned `PricingStrategy`. |

## `strategy.payment`

| Type | Responsibility and connections |
|---|---|
| `PaymentStrategy` | Contract for a payment attempt that returns `PaymentResult`. |
| `CardPaymentStrategy` | Simulated card payment; does not contact a processor. |
| `CashPaymentStrategy` | Simulated cash collection; assumes an attendant has collected cash. |
| `UPIPaymentStrategy` | Simulated UPI payment; does not contact a provider. |

## `observer`

| Type | Responsibility and connections |
|---|---|
| `ParkingDisplayBoard` | Implements `ParkingObserver` and prints the availability counts for its floor. |

## `exception`

| Type | Responsibility and connections |
|---|---|
| `ParkingFailure` | Marker contract exposing a stable `ParkingErrorCode`. |
| `ParkingErrorCode` | Stable expected-failure categories, including internal fallback. |
| `ParkingError` | Safe, transport-independent error code/message mapping from a throwable. |
| `InvalidParkingInputException` | Invalid or blank domain input. |
| `VehicleAlreadyParkedException` | Duplicate active vehicle admission. |
| `NoAvailableParkingSpotException` | No compatible spot can be allocated. |
| `ParkingSpotUnavailableException` | Requested spot cannot be occupied. |
| `VehicleNotCompatibleWithSpotException` | Vehicle does not match the spot compatibility rule. |
| `VehicleNotOccupyingSpotException` | Expected vehicle does not occupy the spot during a release. |
| `ParkingResourceOwnershipException` | Resource is used outside its owning floor/lot. |
| `ParkingTicketNotFoundException` | Requested active ticket is missing. |
| `InvalidTicketStateException` | Operation is not valid for current ticket state. |
| `PaymentOutcomePendingException` | Payment outcome is uncertain or another attempt is in progress. |
| `ParkingSessionIntegrityException` | Active session indexes or identities are inconsistent. |
| `PricingConfigurationException` | Pricing configuration is missing for a supported domain value. |

## `validation`

| Type | Responsibility and connections |
|---|---|
| `ParkingValidation` | Shared positive-number and nonblank-input checks used at public domain boundaries. |

## Application flow in one sentence

`MallParkEngineDemo` constructs the graph → `EntryParkingService` uses `ParkingStrategy`, `ParkingFloor`, `ParkingSpot`, `ParkingTicket`, and `ParkingSessionStore` → `ExitParkingService` uses `PricingStrategy`, `PaymentStrategy`, `ParkingTicket`, `ParkingFloor`, and `ParkingSessionStore` → `ParkingFloor` notifies `ParkingObserver` implementations.
