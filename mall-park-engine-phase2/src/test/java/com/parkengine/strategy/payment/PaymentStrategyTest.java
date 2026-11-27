package com.parkengine.strategy.payment;

import com.parkengine.enums.PaymentStatus;
import com.parkengine.model.Money;
import com.parkengine.model.PaymentResult;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PaymentStrategyTest {
    @Test
    void upiPaymentReturnsStructuredSuccess() {
        PaymentResult result = new UPIPaymentStrategy().pay(Money.inr("120.00"));
        assertEquals(PaymentStatus.SUCCESS, result.status());
        assertTrue(result.reference().orElseThrow().startsWith("UPI-SIM-"));
        assertTrue(result.message().contains("INR 120.00"));
    }

    @Test
    void cardPaymentReturnsCardSpecificReferenceAndMessage() {
        PaymentResult result = new CardPaymentStrategy().pay(Money.inr("50.00"));
        assertEquals(PaymentStatus.SUCCESS, result.status());
        assertTrue(result.reference().orElseThrow().startsWith("CARD-SIM-"));
        assertTrue(result.message().toLowerCase().contains("card"));
    }

    @Test
    void cashPaymentReturnsCashSpecificReferenceAndMessage() {
        PaymentResult result = new CashPaymentStrategy().pay(Money.inr("20.00"));
        assertEquals(PaymentStatus.SUCCESS, result.status());
        assertTrue(result.reference().orElseThrow().startsWith("CASH-SIM-"));
        assertTrue(result.message().toLowerCase().contains("cash"));
    }

    @Test
    void paymentStrategiesRejectNullAmount() {
        assertThrows(NullPointerException.class, () -> new UPIPaymentStrategy().pay(null));
        assertThrows(NullPointerException.class, () -> new CardPaymentStrategy().pay(null));
        assertThrows(NullPointerException.class, () -> new CashPaymentStrategy().pay(null));
    }

    @Test
    void resultCanRepresentFailureAndPendingOutcomes() {
        assertEquals(PaymentStatus.FAILED, PaymentResult.failed("Declined").status());
        assertEquals(PaymentStatus.PENDING,
                PaymentResult.pending("TX-1", "Awaiting confirmation").status());
        assertFalse(PaymentResult.failed("Declined").isSuccessful());
    }
}
