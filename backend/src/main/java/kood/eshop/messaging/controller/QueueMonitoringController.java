package kood.eshop.messaging.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import kood.eshop.messaging.metrics.RabbitMQMetricsService;
import kood.eshop.messaging.config.RabbitMQConfig;
import kood.eshop.messaging.service.ExponentialBackoffRetryHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import java.util.*;

/**
 * Enhanced REST API for monitoring RabbitMQ queue health
 * 
 * Features:
 * - Real-time queue statistics
 * - Dead Letter Queue monitoring
 * - System health checks
 * - Exponential backoff retry insights
 * - Message processing metrics
 * 
 * Endpoints:
 * - GET /api/admin/monitoring/queues - All queue stats
 * - GET /api/admin/monitoring/dlq - Dead Letter Queue status
 * - GET /api/admin/monitoring/health - Overall system health
 * - GET /api/admin/monitoring/retry-insights - Retry statistics
 * - GET /api/admin/monitoring/performance - Performance metrics
 * - GET /api/admin/monitoring/alerts - Active alerts
 */
@RestController
@ConditionalOnProperty(name = "spring.rabbitmq.enabled", havingValue = "true", matchIfMissing = false)
@RequestMapping("/api/admin/monitoring")
public class QueueMonitoringController {

    private static final Logger logger = LoggerFactory.getLogger(QueueMonitoringController.class);

    @Autowired
    private RabbitMQMetricsService metricsService;

    @Autowired
    private ExponentialBackoffRetryHandler exponentialBackoffRetryHandler;

    /**
     * Get health status of all order processing queues
     */
    @GetMapping("/queues")
    public ResponseEntity<Map<String, Object>> getAllQueueStats() {
        try {
            Map<String, Object> stats = new HashMap<>();

            // Primary queues
            stats.put("order_created", metricsService.getQueueStats(RabbitMQConfig.ORDER_CREATED_QUEUE));
            stats.put("order_payment", metricsService.getQueueStats(RabbitMQConfig.ORDER_PAYMENT_QUEUE));
            stats.put("order_status", metricsService.getQueueStats(RabbitMQConfig.ORDER_STATUS_QUEUE));
            stats.put("order_notification", metricsService.getQueueStats(RabbitMQConfig.ORDER_NOTIFICATION_QUEUE));

            // Retry queues (exponential backoff)
            stats.put("retry_queue_1", metricsService.getQueueStats(RabbitMQConfig.ORDER_RETRY_1_QUEUE));
            stats.put("retry_queue_2", metricsService.getQueueStats(RabbitMQConfig.ORDER_RETRY_2_QUEUE));
            stats.put("retry_queue_3", metricsService.getQueueStats(RabbitMQConfig.ORDER_RETRY_3_QUEUE));

            // Dead letter queue
            stats.put("dlq", metricsService.getQueueStats(RabbitMQConfig.ORDER_DEAD_LETTER_QUEUE));

            stats.put("timestamp", System.currentTimeMillis());
            stats.put("status", "healthy");

            return ResponseEntity.ok(stats);

        } catch (Exception e) {
            logger.error("Error retrieving queue statistics", e);
            return ResponseEntity.internalServerError().body(
                    Map.of("status", "error", "message", "Failed to retrieve queue statistics"));
        }
    }

    /**
     * Get Dead Letter Queue status (CRITICAL for operations)
     */
    @GetMapping("/dlq")
    public ResponseEntity<Map<String, Object>> getDLQStatus() {
        try {
            var dlqStats = metricsService.getQueueStats(RabbitMQConfig.ORDER_DEAD_LETTER_QUEUE);

            Map<String, Object> response = new HashMap<>();
            response.put("queue_name", dlqStats.queueName);
            response.put("message_count", dlqStats.messageCount);
            response.put("consumer_count", dlqStats.consumerCount);
            response.put("timestamp", dlqStats.timestamp);

            if (dlqStats.messageCount > 0) {
                response.put("status", "ALERT");
                response.put("severity", dlqStats.messageCount > 10 ? "CRITICAL" : "WARNING");
                response.put("alert_message",
                        dlqStats.messageCount + " messages in Dead Letter Queue - failures detected");
                response.put("action_required", true);
                logger.error("❌ DLQ ALERT: {} messages in Dead Letter Queue", dlqStats.messageCount);
            } else {
                response.put("status", "healthy");
                response.put("severity", "OK");
                response.put("alert_message", null);
                response.put("action_required", false);
            }

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error retrieving DLQ status", e);
            return ResponseEntity.internalServerError().body(
                    Map.of("status", "error", "message", "Failed to retrieve DLQ status"));
        }
    }

    /**
     * Overall system health for monitoring dashboards
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> getSystemHealth() {
        try {
            var createdQueueStats = metricsService.getQueueStats(RabbitMQConfig.ORDER_CREATED_QUEUE);
            var dlqStats = metricsService.getQueueStats(RabbitMQConfig.ORDER_DEAD_LETTER_QUEUE);

            boolean isHealthy = dlqStats.messageCount == 0 && createdQueueStats.messageCount < 100;

            Map<String, Object> health = new HashMap<>();
            health.put("service", "RabbitMQ Message Processing");
            health.put("status", isHealthy ? "UP" : "DEGRADED");
            health.put("dlq_empty", dlqStats.messageCount == 0);
            health.put("dlq_message_count", dlqStats.messageCount);
            health.put("primary_queue_depth", createdQueueStats.messageCount);
            health.put("timestamp", System.currentTimeMillis());
            health.put("checks", Map.of(
                    "dlq_check", dlqStats.messageCount == 0 ? "PASS" : "FAIL",
                    "queue_depth_check", createdQueueStats.messageCount < 100 ? "PASS" : "WARN"));

            return ResponseEntity.ok(health);

        } catch (Exception e) {
            logger.error("Error checking system health", e);
            return ResponseEntity.internalServerError().body(
                    Map.of("status", "DOWN", "message", "Failed to check system health"));
        }
    }

    /**
     * Get insights into exponential backoff retry queues
     */
    @GetMapping("/retry-insights")
    public ResponseEntity<Map<String, Object>> getRetryInsights() {
        try {
            var retry1Stats = metricsService.getQueueStats(RabbitMQConfig.ORDER_RETRY_1_QUEUE);
            var retry2Stats = metricsService.getQueueStats(RabbitMQConfig.ORDER_RETRY_2_QUEUE);
            var retry3Stats = metricsService.getQueueStats(RabbitMQConfig.ORDER_RETRY_3_QUEUE);
            var dlqStats = metricsService.getQueueStats(RabbitMQConfig.ORDER_DEAD_LETTER_QUEUE);

            long totalRetryMessages = retry1Stats.messageCount + retry2Stats.messageCount + retry3Stats.messageCount;
            long totalMessagesInFlight = totalRetryMessages + dlqStats.messageCount;

            Map<String, Object> insights = new HashMap<>();
            insights.put("exponential_backoff_enabled", true);
            insights.put("retry_queues", Map.of(
                    "attempt_1_5s", Map.of(
                            "queue", RabbitMQConfig.ORDER_RETRY_1_QUEUE,
                            "message_count", retry1Stats.messageCount,
                            "delay_ms", 5000),
                    "attempt_2_10s", Map.of(
                            "queue", RabbitMQConfig.ORDER_RETRY_2_QUEUE,
                            "message_count", retry2Stats.messageCount,
                            "delay_ms", 10000),
                    "attempt_3_20s", Map.of(
                            "queue", RabbitMQConfig.ORDER_RETRY_3_QUEUE,
                            "message_count", retry3Stats.messageCount,
                            "delay_ms", 20000)));
            insights.put("total_retry_messages", totalRetryMessages);
            insights.put("dlq_messages_permanent", dlqStats.messageCount);
            insights.put("total_messages_in_flight", totalMessagesInFlight);
            insights.put("total_retry_time_ms", exponentialBackoffRetryHandler.getTotalRetryDelayMs());
            insights.put("max_retry_attempts", 3);
            insights.put("timestamp", System.currentTimeMillis());

            return ResponseEntity.ok(insights);

        } catch (Exception e) {
            logger.error("Error retrieving retry insights", e);
            return ResponseEntity.internalServerError().body(
                    Map.of("status", "error", "message", "Failed to retrieve retry insights"));
        }
    }

    /**
     * Get performance metrics across all queues
     */
    @GetMapping("/performance")
    public ResponseEntity<Map<String, Object>> getPerformanceMetrics() {
        try {
            var createdStats = metricsService.getQueueStats(RabbitMQConfig.ORDER_CREATED_QUEUE);
            var paymentStats = metricsService.getQueueStats(RabbitMQConfig.ORDER_PAYMENT_QUEUE);
            var statusStats = metricsService.getQueueStats(RabbitMQConfig.ORDER_STATUS_QUEUE);
            var notifStats = metricsService.getQueueStats(RabbitMQConfig.ORDER_NOTIFICATION_QUEUE);

            long totalPrimaryQueueSize = createdStats.messageCount + paymentStats.messageCount +
                    statusStats.messageCount + notifStats.messageCount;

            Map<String, Object> performance = new HashMap<>();
            performance.put("total_queue_depth", totalPrimaryQueueSize);
            performance.put("queue_load",
                    totalPrimaryQueueSize < 50 ? "LOW" : totalPrimaryQueueSize < 200 ? "MEDIUM" : "HIGH");
            performance.put("active_consumers", Math.max(
                    createdStats.consumerCount + paymentStats.consumerCount +
                            statusStats.consumerCount + notifStats.consumerCount,
                    1));
            performance.put("throughput_estimate", calculateThroughput(totalPrimaryQueueSize));
            performance.put("recommendation", generatePerformanceRecommendation(totalPrimaryQueueSize));
            performance.put("timestamp", System.currentTimeMillis());

            return ResponseEntity.ok(performance);

        } catch (Exception e) {
            logger.error("Error retrieving performance metrics", e);
            return ResponseEntity.internalServerError().body(
                    Map.of("status", "error", "message", "Failed to retrieve performance metrics"));
        }
    }

    /**
     * Get all active alerts
     */
    @GetMapping("/alerts")
    public ResponseEntity<Map<String, Object>> getAlerts() {
        try {
            var dlqStats = metricsService.getQueueStats(RabbitMQConfig.ORDER_DEAD_LETTER_QUEUE);
            var createdStats = metricsService.getQueueStats(RabbitMQConfig.ORDER_CREATED_QUEUE);

            List<Map<String, Object>> alerts = new ArrayList<>();

            // DLQ Alert
            if (dlqStats.messageCount > 0) {
                alerts.add(Map.of(
                        "alert_id", "DLQ_001",
                        "severity", dlqStats.messageCount > 10 ? "CRITICAL" : "WARNING",
                        "message", dlqStats.messageCount + " messages in Dead Letter Queue",
                        "timestamp", System.currentTimeMillis(),
                        "action", "Review dead letter queue messages and check error logs"));
            }

            // Queue Depth Alert
            if (createdStats.messageCount > 200) {
                alerts.add(Map.of(
                        "alert_id", "QD_001",
                        "severity", "WARNING",
                        "message",
                        "Order.created queue depth exceeds optimal level (" + createdStats.messageCount + ")",
                        "timestamp", System.currentTimeMillis(),
                        "action", "Consider adding more consumers or scaling horizontally"));
            }

            Map<String, Object> response = new HashMap<>();
            response.put("alert_count", alerts.size());
            response.put("alerts", alerts);
            response.put("timestamp", System.currentTimeMillis());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error retrieving alerts", e);
            return ResponseEntity.internalServerError().body(
                    Map.of("status", "error", "message", "Failed to retrieve alerts"));
        }
    }

    /**
     * Calculate estimated throughput based on queue depth
     */
    private String calculateThroughput(long queueDepth) {
        if (queueDepth < 50)
            return "> 10 msg/sec";
        if (queueDepth < 200)
            return "5-10 msg/sec";
        if (queueDepth < 500)
            return "2-5 msg/sec";
        return "< 2 msg/sec";
    }

    /**
     * Generate performance recommendation based on queue stats
     */
    private String generatePerformanceRecommendation(long totalDepth) {
        if (totalDepth < 50)
            return "System operating optimally";
        if (totalDepth < 200)
            return "Monitor queue growth trend";
        if (totalDepth < 500)
            return "Consider horizontal scaling";
        return "IMMEDIATE ACTION REQUIRED: Implement load balancing or scale consumers";
    }
}
