# Vehicle Factory

## `VehicleFactory`

`VehicleFactory.createVehicle(VehicleType, String)` centralizes the mapping from the supported vehicle type to `Bike`, `Car`, or `Truck`. The constructor is private because the factory exposes a static creation operation and has no per-instance state.

This is a Simple Factory. It keeps object selection out of callers, but the supported vehicle set is intentionally closed: adding a vehicle type currently requires updating the enum, factory, vehicle/spot model, and pricing configuration.
