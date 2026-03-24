package kood.eshop.admin.dto;

import java.util.Map;

/**
 * System Health DTO
 */
public record SystemHealthDTO(
        String status,
        DatabaseHealthDTO database,
        RabbitMQHealthDTO messageQueue,
        long uptime,
        double memoryUsagePercent,
        double cpuUsagePercent,
        Map<String, String> componentStatus) {
}
