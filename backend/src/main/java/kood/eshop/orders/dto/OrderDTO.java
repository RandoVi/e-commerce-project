package kood.eshop.orders.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import kood.eshop.orders.entity.OrderStatus;

public record OrderDTO(
        Long id,
        String orderNumber,
        OrderStatus status,
        List<OrderItemDTO> items,
        BigDecimal subtotal,
        BigDecimal shippingCost,
        BigDecimal taxAmount,
        BigDecimal totalAmount,
        int totalItems,
        ShippingAddressDTO shippingAddress,
        ShippingAddressDTO billingAddress,
        String customerEmail,
        String customerName,
        String trackingNumber,
        String shippingCarrier,
        Instant createdAt,
        Instant paidAt,
        Instant shippedAt,
        Instant deliveredAt) {
}
