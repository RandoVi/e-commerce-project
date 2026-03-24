package kood.eshop.orders.dto;

import java.math.BigDecimal;

/**
 * Order Item DTO for API responses
 */
public record OrderItemDTO(
        Long id,
        Long productId,
        String productName,
        String imageUrl,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal) {
}
