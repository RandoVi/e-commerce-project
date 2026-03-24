package kood.eshop.admin.dto;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Recent Order DTO (simplified for dashboard)
 */
public record RecentOrderDTO(
        Long orderId,
        String orderNumber,
        String customerName,
        String customerEmail,
        BigDecimal total,
        String status,
        Instant createdAt) {
}
