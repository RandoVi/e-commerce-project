package kood.eshop.payment.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import kood.eshop.orders.service.OrderService;

import java.util.Map;

/**
 * Local-only test webhook controller to allow e2e tests to trigger order
 * state transitions without relying on Stripe signature verification or the
 * Stripe SDK. Active only when the 'local' profile is enabled.
 */
@RestController
@RequestMapping("/api/test/webhooks")
@Profile({ "test" })
public class TestStripeWebhookController {

    private static final Logger logger = LoggerFactory.getLogger(TestStripeWebhookController.class);

    private final OrderService orderService;

    public TestStripeWebhookController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/stripe")
    public ResponseEntity<String> handleTestWebhook(@RequestBody Map<String, Object> payload) {
        try {
            String type = (String) payload.get("type");
            Map<String, Object> data = (Map<String, Object>) payload.get("data");
            Map<String, Object> obj = data != null ? (Map<String, Object>) data.get("object") : null;
            String id = obj != null ? (String) obj.get("id") : null;
            String status = obj != null ? (String) obj.get("status") : null;
            String failureMessage = null;
            if (obj != null && obj.get("last_payment_error") != null) {
                Map<String, Object> lastError = (Map<String, Object>) obj.get("last_payment_error");
                failureMessage = (String) lastError.get("message");
            }

            logger.info("[TEST WEBHOOK] Received type={} id={} status={}", type, id, status);

            if (type == null || id == null) {
                return ResponseEntity.badRequest().body("Missing type or id");
            }

            switch (type) {
                case "payment_intent.succeeded":
                    orderService.handlePaymentWebhook(id, "succeeded");
                    break;
                case "payment_intent.payment_failed":
                    orderService.handlePaymentWebhook(id, "payment_failed", failureMessage);
                    break;
                case "payment_intent.canceled":
                    orderService.handlePaymentWebhook(id, "canceled");
                    break;
                default:
                    logger.info("[TEST WEBHOOK] Unhandled test event type: {}", type);
            }

            return ResponseEntity.ok("Test webhook processed");
        } catch (Exception e) {
            logger.error("[TEST WEBHOOK] Error processing test webhook", e);
            return ResponseEntity.status(500).body("Error processing test webhook");
        }
    }
}
