package kood.eshop.messaging.metrics;

import org.springframework.amqp.core.QueueInformation;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Gauge;

import kood.eshop.messaging.config.RabbitMQConfig;

/**
 * RabbitMQ Queue Metrics and Health Monitoring
 * 
 * Tracks:
 * - Queue depths (number of messages waiting)
 * - Consumer count per queue
 * - Dead letter queue messages
 * - Message processing rates
 * 
 * Exports metrics to Prometheus every 30 seconds
 */
@Service
@EnableScheduling
@ConditionalOnProperty(name = "spring.rabbitmq.enabled", havingValue = "true", matchIfMissing = false)
public class RabbitMQMetricsService {

    private static final Logger logger = LoggerFactory.getLogger(RabbitMQMetricsService.class);

    @Autowired
    private RabbitAdmin rabbitAdmin;

    @Autowired
    private MeterRegistry meterRegistry;

    /**
     * Monitor queue depths every 30 seconds
     * Alerts if DLQ has messages (indicates failures)
     */
    @Scheduled(fixedRate = 30000, initialDelay = 10000)
    public void monitorQueueHealth() {
        try {
            // Monitor primary queues
            monitorQueue(RabbitMQConfig.ORDER_CREATED_QUEUE);
            monitorQueue(RabbitMQConfig.ORDER_PAYMENT_QUEUE);
            monitorQueue(RabbitMQConfig.ORDER_STATUS_QUEUE);
            monitorQueue(RabbitMQConfig.ORDER_NOTIFICATION_QUEUE);

            // Monitor retry queue
            monitorQueue("order.retry.queue");

            // CRITICAL: Monitor Dead Letter Queue
            monitorDeadLetterQueue(RabbitMQConfig.ORDER_DEAD_LETTER_QUEUE);

        } catch (Exception e) {
            logger.error("Error monitoring RabbitMQ queue health", e);
        }
    }

    /**
     * Monitor a specific queue's health
     * Records metrics to Prometheus
     */
    private void monitorQueue(String queueName) {
        try {
            QueueInformation queueInfo = rabbitAdmin.getQueueInfo(queueName);

            int messageCount = queueInfo.getMessageCount();
            int consumerCount = queueInfo.getConsumerCount();

            // Register gauge metrics for Prometheus
            Gauge.builder("rabbitmq.queue.depth", () -> messageCount)
                    .tag("queue", queueName)
                    .description("Number of messages in queue")
                    .register(meterRegistry);

            Gauge.builder("rabbitmq.queue.consumers", () -> consumerCount)
                    .tag("queue", queueName)
                    .description("Number of active consumers")
                    .register(meterRegistry);

            logger.debug("Queue health: {} - Messages: {}, Consumers: {}",
                    queueName, messageCount, consumerCount);

            // Warn if queue is backing up
            if (messageCount > 100) {
                logger.warn("⚠️ Queue backing up: {} has {} messages", queueName, messageCount);
            }

        } catch (Exception e) {
            logger.error("Error monitoring queue: {}", queueName, e);
        }
    }

    /**
     * Monitor Dead Letter Queue with heightened alerting
     * DLQ messages indicate processing failures that need attention
     */
    private void monitorDeadLetterQueue(String dlqName) {
        try {
            QueueInformation dlqInfo = rabbitAdmin.getQueueInfo(dlqName);

            int dlqMessageCount = dlqInfo.getMessageCount();

            // Register DLQ metric
            Gauge.builder("rabbitmq.dlq.depth", () -> dlqMessageCount)
                    .tag("queue", dlqName)
                    .description("Number of messages in Dead Letter Queue (CRITICAL)")
                    .register(meterRegistry);

            if (dlqMessageCount > 0) {
                logger.error("❌ ALERT: Dead Letter Queue has {} message(s) requiring manual intervention!",
                        dlqMessageCount);
                incrementDLQFailureCounter(dlqMessageCount);
            } else {
                logger.debug("✅ Dead Letter Queue is clean");
            }

        } catch (Exception e) {
            logger.error("Error monitoring Dead Letter Queue", e);
        }
    }

    /**
     * Track DLQ failures for alerting
     */
    private void incrementDLQFailureCounter(int count) {
        meterRegistry.counter("rabbitmq.dlq.failures", "severity", "critical").increment(count);

        // In production, this should trigger:
        // - PagerDuty/Slack alert
        // - Dashboard notification
        // - Database audit log entry
    }

    /**
     * Get current queue statistics for API endpoint
     */
    public QueueStats getQueueStats(String queueName) {
        try {
            QueueInformation queueInfo = rabbitAdmin.getQueueInfo(queueName);

            {
                return new QueueStats(
                        queueName,
                        queueInfo.getMessageCount(),
                        queueInfo.getConsumerCount(),
                        System.currentTimeMillis());
            }

        } catch (Exception e) {
            logger.error("Error getting queue stats for: {}", queueName, e);
            return new QueueStats(queueName, -1, -1, System.currentTimeMillis());
        }
    }

    /**
     * Data class for queue statistics
     */
    public static class QueueStats {
        public final String queueName;
        public final int messageCount;
        public final int consumerCount;
        public final long timestamp;

        public QueueStats(String queueName, int messageCount, int consumerCount, long timestamp) {
            this.queueName = queueName;
            this.messageCount = messageCount;
            this.consumerCount = consumerCount;
            this.timestamp = timestamp;
        }

        @Override
        public String toString() {
            return "QueueStats{" +
                    "queue='" + queueName + '\'' +
                    ", messages=" + messageCount +
                    ", consumers=" + consumerCount +
                    ", timestamp=" + timestamp +
                    '}';
        }
    }
}
