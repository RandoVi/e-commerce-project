package kood.eshop.admin.dto;

import java.math.BigDecimal;

/**
 * Top Product DTO
 */
public record TopProductDTO(
        Long productId,
        String productName,
        String imageUrl,
        long quantitySold,
        BigDecimal revenue,
        int currentStock) {
}
