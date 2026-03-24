package kood.eshop.admin.controller;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import kood.eshop.admin.dto.*;
import kood.eshop.admin.service.AdminDashboardService;

/**
 * Admin Dashboard Controller
 * 
 * Provides endpoints for:
 * - Dashboard statistics and analytics
 * - Order management
 * - Product management
 * - User management
 * - System health monitoring
 */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminDashboardController {

    private final AdminDashboardService adminService;

    public AdminDashboardController(AdminDashboardService adminService) {
        this.adminService = adminService;
    }

    // ============ DASHBOARD STATISTICS ============

    /**
     * Get dashboard overview statistics
     */
    @GetMapping("/dashboard")
    public ResponseEntity<DashboardStatsDTO> getDashboardStats() {
        return ResponseEntity.ok(adminService.getDashboardStats());
    }

    /**
     * Get sales analytics for a date range
     */
    @GetMapping("/analytics/sales")
    public ResponseEntity<SalesAnalyticsDTO> getSalesAnalytics(
            @RequestParam(defaultValue = "30") int days) {
        Instant startDate = Instant.now().minus(days, ChronoUnit.DAYS);
        return ResponseEntity.ok(adminService.getSalesAnalytics(startDate, Instant.now()));
    }

    /**
     * Get top selling products
     */
    @GetMapping("/analytics/top-products")
    public ResponseEntity<List<TopProductDTO>> getTopProducts(
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(adminService.getTopSellingProducts(limit));
    }

    // ============ SYSTEM HEALTH ============

    /**
     * Get system health status
     */
    @GetMapping("/health")
    public ResponseEntity<SystemHealthDTO> getSystemHealth() {
        return ResponseEntity.ok(adminService.getSystemHealth());
    }
}
