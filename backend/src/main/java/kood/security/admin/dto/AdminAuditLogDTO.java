package kood.security.admin.dto;

import java.time.Instant;

/**
 * DTO for admin audit log responses
 */
public record AdminAuditLogDTO(
        Long id,
        Long performedByUserId,
        String performedByEmail,
        Long targetUserId,
        String targetUserEmail,
        String action,
        String details,
        Instant timestamp,
        String ipAddress) {
}
