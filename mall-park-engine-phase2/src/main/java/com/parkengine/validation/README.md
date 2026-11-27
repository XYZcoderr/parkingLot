# Validation Helpers

`ParkingValidation` is a non-instantiable utility containing reusable public-boundary checks:

- `requirePositive(int, fieldName)`
- `requirePositive(long, fieldName)`
- `requireNonBlank(value, fieldName)`

Invalid values produce `InvalidParkingInputException`. The helper intentionally stays small; type-specific and lifecycle-specific invariants belong in the relevant domain class.
