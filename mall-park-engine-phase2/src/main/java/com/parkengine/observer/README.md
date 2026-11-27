# Observer Implementations

## `ParkingDisplayBoard`

The display board implements the domain-owned `ParkingObserver` contract. It holds a reference to one `ParkingFloor` and prints the available count for each `SpotType` when `update()` is called.

`ParkingFloor` snapshots its observer list while holding its lock, releases the lock, and only then invokes callbacks. Observer exceptions are logged and isolated.

This package contains the display-side implementation; the callback contract lives in `model` so the domain does not depend on the presentation implementation.
