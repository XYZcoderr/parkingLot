# Phase 2 — Session 09: Domain Exceptions, Validation, and Error Handling

## Scope completed

- Added a transport-independent domain failure contract through `ParkingFailure`.
- Added stable `ParkingErrorCode` values for expected parking-domain failures.
- Added specific exceptions for invalid input, duplicate active vehicles, unavailable allocation, spot occupancy, incompatible vehicle/spot combinations, resource ownership, missing tickets, invalid ticket lifecycle operations, pending payment outcomes, session-index integrity, and pricing configuration.
- Kept exception inheritance compatible with existing Java callers and tests: invalid inputs and ownership/request errors remain `IllegalArgumentException` subclasses; invalid lifecycle and unavailable-state operations remain `IllegalStateException` subclasses.
- Added `ParkingValidation` for reusable positive-number and non-blank validation.
- Replaced generic exceptions in the domain and application-service paths with specific domain exceptions where the failure has a stable business meaning.
- Added `ParkingError`, a transport-independent error descriptor. Expected domain failures retain their stable code and map to safe, stable messages; unexpected exceptions map to `INTERNAL_ERROR` with a generic message rather than exposing internal exception details.
- Improved entry compensation so a compensation failure is attached as a suppressed exception and does not hide the original failure.
- Added tests for error-code mapping, internal-message sanitization, and specific application-service failures.

## Exception taxonomy

| Failure | Exception | Error code |
|---|---|---|
| Invalid numeric or textual input | `InvalidParkingInputException` | `INVALID_INPUT` |
| Vehicle already has an active session | `VehicleAlreadyParkedException` | `VEHICLE_ALREADY_PARKED` |
| No compatible spot available | `NoAvailableParkingSpotException` | `NO_AVAILABLE_SPOT` |
| Spot occupied or empty for requested operation | `ParkingSpotUnavailableException` | `SPOT_UNAVAILABLE` |
| Vehicle does not fit selected spot | `VehicleNotCompatibleWithSpotException` | `VEHICLE_NOT_COMPATIBLE_WITH_SPOT` |
| Ticket vehicle is not occupying supplied spot | `VehicleNotOccupyingSpotException` | `VEHICLE_NOT_OCCUPYING_SPOT` |
| Spot/floor/lot ownership mismatch | `ParkingResourceOwnershipException` | `RESOURCE_OWNERSHIP_VIOLATION` |
| Active ticket cannot be found | `ParkingTicketNotFoundException` | `TICKET_NOT_FOUND` |
| Operation conflicts with ticket lifecycle state | `InvalidTicketStateException` | `INVALID_TICKET_STATE` |
| Payment result is still uncertain | `PaymentOutcomePendingException` | `PAYMENT_OUTCOME_PENDING` |
| Session indexes disagree or duplicate ticket identity | `ParkingSessionIntegrityException` | `SESSION_INTEGRITY_VIOLATION` |
| Required pricing configuration is missing | `PricingConfigurationException` | `PRICING_CONFIGURATION_ERROR` |
| Unexpected technical failure | Mapped by `ParkingError.from` | `INTERNAL_ERROR` |

## Validation policy

- Null object references continue to use `Objects.requireNonNull` where null represents a violated Java method precondition. This preserves the existing null-contract behavior.
- Invalid values such as zero/negative identifiers and blank registration values use `InvalidParkingInputException`.
- Business conflicts use named domain exceptions instead of generic exception messages.
- The application service does not silently swallow failures. Expected domain failures propagate with stable error codes.
- Unexpected exceptions are not exposed to callers through `ParkingError`; the descriptor returns a generic safe message. A real application boundary should log the original exception with correlation context before mapping it.

## Important error-handling behavior

- An uncertain payment outcome leaves the ticket in `PAYMENT_PENDING`; a later exit request raises `PaymentOutcomePendingException` rather than submitting a second charge.
- If entry compensation itself fails, the original entry failure remains the primary exception and the compensation failure is attached using `addSuppressed`.
- `ParkingError` is deliberately transport-independent. A future Spring Boot controller can map `ParkingErrorCode` values to HTTP status codes without putting HTTP concerns into the domain model.

## Deferred

- Centralized HTTP exception mapping and request validation: Phase 3, Spring Boot API layer.
- Structured logging, correlation identifiers, metrics, and tracing: Backend Engineering.
- Database constraints and transactional persistence: Backend Engineering / Session 10 concepts.
- Concurrency-safe session indexes and atomic allocation: Phase 2, Session 10.
- Payment-provider exception normalization, callback authentication, idempotency, and reconciliation: Backend Engineering.

## Verification

- Java 17 production compilation with `-Xlint:all -Werror`: passed.
- Session 09 standalone smoke test: passed.
- All test source files compile against a temporary local JUnit-compatible API stub: passed.
- Test methods executed with a temporary local assertion/annotation harness: record the actual result in the final session report.
- Maven/Surefire is not installed in the environment; the actual Maven/JUnit runtime has not been invoked.
