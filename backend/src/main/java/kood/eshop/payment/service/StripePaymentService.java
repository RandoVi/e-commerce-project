package kood.eshop.payment.service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.context.annotation.Profile;

import com.stripe.Stripe;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.model.Refund;
import com.stripe.param.PaymentIntentCreateParams;
import com.stripe.param.RefundCreateParams;

import jakarta.annotation.PostConstruct;
import kood.eshop.orders.entity.Order;
import kood.eshop.orders.service.OrderService;
import org.springframework.context.annotation.Lazy;

/**
 * Stripe Payment Service - handles payment processing with Stripe
 * 
 * Uses Stripe Payment Intents API for secure card payments
 * Configured for sandbox/test mode by default
 */
@Service
@Profile("!test")
public class StripePaymentService {

    private static final Logger logger = LoggerFactory.getLogger(StripePaymentService.class);

    @Value("${stripe.secret.key}")
    private String stripeSecretKey;

    private final OrderService orderService;

    public StripePaymentService(@Lazy OrderService orderService) {
        this.orderService = orderService;
    }

    @Value("${stripe.webhook.secret}")
    private String webhookSecret;

    @PostConstruct
    public void init() {
        Stripe.apiKey = stripeSecretKey;
    }

    /**
     * Create a Payment Intent for an order
     * 
     * @param order The order to create payment for
     * @return PaymentIntent with client secret for frontend
     */
    public PaymentIntent createPaymentIntent(Order order) throws StripeException {
        // Convert to cents (Stripe uses smallest currency unit)
        long amountInCents = order.getTotalAmount()
                .multiply(BigDecimal.valueOf(100))
                .longValue();

        // Get customer name
        String customerName = null;
        if (order.getUser() != null && order.getUser().getName() != null) {
            customerName = order.getUser().getName();
        } else if (order.getShippingAddress() != null) {
            customerName = order.getShippingAddress().firstName() + " " + order.getShippingAddress().lastName();
        }

        // Get customer email
        String customerEmail = order.getUser() != null && order.getUser().getEmail() != null
                ? order.getUser().getEmail()
                : order.getGuestEmail();

        // Get payment method
        String paymentMethod = order.getPaymentMethod();

        PaymentIntentCreateParams.Builder builder = PaymentIntentCreateParams.builder()
                .setAmount(amountInCents)
                .setCurrency("usd")
                .putMetadata("order_id", order.getId().toString())
                .putMetadata("order_number", order.getOrderNumber())
                .setDescription("Order #" + order.getOrderNumber());

        if (customerName != null) {
            builder.putMetadata("customer_name", customerName);
        }
        if (customerEmail != null) {
            builder.putMetadata("customer_email", customerEmail);
            builder.setReceiptEmail(customerEmail);
        }
        if (paymentMethod != null) {
            builder.putMetadata("payment_method", paymentMethod);
        }

        PaymentIntentCreateParams params = builder.build();
        return PaymentIntent.create(params);
    }

    /**
     * Retrieve a Payment Intent by ID
     */
    public PaymentIntent retrievePaymentIntent(String paymentIntentId) throws StripeException {
        return PaymentIntent.retrieve(paymentIntentId);
    }

    /**
     * Cancel a Payment Intent
     */
    public PaymentIntent cancelPaymentIntent(String paymentIntentId) throws StripeException {
        PaymentIntent paymentIntent = PaymentIntent.retrieve(paymentIntentId);
        return paymentIntent.cancel();
    }

    /**
     * Create a refund for a payment
     */
    public Refund createRefund(String paymentIntentId, BigDecimal amount) throws StripeException {
        long amountInCents = amount.multiply(BigDecimal.valueOf(100)).longValue();

        RefundCreateParams params = RefundCreateParams.builder()
                .setPaymentIntent(paymentIntentId)
                .setAmount(amountInCents)
                .build();

        return Refund.create(params);
    }

    /**
     * Create a full refund for a payment
     */
    public Refund createFullRefund(String paymentIntentId) throws StripeException {
        RefundCreateParams params = RefundCreateParams.builder()
                .setPaymentIntent(paymentIntentId)
                .build();

        return Refund.create(params);
    }

    /**
     * Verify webhook signature
     */
    public String getWebhookSecret() {
        return webhookSecret;
    }

    /**
     * Check if payment was successful
     */
    public boolean isPaymentSuccessful(PaymentIntent paymentIntent) {
        return "succeeded".equals(paymentIntent.getStatus());
    }

    /**
     * Get payment method details from a successful payment
     */
    public Map<String, String> getPaymentMethodDetails(PaymentIntent paymentIntent) {
        Map<String, String> details = new HashMap<>();
        if (paymentIntent.getPaymentMethod() != null) {
            details.put("payment_method_id", paymentIntent.getPaymentMethod());
        }
        details.put("status", paymentIntent.getStatus());
        return details;
    }

    public void handlePaymentIntentSucceeded(com.stripe.model.Event event) {
        PaymentIntent paymentIntent = (PaymentIntent) event.getDataObjectDeserializer()
                .getObject()
                .orElse(null);
        if (paymentIntent != null) {
            logger.info("Payment succeeded for PaymentIntent: {}", paymentIntent.getId());
            orderService.handlePaymentWebhook(paymentIntent.getId(), "succeeded");
        }
    }

    public void handlePaymentIntentFailed(com.stripe.model.Event event) {
        PaymentIntent paymentIntent = (PaymentIntent) event.getDataObjectDeserializer()
                .getObject()
                .orElse(null);
        if (paymentIntent != null) {
            logger.info("Payment failed for PaymentIntent: {}", paymentIntent.getId());
            // Parse Stripe last_payment_error and map known decline codes to user-friendly
            // messages
            Object lastErrorObj = paymentIntent.getLastPaymentError();
            String friendlyMessage = getFriendlyMessageForLastError(lastErrorObj);
            orderService.handlePaymentWebhook(paymentIntent.getId(), "payment_failed", friendlyMessage);
        }
    }

    private String mapDeclineCodeToMessage(String code, String stripeMessage) {
        if (code == null)
            return stripeMessage != null ? stripeMessage : "Payment failed.";
        switch (code) {
            case "insufficient_funds":
                return "Your card has insufficient funds. Please use a different card or payment method.";
            case "card_declined":
                return "Your card was declined. Please check your card details or try another card.";
            case "expired_card":
                return "Your card has expired. Please use a different card.";
            case "processing_error":
                return "There was a processing error with your card. Please try again later.";
            case "incorrect_cvc":
                return "The CVC code is incorrect. Please check and try again.";
            case "incorrect_number":
                return "The card number is incorrect. Please check and try again.";
            case "invalid_expiry_month":
            case "invalid_expiry_year":
                return "The card expiration date is invalid. Please check and try again.";
            case "generic_decline":
                return "Your card was declined. Please try another payment method or contact your bank.";
            case "fraudulent":
                return "This payment was flagged as potentially fraudulent. Please contact support or try another payment method.";
            default:
                return stripeMessage != null ? stripeMessage : "Payment failed. Please try again.";
        }
    }

    private String extractJsonField(String json, String field) {
        if (json == null || field == null)
            return null;
        Pattern p = Pattern.compile("\"" + field + "\"\\s*:\\s*\"([^\"]+)\"");
        Matcher m = p.matcher(json);
        if (m.find())
            return m.group(1);
        return null;
    }

    /**
     * Public helper used by tests to map a Stripe last_payment_error object
     * (or its JSON string) to a user-friendly message.
     */
    public String getFriendlyMessageForLastError(Object lastErrorObj) {
        String defaultMsg = "Payment failed. Please try another payment method.";
        if (lastErrorObj == null)
            return defaultMsg;
        String json = lastErrorObj.toString();
        String declineCode = extractJsonField(json, "decline_code");
        String code = extractJsonField(json, "code");
        String stripeMessage = extractJsonField(json, "message");
        return mapDeclineCodeToMessage(declineCode != null ? declineCode : code, stripeMessage);
    }

    public void handlePaymentIntentCanceled(com.stripe.model.Event event) {
        PaymentIntent paymentIntent = (PaymentIntent) event.getDataObjectDeserializer()
                .getObject()
                .orElse(null);
        if (paymentIntent != null) {
            logger.info("Payment canceled for PaymentIntent: {}", paymentIntent.getId());
            orderService.handlePaymentWebhook(paymentIntent.getId(), "canceled");
        }
    }

    public void handleChargeRefunded(com.stripe.model.Event event) {
        logger.info("Charge refunded event received");
        // Additional refund handling can be added here
    }
}
