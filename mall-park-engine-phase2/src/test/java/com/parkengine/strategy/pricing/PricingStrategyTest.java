package com.parkengine.strategy.pricing;

import com.parkengine.model.Bike;
import com.parkengine.model.Car;
import com.parkengine.model.Money;
import com.parkengine.model.PricingStrategy;
import com.parkengine.model.Truck;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PricingStrategyTest {
    @Test
    void normalPricingPreservesOriginalRates() {
        PricingStrategy strategy = new NormalPricingStrategy();
        assertEquals(new BigDecimal("20.00"), strategy.calculatePrice(new Bike("MP04AB0001"), 1).amount());
        assertEquals(new BigDecimal("100.00"), strategy.calculatePrice(new Car("MP04AB0002"), 2).amount());
        assertEquals(new BigDecimal("300.00"), strategy.calculatePrice(new Truck("MP04AB0003"), 3).amount());
    }

    @Test
    void weekendPricingPreservesOriginalRates() {
        PricingStrategy strategy = new WeekendPricingStrategy();
        assertEquals(new BigDecimal("40.00"), strategy.calculatePrice(new Bike("MP04AB0001"), 1).amount());
        assertEquals(new BigDecimal("200.00"), strategy.calculatePrice(new Car("MP04AB0002"), 2).amount());
        assertEquals(new BigDecimal("600.00"), strategy.calculatePrice(new Truck("MP04AB0003"), 3).amount());
    }

    @Test
    void chargesMinimumOneHourForZeroOrNegativeHoursToPreserveOriginalRule() {
        PricingStrategy strategy = new NormalPricingStrategy();
        assertEquals(Money.inr("50.00"), strategy.calculatePrice(new Car("MP04AB0001"), 0));
        assertEquals(Money.inr("50.00"), strategy.calculatePrice(new Car("MP04AB0001"), -2));
    }

    @Test
    void returnsMoneyInInr() {
        assertEquals(Money.INR,
                new NormalPricingStrategy().calculatePrice(new Car("MP04AB0001"), 1).currency());
    }

    @Test
    void rejectsNullVehicle() {
        assertThrows(NullPointerException.class,
                () -> new NormalPricingStrategy().calculatePrice(null, 1));
    }
}
