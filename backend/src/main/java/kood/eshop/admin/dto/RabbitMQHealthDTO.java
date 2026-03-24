package kood.eshop.admin.dto;

/**
 * RabbitMQ Health DTO
 */
public record RabbitMQHealthDTO(
        String status,
        long queuedMessages,
        long processedToday) {
}
