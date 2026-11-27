# Strategy Policies

The strategy packages contain replaceable policy implementations. They are selected and supplied by the composition root/application caller.

- `parking`: chooses a candidate floor and spot; it must not claim the spot.
- `pricing`: calculates the bill amount according to the selected rate policy.
- `payment`: performs the current simulated payment operation and returns a `PaymentResult`.

Read the README in each child package for exact contracts and implementations.
