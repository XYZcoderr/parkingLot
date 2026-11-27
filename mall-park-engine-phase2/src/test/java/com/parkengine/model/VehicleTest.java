package com.parkengine.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class VehicleTest {
    @Test
    void rejectsNullOrBlankRegistrationNumber() {
        assertThrows(IllegalArgumentException.class, () -> new Bike(null));
        assertThrows(IllegalArgumentException.class, () -> new Car("  "));
    }

    @Test
    void trimsAndUppercasesRegistrationNumber() {
        assertEquals("MP04AB1234", new Truck(" mp04ab1234 ").getVehicleNumber());
    }
}
