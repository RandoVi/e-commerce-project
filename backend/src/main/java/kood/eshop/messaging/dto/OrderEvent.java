package kood.eshop.messaging.dto;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Order Event DTO for message queue communication
 */
public record OrderEvent(
        String eventType,
        Long orderId,
        String orderNumber,
        String status,
        String customerEmail,
        String customerName,
        BigDecimal totalAmount,
        String paymentIntentId,
        String trackingNumber,
        String carrier,
        Instant timestamp) implements Serializable {

    public static OrderEvent created(Long orderId, String orderNumber, String customerEmail, String customerName, BigDecimal totalAmount) {
        return new OrderEvent("ORDER_CREATED", orderId, orderNumber, "PENDING",
                customerEmail, customerName, totalAmount, null, null, null, Instant.now());
    }

    public static OrderEvent paymentReceived(Long orderId, String orderNumber, String customerEmail,
            BigDecimal totalAmount, String paymentIntentId) {
        return new OrderEvent("PAYMENT_RECEIVED", orderId, orderNumber, "PAID",
                customerEmail, null, totalAmount, paymentIntentId, null, null, Instant.now());
    }

    public static OrderEvent statusChanged(Long orderId, String orderNumber, String customerEmail, String newStatus) {
        return new OrderEvent("STATUS_CHANGED", orderId, orderNumber, newStatus,
                customerEmail, null, null, null, null, null, Instant.now());
    }

    public static OrderEvent shipped(Long orderId, String orderNumber, String customerEmail,
            String trackingNumber, String carrier) {
        return new OrderEvent("ORDER_SHIPPED", orderId, orderNumber, "SHIPPED",
                customerEmail, null, null, null, trackingNumber, carrier, Instant.now());
    }

    public static OrderEvent delivered(Long orderId, String orderNumber, String customerEmail) {
        return new OrderEvent("ORDER_DELIVERED", orderId, orderNumber, "DELIVERED",
                customerEmail, null, null, null, null, null, Instant.now());
    }

    public static OrderEvent cancelled(Long orderId, String orderNumber, String customerEmail) {
        return new OrderEvent("ORDER_CANCELLED", orderId, orderNumber, "CANCELLED",
                customerEmail, null, null, null, null, null, Instant.now());
    }

    public static OrderEvent failed(Long orderId, String orderNumber, String customerEmail) {
        return new OrderEvent("ORDER_FAILED", orderId, orderNumber, "FAILED",
                customerEmail, null, null, null, null, null, Instant.now());
    }

    public static OrderEvent refunded(Long orderId, String orderNumber, String customerEmail, BigDecimal amount) {
        return new OrderEvent("ORDER_REFUNDED", orderId, orderNumber, "REFUNDED",
                customerEmail, null, amount, null, null, null, Instant.now());
    }
}
