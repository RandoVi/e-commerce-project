package kood.eshop.admin.dto;

/**
 * Database Health DTO
 */
public record DatabaseHealthDTO(
        String status,
        long activeConnections,
        long responseTimeMs) {
}
