package kood.eshop.messaging.service;

import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;

import kood.eshop.messaging.config.RabbitMQConfig;

/**
 * Exponential Backoff Retry Handler
 * 
 * Manages retry logic with exponential backoff:
 * - Attempt 1: 5 seconds
 * - Attempt 2: 10 seconds
 * - Attempt 3: 20 seconds
 * - After 3 attempts: Dead Letter Queue
 * 
 * Tracks retry count in message headers using x-retry-count
 */
@Service
public class ExponentialBackoffRetryHandler {

    private static final Logger logger = LoggerFactory.getLogger(ExponentialBackoffRetryHandler.class);
    private static final String RETRY_COUNT_HEADER = "x-retry-count";

    @Value("${rabbitmq.exponential-backoff.enabled:true}")
    private boolean exponentialBackoffEnabled;

    @Value("${rabbitmq.max-retry-attempts:3}")
    private int maxRetryAttempts;

    private final RabbitTemplate rabbitTemplate;

    public ExponentialBackoffRetryHandler(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    /**
     * Route message to appropriate retry queue based on retry count
     * 
     * @param message   The message to retry
     * @param exception The exception that caused the failure
     * @return true if message was routed to retry queue, false if it should go to
     *         DLQ
     */
    public boolean handleRetry(Message message, Exception exception) {
        if (!exponentialBackoffEnabled) {
            return handleLegacyRetry(message, exception);
        }

        Integer retryCount = getRetryCount(message);
        retryCount = (retryCount == null) ? 1 : retryCount + 1;

        logger.info("Retry attempt {} for message: {}", retryCount, message.getMessageProperties().getMessageId());

        if (retryCount <= maxRetryAttempts) {
            routeToRetryQueue(message, retryCount);
            return true;
        } else {
            logger.warn("Max retry attempts ({}) exceeded for message: {}. Routing to DLQ.",
                    maxRetryAttempts, message.getMessageProperties().getMessageId());
            return false;
        }
    }

    /**
     * Route message to the appropriate retry queue based on attempt number
     */
    private void routeToRetryQueue(Message message, int retryCount) {
        String routingKey = switch (retryCount) {
            case 1 -> {
                logger.debug("Routing to retry queue 1 (5s delay)");
                yield "retry.1";
            }
            case 2 -> {
                logger.debug("Routing to retry queue 2 (10s delay)");
                yield "retry.2";
            }
            case 3 -> {
                logger.debug("Routing to retry queue 3 (20s delay)");
                yield "retry.3";
            }
            default -> throw new IllegalArgumentException("Invalid retry count: " + retryCount);
        };

        // Update retry count in message headers
        message.getMessageProperties().setHeader(RETRY_COUNT_HEADER, retryCount);

        // Send to retry exchange
        rabbitTemplate.convertAndSend(RabbitMQConfig.RETRY_EXCHANGE, routingKey, message);
        logger.info("Message routed to retry queue {} with routing key: {}", retryCount, routingKey);
    }

    /**
     * Legacy retry handling (fixed delay)
     */
    private boolean handleLegacyRetry(Message message, Exception exception) {
        Integer retryCount = getRetryCount(message);
        retryCount = (retryCount == null) ? 1 : retryCount + 1;

        logger.info("Legacy retry attempt {} for message", retryCount);

        if (retryCount <= maxRetryAttempts) {
            message.getMessageProperties().setHeader(RETRY_COUNT_HEADER, retryCount);
            rabbitTemplate.convertAndSend(RabbitMQConfig.DEAD_LETTER_EXCHANGE, "retry", message);
            return true;
        }
        return false;
    }

    /**
     * Extract retry count from message headers
     */
    private Integer getRetryCount(Message message) {
        Object retryCountObj = message.getMessageProperties().getHeader(RETRY_COUNT_HEADER);
        if (retryCountObj instanceof Integer) {
            return (Integer) retryCountObj;
        } else if (retryCountObj instanceof Long) {
            return ((Long) retryCountObj).intValue();
        }
        return null;
    }

    /**
     * Get the delay in milliseconds for a given retry attempt
     */
    public long getRetryDelayMs(int attemptNumber) {
        return switch (attemptNumber) {
            case 1 -> 5000L; // 5 seconds
            case 2 -> 10000L; // 10 seconds
            case 3 -> 20000L; // 20 seconds
            default -> 0L;
        };
    }

    /**
     * Get total delay for all retries combined
     */
    public long getTotalRetryDelayMs() {
        return 5000L + 10000L + 20000L; // 35 seconds total
    }
}
