package kood.eshop.payment.service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class StripePaymentServiceTest {

    private final StripePaymentService service = new StripePaymentService(null);

    @Test
    void mapsInsufficientFunds() {
        String json = "{\"decline_code\":\"insufficient_funds\",\"message\":\"Not enough funds\"}";
        String msg = service.getFriendlyMessageForLastError(json);
        assertTrue(msg.toLowerCase().contains("insufficient funds"));
    }

    @Test
    void mapsCardDeclined() {
        String json = "{\"decline_code\":\"card_declined\",\"message\":\"Card was declined\"}";
        String msg = service.getFriendlyMessageForLastError(json);
        assertTrue(msg.toLowerCase().contains("declined"));
    }

    @Test
    void mapsExpiredCard() {
        String json = "{\"decline_code\":\"expired_card\",\"message\":\"Card expired\"}";
        String msg = service.getFriendlyMessageForLastError(json);
        assertTrue(msg.toLowerCase().contains("expired"));
    }

    @Test
    void mapsProcessingError() {
        String json = "{\"decline_code\":\"processing_error\",\"message\":\"Processing failure\"}";
        String msg = service.getFriendlyMessageForLastError(json);
        assertTrue(msg.toLowerCase().contains("processing"));
    }

    @Test
    void handlesNullLastError() {
        String msg = service.getFriendlyMessageForLastError(null);
        assertNotNull(msg);
        assertFalse(msg.isEmpty());
    }

    @Test
    void fallsBackToStripeMessageIfUnknownCode() {
        String json = "{\"code\":\"some_unknown_code\",\"message\":\"Stripe says nope\"}";
        String msg = service.getFriendlyMessageForLastError(json);
        assertTrue(msg.contains("Stripe says nope"));
    }
}
