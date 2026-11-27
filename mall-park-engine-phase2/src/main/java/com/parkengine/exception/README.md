# Domain and Application Exceptions

This package gives expected failures explicit Java types and stable error codes.

## Core contracts

- `ParkingFailure` exposes `errorCode()` for expected parking failures.
- `ParkingErrorCode` is the stable, transport-independent classification.
- `ParkingError` maps a throwable to a safe code/message pair. It deliberately does not expose arbitrary exception messages.

## Specific exceptions

`InvalidParkingInputException`, `VehicleAlreadyParkedException`, `NoAvailableParkingSpotException`, `ParkingSpotUnavailableException`, `VehicleNotCompatibleWithSpotException`, `VehicleNotOccupyingSpotException`, `ParkingResourceOwnershipException`, `ParkingTicketNotFoundException`, `InvalidTicketStateException`, `PaymentOutcomePendingException`, `ParkingSessionIntegrityException`, and `PricingConfigurationException` represent expected domain/application failures.

When adding a new expected failure, add a stable `ParkingErrorCode`, implement `ParkingFailure`, map a safe message in `ParkingError.from`, and add tests. Unexpected technical failures should remain generic at the external boundary.
