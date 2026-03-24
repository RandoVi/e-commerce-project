package kood.eshop.admin.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Admin User DTO
 */
public record AdminUserDTO(
        Long id,
        String email,
        String firstName,
        String lastName,
        String phone,
        List<String> roles,
        boolean enabled,
        boolean twoFactorEnabled,
        String twoFactorStatus,
        String adminTier,
        boolean requiresAdminSetup,
        Instant createdAt,
        Instant lastLoginAt,
        long totalOrders,
        BigDecimal totalSpent) {
}
