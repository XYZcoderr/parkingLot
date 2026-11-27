# Domain Model

This is the core domain package. It contains the objects that represent the parking business and the contracts owned by the domain.

## Vehicles

- `Vehicle` is the abstract base containing immutable registration and vehicle type.
- `Bike`, `Car`, and `Truck` are concrete vehicle types.

## Parking resources

- `ParkingSpot` owns a spot number, type, optional occupying vehicle, and owning-floor relationship.
- `BikeSpot`, `CarSpot`, and `TruckSpot` define compatibility rules.
- `ParkingFloor` owns registered spots and observer registrations; it coordinates atomic claim/release and availability counts.
- `ParkingAllocation` is the selected floor/spot pair returned by a strategy.

## Visit and value objects

- `ParkingTicket` represents one visit and protects its lifecycle transitions.
- `Money` represents an exact decimal amount and currency.
- `ParkingBill` captures the visit duration, billable hours, and amount.
- `PaymentResult` represents a payment outcome and optional provider/simulation reference.

## Domain-owned contracts

- `PricingStrategy` defines price calculation. Implementations are in `strategy/pricing`.
- `ParkingObserver` defines the availability notification callback. Implementations are in `observer`.

## Important invariants

1. Vehicle identity/type are immutable.
2. A spot can contain at most one vehicle and only a compatible vehicle.
3. A spot is registered to one floor.
4. A ticket can only be created when its vehicle already occupies its spot.
5. Ticket transitions are state-checked and synchronized.
6. A bill is generated once and then reused for payment retries.

Do not move application orchestration into these entities. Keep use-case coordination in `service`. See [architecture](../../../../../../docs/ARCHITECTURE.md), [workflows](../../../../../../docs/WORKFLOWS.md), and [concurrency](../../../../../../docs/CONCURRENCY.md).
