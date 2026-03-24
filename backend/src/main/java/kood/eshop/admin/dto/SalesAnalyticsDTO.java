package kood.eshop.admin.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Sales Analytics DTO
 */
public record SalesAnalyticsDTO(
        BigDecimal totalSales,
        long totalOrders,
        BigDecimal averageOrderValue,
        List<DailySalesDTO> dailySales,
        Map<String, BigDecimal> salesByCategory,
        Map<String, Long> ordersByStatus) {
}
