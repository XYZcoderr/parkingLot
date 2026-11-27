# Concurrency Tests

`ConcurrencyConsistencyTest` coordinates competing worker threads and verifies final invariants: unique spot claims, no duplicate active admission for a vehicle, consistent session indexes, single payment claims, and exclusive exit completion.

Tests use bounded synchronization rather than assuming which thread wins. Passing tests cover the exercised interleavings; they are not a formal proof of all possible schedules.
