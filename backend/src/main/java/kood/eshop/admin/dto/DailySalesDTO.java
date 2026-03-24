package kood.eshop.admin.dto;

import java.math.BigDecimal;

/**
 * Daily Sales DTO
 */
public record DailySalesDTO(
        String date,
        BigDecimal revenue,
        long orders) {
}