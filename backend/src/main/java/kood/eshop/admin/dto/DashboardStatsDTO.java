package kood.eshop.admin.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Dashboard Statistics DTO
 */
public record DashboardStatsDTO(
                // Revenue
                BigDecimal totalRevenue,
                BigDecimal todayRevenue,
                BigDecimal weekRevenue,
                BigDecimal monthRevenue,
                double revenueGrowthPercent,

                // Orders
                long totalOrders,
                long processingOrders,
                long shippedOrders,
                long deliveredOrders,
                long failedOrders,
                long cancelledOrders,
                long refundedOrders,

                // Products
                long totalProducts,
                long lowStockProducts,
                long outOfStockProducts,

                // Users
                long totalUsers,
                long newUsersToday,
                long activeUsersThisWeek,

                // Recent Activity
                List<RecentOrderDTO> recentOrders,
                List<RecentActivityDTO> recentActivity) {
}