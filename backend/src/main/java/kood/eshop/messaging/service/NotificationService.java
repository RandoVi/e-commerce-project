package kood.eshop.messaging.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import kood.eshop.messaging.dto.OrderEvent;
import kood.eshop.orders.entity.Order;
import kood.eshop.orders.entity.OrderStatus;
import kood.eshop.orders.repository.OrderRepository;
import java.util.HashMap;
import java.util.ArrayList;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

@Service
public class NotificationService {
    /**
     * Send email verification
     */
    public void sendEmailVerification(String toEmail, String firstName, String verificationUrl) {
        var variables = new HashMap<String, Object>();
        variables.put("firstName", firstName);
        variables.put("verificationUrl", verificationUrl);
        String body = emailService.renderTemplate("verification-email.html", variables);
        emailService.sendEmail(toEmail, "Verify Your Email Address", body);
        logger.info("Verification email sent to: {}", toEmail);
    }

    /**
     * Send password reset email
     */
    public void sendPasswordReset(String toEmail, String firstName, String resetUrl) {
        var variables = new HashMap<String, Object>();
        variables.put("firstName", firstName);
        variables.put("resetLink", resetUrl);
        String body = emailService.renderTemplate("password-reset-email.html", variables);
        emailService.sendEmail(toEmail, "Reset Your Password", body);
        logger.info("Password reset email sent to: {}", toEmail);
    }

    private static final Logger logger = LoggerFactory.getLogger(NotificationService.class);

    @Autowired
    private EmailService emailService;

    @Value("${app.base.url:}")
    private String appBaseUrl;

    @Autowired
    private OrderRepository orderRepository;

    public void sendOrderConfirmation(OrderEvent event) {
        logger.info("Sending order confirmation email to: {} for order: {}",
                event.customerEmail(), event.orderNumber());
        logger.debug("Preparing order confirmation email for order: {}, email: {}",
                event.orderNumber(), event.customerEmail());

        var orderOpt = orderRepository.findByOrderNumberWithItems(event.orderNumber());
        if (orderOpt.isEmpty()) {
            logger.error("Order not found for order number: {}", event.orderNumber());
            return;
        }
        var order = orderOpt.get();
        logger.debug("Found order for confirmation email: {}", order.getOrderNumber());
        var variables = buildOrderEmailVariables(order, event);

        String body = emailService.renderTemplate("order-confirmation.html", variables);
        logger.debug("Sending order confirmation email to: {}", event.customerEmail());
        emailService.sendEmail(event.customerEmail(), "Order Confirmation - " + event.orderNumber(), body);
        logger.info("Order confirmation sent for order: {}", event.orderNumber());
    }

    public void sendPaymentConfirmation(OrderEvent event) {
        logger.info("Sending payment confirmation email to: {} for order: {}",
                event.customerEmail(), event.orderNumber());
        var orderOpt = orderRepository.findByOrderNumberWithItems(event.orderNumber());
        if (orderOpt.isEmpty()) {
            logger.error("Order not found for order number: {}", event.orderNumber());
            return;
        }
        var order = orderOpt.get();
        var variables = buildOrderEmailVariables(order, event);
        String body = emailService.renderTemplate("payment-confirmation.html", variables);
        emailService.sendEmail(event.customerEmail(), "Payment Received - Order " + event.orderNumber(), body);
        logger.info("Payment confirmation sent for order: {}", event.orderNumber());
    }

    public void sendShippingNotification(OrderEvent event) {
        logger.info("Sending shipping notification email to: {} for order: {}",
                event.customerEmail(), event.orderNumber());
        var orderOpt = orderRepository.findByOrderNumberWithItems(event.orderNumber());
        if (orderOpt.isEmpty()) {
            logger.error("Order not found for order number: {}", event.orderNumber());
            return;
        }
        var order = orderOpt.get();
        var variables = buildOrderEmailVariables(order, event);
        variables.put("trackingNumber", safe(event.trackingNumber()));
        variables.put("carrier", safe(event.carrier()));
        String body = emailService.renderTemplate("shipping-notification.html", variables);
        emailService.sendEmail(event.customerEmail(), "Your Order Has Shipped - " + event.orderNumber(), body);
        logger.info("Shipping notification sent for order: {}", event.orderNumber());
    }

    public void sendDeliveryNotification(OrderEvent event) {
        logger.info("Sending delivery notification email to: {} for order: {}",
                event.customerEmail(), event.orderNumber());
        var orderOpt = orderRepository.findByOrderNumberWithItems(event.orderNumber());
        if (orderOpt.isEmpty()) {
            logger.error("Order not found for order number: {}", event.orderNumber());
            return;
        }
        var order = orderOpt.get();
        var variables = buildOrderEmailVariables(order, event);
        String body = emailService.renderTemplate("delivery-notification.html", variables);
        emailService.sendEmail(event.customerEmail(), "Your Order Has Been Delivered - " + event.orderNumber(), body);
        logger.info("Delivery notification sent for order: {}", event.orderNumber());
    }

    public void sendCancellationNotification(OrderEvent event) {
        logger.info("Sending cancellation notification email to: {} for order: {}",
                event.customerEmail(), event.orderNumber());
        var orderOpt = orderRepository.findByOrderNumberWithItems(event.orderNumber());
        if (orderOpt.isEmpty()) {
            logger.error("Order not found for order number: {}", event.orderNumber());
            return;
        }
        var order = orderOpt.get();
        var variables = buildOrderEmailVariables(order, event);
        String body = emailService.renderTemplate("cancellation-notification.html", variables);
        emailService.sendEmail(event.customerEmail(), "Order Cancelled - " + event.orderNumber(), body);
        logger.info("Cancellation notification sent for order: {}", event.orderNumber());
    }

    public void sendFailureNotification(OrderEvent event) {
        logger.info("Sending failure notification email to: {} for order: {}",
                event.customerEmail(), event.orderNumber());
        var orderOpt = orderRepository.findByOrderNumberWithItems(event.orderNumber());
        if (orderOpt.isEmpty()) {
            logger.error("Order not found for order number: {}", event.orderNumber());
            return;
        }
        var order = orderOpt.get();
        var variables = buildOrderEmailVariables(order, event);
        String body = emailService.renderTemplate("failure-notification.html", variables);
        emailService.sendEmail(event.customerEmail(), "Payment Failed - Order " + event.orderNumber(), body);
        logger.info("Failure notification sent for order: {}", event.orderNumber());
    }

    public void sendRefundNotification(OrderEvent event) {
        logger.info("Sending refund notification email to: {} for order: {}",
                event.customerEmail(), event.orderNumber());
        var orderOpt = orderRepository.findByOrderNumberWithItems(event.orderNumber());
        if (orderOpt.isEmpty()) {
            logger.error("Order not found for order number: {}", event.orderNumber());
            return;
        }
        var order = orderOpt.get();
        var variables = buildOrderEmailVariables(order, event);
        String body = emailService.renderTemplate("refund-notification.html", variables);
        emailService.sendEmail(event.customerEmail(), "Refund Processed - Order " + event.orderNumber(), body);
        logger.info("Refund notification sent for order: {}", event.orderNumber());
    }

    public void sendGenericNotification(OrderEvent event) {
        logger.info("Sending generic notification for order: {} - Event: {}",
                event.orderNumber(), event.eventType());
    }

    /**
     * Alert admin when a message has failed all retries and landed in Dead Letter
     * Queue
     * This indicates a critical failure that requires manual intervention
     */
    public void alertAdminDLQMessage(OrderEvent event, String deathInfo) {
        try {
            logger.error("ALERT: Message in Dead Letter Queue - Order: {}, Death Info: {}",
                    event.orderNumber(), deathInfo);

            var variables = new HashMap<String, Object>();
            variables.put("orderNumber", safe(event.orderNumber()));
            variables.put("eventType", safe(event.eventType()));
            variables.put("customerEmail", safe(event.customerEmail()));
            variables.put("customerName", safe(event.customerName()));
            variables.put("timestamp", System.currentTimeMillis());
            variables.put("deathInfo", safe(deathInfo));
            variables.put("severity", "CRITICAL");
            variables.put("action", "Requires manual investigation and recovery");

            String body = emailService.renderTemplate("dlq-alert.html", variables);

            // For now, send to a generic admin email - can be configured via properties
            String adminEmail = System.getenv("ADMIN_EMAIL");
            if (adminEmail == null || adminEmail.isEmpty()) {
                adminEmail = "admin@example.com";
                logger.warn("ADMIN_EMAIL environment variable not set, using default: {}", adminEmail);
            }

            emailService.sendEmail(adminEmail,
                    "ALERT: Dead Letter Queue Message - Order " + event.orderNumber(),
                    body);

            logger.info("Admin DLQ alert sent for order: {}", event.orderNumber());
        } catch (Exception e) {
            logger.error("Failed to send admin DLQ alert for order: {}", event.orderNumber(), e);
        }
    }

    /**
     * Helper method to build standardized email variables with order details
     */
    private HashMap<String, Object> buildOrderEmailVariables(Order order, OrderEvent event) {
        var variables = new HashMap<String, Object>();
        String firstName = order.getShippingAddress() != null ? safe(order.getShippingAddress().firstName())
                : safe(event.customerName());
        variables.put("firstName", firstName);
        variables.put("orderNumber", safe(order.getOrderNumber()));
        variables.put("totalAmount", safe(order.getTotalAmount()));
        variables.put("subtotal", safe(order.getSubtotal()));
        variables.put("shippingCost", safe(order.getShippingCost()));
        variables.put("taxAmount", safe(order.getTaxAmount()));
        variables.put("status", safe(order.getStatus()));
        variables.put("createdAt", safe(order.getCreatedAt()));

        // Build items list
        var items = new ArrayList<HashMap<String, Object>>();
        for (var item : order.getItems()) {
            var itemMap = new HashMap<String, Object>();
            itemMap.put("productName", safe(item.getProductName()));
            itemMap.put("quantity", safe(item.getQuantity()));
            itemMap.put("price", safe(item.getUnitPrice()));
            itemMap.put("lineTotal", safe(item.getLineTotal()));
            items.add(itemMap);
        }
        variables.put("items", items);

        // Build shipping address
        var shippingAddress = new HashMap<String, Object>();
        if (order.getShippingAddress() != null) {
            var addr = order.getShippingAddress();
            shippingAddress.put("firstName", safe(addr.firstName()));
            shippingAddress.put("lastName", safe(addr.lastName()));
            shippingAddress.put("addressLine1", safe(addr.addressLine1()));
            shippingAddress.put("addressLine2", safe(addr.addressLine2()));
            shippingAddress.put("city", safe(addr.city()));
            shippingAddress.put("state", safe(addr.state()));
            shippingAddress.put("postalCode", safe(addr.postalCode()));
            shippingAddress.put("country", safe(addr.country()));
            shippingAddress.put("phone", safe(addr.phone()));
        } else {
            shippingAddress.put("firstName", "");
            shippingAddress.put("lastName", safe(event.customerName()));
            shippingAddress.put("addressLine1", "");
            shippingAddress.put("addressLine2", "");
            shippingAddress.put("city", "");
            shippingAddress.put("state", "");
            shippingAddress.put("postalCode", "");
            shippingAddress.put("country", "");
            shippingAddress.put("phone", "");
        }
        variables.put("shippingAddress", shippingAddress);

        // Build billing address
        var billingAddress = new HashMap<String, Object>();
        if (order.getBillingAddress() != null) {
            var addr = order.getBillingAddress();
            billingAddress.put("firstName", safe(addr.firstName()));
            billingAddress.put("lastName", safe(addr.lastName()));
            billingAddress.put("addressLine1", safe(addr.addressLine1()));
            billingAddress.put("addressLine2", safe(addr.addressLine2()));
            billingAddress.put("city", safe(addr.city()));
            billingAddress.put("state", safe(addr.state()));
            billingAddress.put("postalCode", safe(addr.postalCode()));
            billingAddress.put("country", safe(addr.country()));
            billingAddress.put("phone", safe(addr.phone()));
        } else {
            billingAddress.put("firstName", "");
            billingAddress.put("lastName", safe(event.customerName()));
            billingAddress.put("addressLine1", "");
            billingAddress.put("addressLine2", "");
            billingAddress.put("city", "");
            billingAddress.put("state", "");
            billingAddress.put("postalCode", "");
            billingAddress.put("country", "");
            billingAddress.put("phone", "");
        }
        variables.put("billingAddress", billingAddress);
        variables.put("estimatedDelivery", getEstimatedDelivery(order));
        variables.put("customerNotes", safe(order.getCustomerNotes()));

        return variables;
    }

    /**
     * Calculate estimated delivery date based on order status
     * Only returns a value for paid orders
     */
    private String getEstimatedDelivery(Order order) {
        // Only show for paid orders
        if (order.getPaidAt() == null && order.getStatus() != OrderStatus.PAID) {
            return "";
        }

        if (order.getStatus() == OrderStatus.CANCELLED) {
            return "";
        }

        if (order.getStatus() == OrderStatus.DELIVERED && order.getDeliveredAt() != null) {
            return formatDeliveryDate(order.getDeliveredAt(), "Delivered on ");
        }

        if (order.getStatus() == OrderStatus.SHIPPED && order.getShippedAt() != null) {
            Instant estimate = order.getShippedAt().plus(4, ChronoUnit.DAYS);
            return formatDeliveryDate(estimate, "Estimated delivery: ");
        }

        // For paid orders not yet shipped, estimate 7 days from order creation
        if (order.getPaidAt() != null || order.getStatus() == OrderStatus.PAID) {
            Instant estimate = order.getCreatedAt().plus(7, ChronoUnit.DAYS);
            return formatDeliveryDate(estimate, "Estimated delivery: ");
        }

        return "";
    }

    /**
     * Format an Instant to a readable date string
     */
    private String formatDeliveryDate(Instant instant, String prefix) {
        ZonedDateTime zdt = instant.atZone(ZoneId.systemDefault());
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy");
        return prefix + formatter.format(zdt);
    }

    // Helper to avoid nulls
    private static String safe(Object val) {
        return val == null ? "" : val.toString();
    }

}
