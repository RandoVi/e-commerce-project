package kood.eshop.messaging.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;

import kood.eshop.messaging.config.RabbitMQConfig;
import kood.eshop.messaging.dto.OrderEvent;

/**
 * Dead Letter Queue Handler with Exponential Backoff Support
 * 
 * Processes messages that have failed after all retry attempts.
 * With exponential backoff enabled:
 * - Attempt 1: 5 second delay
 * - Attempt 2: 10 second delay
 * - Attempt 3: 20 second delay
 * - Final: DLQ with admin alert
 * 
 * Actions:
 * - Routes to exponential backoff retry queue if retries remain
 * - Logs failed message for audit trail
 * - Alerts admin of persistent failures
 * - Stores for manual intervention
 * 
 * Only active when spring.rabbitmq.enabled=true
 */
@Service
@ConditionalOnProperty(name = "spring.rabbitmq.enabled", havingValue = "true", matchIfMissing = false)
public class DeadLetterQueueHandler {

    private static final Logger logger = LoggerFactory.getLogger(DeadLetterQueueHandler.class);

    private final NotificationService notificationService;
    private final ExponentialBackoffRetryHandler exponentialBackoffRetryHandler;

    public DeadLetterQueueHandler(NotificationService notificationService,
            ExponentialBackoffRetryHandler exponentialBackoffRetryHandler) {
        this.notificationService = notificationService;
        this.exponentialBackoffRetryHandler = exponentialBackoffRetryHandler;
    }

    /**
     * Handle messages from the Dead Letter Queue
     * 
     * With exponential backoff enabled, attempts to route message to appropriate
     * retry queue before treating as permanent failure.
     * 
     * Called when:
     * - Message processing fails and all retries are exhausted
     * - Message TTL expires in retry queue
     */
    @RabbitListener(queues = RabbitMQConfig.ORDER_DEAD_LETTER_QUEUE)
    public void handleDeadLetterMessage(
            @Payload OrderEvent event,
            Message message,
            @Header(name = "x-death", required = false) String deathInfo) {

        logger.warn("⚠️ Message in Dead Letter Queue - Order: {}",
                event.orderNumber() != null ? event.orderNumber() : "UNKNOWN");
        logger.warn("   Event Type: {}, Death Info: {}", event.eventType(), deathInfo);

        try {
            // Attempt exponential backoff retry if enabled
            if (exponentialBackoffRetryHandler.handleRetry(message, null)) {
                logger.info("✅ Message routed to exponential backoff retry queue - Order: {}",
                        event.orderNumber());
                return; // Message was routed to retry queue, exit handler
            }

            // No more retries - permanent failure
            logger.error("❌ MESSAGE IN DEAD LETTER QUEUE (NO MORE RETRIES) - Order: {}",
                    event.orderNumber() != null ? event.orderNumber() : "UNKNOWN");

            // Log to database/audit trail for investigation
            logFailedMessage(event, deathInfo);

            // Alert admin immediately
            notificationService.alertAdminDLQMessage(event, deathInfo);

            logger.warn("⚠️ Admin notification sent for failed order: {}", event.orderNumber());

        } catch (Exception alertError) {
            logger.error("❌ CRITICAL: Failed to process DLQ message alert", alertError);
            // Don't re-queue - we don't want infinite loops
            throw new AmqpRejectAndDontRequeueException(
                    "Failed to handle DLQ message, manual intervention required", alertError);
        }
    }

    /**
     * Log failed message details for audit and investigation
     */
    private void logFailedMessage(OrderEvent event, String deathInfo) {
        logger.error(
                "📋 FAILED MESSAGE DETAILS:\n" +
                        "   Order Number: {}\n" +
                        "   Order ID: {}\n" +
                        "   Event Type: {}\n" +
                        "   Customer Email: {}\n" +
                        "   Total Amount: {}\n" +
                        "   Payment Intent ID: {}\n" +
                        "   Status: {}\n" +
                        "   Death Info: {}\n" +
                        "   Total Retry Time: {} seconds",
                event.orderNumber(),
                event.orderId(),
                event.eventType(),
                event.customerEmail(),
                event.totalAmount(),
                event.paymentIntentId(),
                event.status(),
                deathInfo,
                exponentialBackoffRetryHandler.getTotalRetryDelayMs() / 1000);
    }
}
