package kood.eshop.payment.service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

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
public class StripePaymentService {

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
            System.out.println("Payment succeeded for PaymentIntent: " + paymentIntent.getId());
            orderService.handlePaymentWebhook(paymentIntent.getId(), "succeeded");
        }
    }

    public void handlePaymentIntentFailed(com.stripe.model.Event event) {
        PaymentIntent paymentIntent = (PaymentIntent) event.getDataObjectDeserializer()
                .getObject()
                .orElse(null);
        if (paymentIntent != null) {
            System.out.println("Payment failed for PaymentIntent: " + paymentIntent.getId());
            orderService.handlePaymentWebhook(paymentIntent.getId(), "payment_failed");
        }
    }

    public void handlePaymentIntentCanceled(com.stripe.model.Event event) {
        PaymentIntent paymentIntent = (PaymentIntent) event.getDataObjectDeserializer()
                .getObject()
                .orElse(null);
        if (paymentIntent != null) {
            System.out.println("Payment canceled for PaymentIntent: " + paymentIntent.getId());
            orderService.handlePaymentWebhook(paymentIntent.getId(), "canceled");
        }
    }

    public void handleChargeRefunded(com.stripe.model.Event event) {
        System.out.println("Charge refunded event received");
        // Additional refund handling can be added here
    }
}
