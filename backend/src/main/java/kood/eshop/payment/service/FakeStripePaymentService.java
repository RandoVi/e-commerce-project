package kood.eshop.payment.service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;

import com.stripe.model.PaymentIntent;
import com.stripe.model.Refund;

import jakarta.annotation.PostConstruct;
import kood.eshop.orders.entity.Order;
import kood.eshop.orders.service.OrderService;

/**
 * Fake Stripe service used for local/dev profile only. Returns synthetic
 * PaymentIntent objects so the rest of the app can operate without real
 * Stripe API keys.
 */
@Service
@Profile({ "test" })
public class FakeStripePaymentService extends StripePaymentService {

    private static final Logger logger = LoggerFactory.getLogger(FakeStripePaymentService.class);

    public FakeStripePaymentService(@Lazy OrderService orderService) {
        super(orderService);
    }

    @PostConstruct
    public void init() {
        // Do not initialize real Stripe SDK in local fake
    }

    @Override
    public PaymentIntent createPaymentIntent(Order order) {
        String id = "pi_fake_" + UUID.randomUUID().toString();
        String secret = UUID.randomUUID().toString().replace("-", "");
        String clientSecret = id + "_secret_" + secret;

        PaymentIntent pi = new PaymentIntent();
        pi.setId(id);
        // setClientSecret exists on the Stripe model classes
        pi.setClientSecret(clientSecret);
        // default to requires_payment_method so frontend can simulate confirmation,
        // but retrieving the PI in confirm-payment will return 'succeeded' by default
        pi.setStatus("requires_payment_method");
        // populate minimal metadata used elsewhere
        return pi;
    }

    public PaymentIntent retrievePaymentIntent(String paymentIntentId) {
        PaymentIntent pi = new PaymentIntent();
        pi.setId(paymentIntentId);
        // For local/dev flow, simulate a successful intent so confirm-payment moves
        // order
        pi.setStatus("succeeded");
        return pi;
    }

    public PaymentIntent cancelPaymentIntent(String paymentIntentId) {
        PaymentIntent pi = new PaymentIntent();
        pi.setId(paymentIntentId);
        pi.setStatus("canceled");
        return pi;
    }

    public Refund createRefund(String paymentIntentId, BigDecimal amount) {
        logger.info("Fake refund created for {} amount={}", paymentIntentId, amount);
        return null;
    }

    public Refund createFullRefund(String paymentIntentId) {
        logger.info("Fake full refund for {}", paymentIntentId);
        return null;
    }

    public String getWebhookSecret() {
        return "whsec_test_placeholder";
    }

    public boolean isPaymentSuccessful(PaymentIntent paymentIntent) {
        return paymentIntent != null && "succeeded".equals(paymentIntent.getStatus());
    }

    public Map<String, String> getPaymentMethodDetails(PaymentIntent paymentIntent) {
        Map<String, String> details = new HashMap<>();
        if (paymentIntent != null && paymentIntent.getPaymentMethod() != null) {
            details.put("payment_method_id", paymentIntent.getPaymentMethod());
        }
        details.put("status", paymentIntent != null ? paymentIntent.getStatus() : "unknown");
        return details;
    }

    public void handlePaymentIntentSucceeded(com.stripe.model.Event event) {
        PaymentIntent paymentIntent = (PaymentIntent) event.getDataObjectDeserializer().getObject().orElse(null);
        if (paymentIntent != null) {
            logger.info("Fake: payment succeeded for {}", paymentIntent.getId());
        }
    }

    public void handlePaymentIntentFailed(com.stripe.model.Event event) {
        PaymentIntent paymentIntent = (PaymentIntent) event.getDataObjectDeserializer().getObject().orElse(null);
        if (paymentIntent != null) {
            logger.info("Fake: payment failed for {}", paymentIntent.getId());
        }
    }

    public void handlePaymentIntentCanceled(com.stripe.model.Event event) {
        PaymentIntent paymentIntent = (PaymentIntent) event.getDataObjectDeserializer().getObject().orElse(null);
        if (paymentIntent != null) {
            logger.info("Fake: payment canceled for {}", paymentIntent.getId());
        }
    }

    public void handleChargeRefunded(com.stripe.model.Event event) {
        logger.info("Fake: charge refunded event received");
    }

    public String getFriendlyMessageForLastError(Object lastErrorObj) {
        return "Payment failed. Please try another payment method.";
    }
}
