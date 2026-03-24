package kood.eshop.admin.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import kood.eshop.orders.dto.OrderItemDTO;
import kood.eshop.orders.dto.ShippingAddressDTO;
import kood.eshop.orders.entity.OrderStatus;

public record AdminOrderDTO(
        Long id,
        String orderNumber,
        Long userId,
        String customerEmail,
        String customerName,
        OrderStatus status,
        List<OrderItemDTO> items,
        BigDecimal subtotal,
        BigDecimal shippingCost,
        BigDecimal taxAmount,
        BigDecimal totalAmount,
        int totalItems,
        ShippingAddressDTO shippingAddress,
        String trackingNumber,
        String shippingCarrier,
        Instant createdAt,
        Instant paidAt,
        Instant shippedAt,
        Instant deliveredAt,
        String customerNotes,
        String adminNotes) {
}
