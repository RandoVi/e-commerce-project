package kood.eshop.messaging.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import kood.eshop.messaging.config.RabbitMQConfig;
import kood.eshop.messaging.dto.OrderEvent;

/**
 * Order Event Producer - publishes order events to RabbitMQ
 * Only active when spring.rabbitmq.enabled=true
 * 
 * Features:
 * - Async event publishing after transaction commit
 * - Exception handling with logging
 * - Retry mechanism via RabbitMQ Dead Letter Queue
 */
@Service
@ConditionalOnProperty(name = "spring.rabbitmq.enabled", havingValue = "true", matchIfMissing = false)
public class OrderEventProducer {

    private static final Logger logger = LoggerFactory.getLogger(OrderEventProducer.class);

    private final RabbitTemplate rabbitTemplate;

    public OrderEventProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    /**
     * Publish order created event
     * Handles: ORDER_CREATED event for new orders
     * Triggers: OrderEventConsumer.handleOrderCreated()
     */
    public void publishOrderCreated(OrderEvent event) {
        try {
            logger.info("Publishing ORDER_CREATED event for order: {}", event.orderNumber());
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.ORDER_EXCHANGE,
                    RabbitMQConfig.ORDER_CREATED_KEY,
                    event);
            logger.debug("Successfully published ORDER_CREATED for order: {}", event.orderNumber());
        } catch (Exception e) {
            logger.error("Failed to publish ORDER_CREATED event for order: {}", event.orderNumber(), e);
            throw new RuntimeException("Failed to publish order creation event", e);
        }
    }

    /**
     * Publish payment received event
     * Handles: PAYMENT_RECEIVED event after successful Stripe payment
     * Triggers: OrderEventConsumer.handlePaymentReceived()
     */
    public void publishPaymentReceived(OrderEvent event) {
        try {
            logger.info("Publishing PAYMENT_RECEIVED event for order: {}", event.orderNumber());
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.ORDER_EXCHANGE,
                    RabbitMQConfig.ORDER_PAYMENT_KEY,
                    event);
            logger.debug("Successfully published PAYMENT_RECEIVED for order: {}", event.orderNumber());
        } catch (Exception e) {
            logger.error("Failed to publish PAYMENT_RECEIVED event for order: {}", event.orderNumber(), e);
            throw new RuntimeException("Failed to publish payment received event", e);
        }
    }

    /**
     * Publish order status change event
     * Handles: STATUS_CHANGED event (SHIPPED, DELIVERED, CANCELLED, REFUNDED, etc.)
     * Triggers: OrderEventConsumer.handleStatusChange()
     */
    public void publishStatusChange(OrderEvent event) {
        try {
            logger.info("Publishing STATUS_CHANGED event for order: {} -> {}", event.orderNumber(), event.status());
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.ORDER_EXCHANGE,
                    RabbitMQConfig.ORDER_STATUS_KEY,
                    event);
            logger.debug("Successfully published STATUS_CHANGED for order: {}", event.orderNumber());
        } catch (Exception e) {
            logger.error("Failed to publish STATUS_CHANGED event for order: {}, status: {}",
                    event.orderNumber(), event.status(), e);
            throw new RuntimeException("Failed to publish status change event", e);
        }
    }

    /**
     * Publish notification event (for emails, SMS, etc.)
     * Handles: NOTIFICATION event for generic customer communications
     * Triggers: OrderEventConsumer.handleNotification()
     */
    public void publishNotification(OrderEvent event) {
        try {
            logger.info("Publishing NOTIFICATION event for order: {}", event.orderNumber());
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.ORDER_EXCHANGE,
                    RabbitMQConfig.ORDER_NOTIFICATION_KEY,
                    event);
            logger.debug("Successfully published NOTIFICATION for order: {}", event.orderNumber());
        } catch (Exception e) {
            logger.error("Failed to publish NOTIFICATION event for order: {}", event.orderNumber(), e);
            throw new RuntimeException("Failed to publish notification event", e);
        }
    }
}
