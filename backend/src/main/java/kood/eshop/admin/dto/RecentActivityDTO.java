package kood.eshop.admin.dto;

import java.time.Instant;

/**
 * Recent Activity DTO
 */
public record RecentActivityDTO(
        String type,
        String description,
        Instant timestamp) {
}
