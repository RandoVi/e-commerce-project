package kood.eshop.messaging.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import kood.eshop.messaging.config.RabbitMQConfig;
import kood.eshop.messaging.dto.OrderEvent;

/**
 * Order Event Consumer - processes order events from RabbitMQ
 * 
 * Handles:
 * - Order creation processing (inventory reservation, validation)
 * - Payment confirmation processing
 * - Status change notifications
 * - Customer notifications (email/SMS)
 * 
 * Only active when spring.rabbitmq.enabled=true
 */
@Service
@ConditionalOnProperty(name = "spring.rabbitmq.enabled", havingValue = "true", matchIfMissing = false)
public class OrderEventConsumer {

    private static final Logger logger = LoggerFactory.getLogger(OrderEventConsumer.class);

    private final NotificationService notificationService;

    public OrderEventConsumer(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    /**
     * Process new order created events
     * - Validate inventory
     * - Reserve stock
     * - Trigger payment processing
     */
    @RabbitListener(queues = RabbitMQConfig.ORDER_CREATED_QUEUE)
    public void handleOrderCreated(OrderEvent event) {
        logger.info("Processing ORDER_CREATED event for order: {}", event.orderNumber());

        try {
            // Log order creation for audit
            logger.info("Order {} created for customer: {}, amount: {}",
                    event.orderNumber(), event.customerEmail(), event.totalAmount());

            // Send order confirmation notification
            logger.debug("Sending order confirmation for order: {}", event.orderNumber());
            notificationService.sendOrderConfirmation(event);
            logger.info("Order confirmation notification sent for order: {}", event.orderNumber());

        } catch (Exception e) {
            logger.error("Failed to process ORDER_CREATED event for order: {}", event.orderNumber(), e);
            throw e; // Will be sent to dead letter queue after retries
        }
    }

    /**
     * Process payment received events
     * - Confirm stock deduction
     * - Update order status
     * - Trigger fulfillment
     */
    @RabbitListener(queues = RabbitMQConfig.ORDER_PAYMENT_QUEUE)
    public void handlePaymentReceived(OrderEvent event) {
        logger.info("Processing PAYMENT_RECEIVED event for order: {}", event.orderNumber());

        try {
            // Log payment for audit
            logger.info("Payment received for order {}: {} via PaymentIntent {}",
                    event.orderNumber(), event.totalAmount(), event.paymentIntentId());

            // Send payment confirmation notification
            notificationService.sendPaymentConfirmation(event);

        } catch (Exception e) {
            logger.error("Failed to process PAYMENT_RECEIVED event for order: {}", event.orderNumber(), e);
            throw e;
        }
    }

    /**
     * Process order status change events
     * - Log status transitions
     * - Trigger appropriate workflows
     */
    @RabbitListener(queues = RabbitMQConfig.ORDER_STATUS_QUEUE)
    public void handleStatusChange(OrderEvent event) {
        logger.info("Processing STATUS_CHANGED event for order: {} -> {}",
                event.orderNumber(), event.status());

        try {
            switch (event.status()) {
                // Keep status-change notifications for downstream events
                case "SHIPPED" -> notificationService.sendShippingNotification(event);
                case "DELIVERED" -> notificationService.sendDeliveryNotification(event);
                case "CANCELLED" -> notificationService.sendCancellationNotification(event);
                case "FAILED" -> notificationService.sendFailureNotification(event);
                case "REFUNDED" -> notificationService.sendRefundNotification(event);
                default -> logger.info("Status change logged for order {}: {}",
                        event.orderNumber(), event.status());
            }
        } catch (Exception e) {
            logger.error("Failed to process STATUS_CHANGED event for order: {}", event.orderNumber(), e);
            throw e;
        }
    }

    /**
     * Process notification events
     * - Send emails
     * - Send SMS (if configured)
     * - Push notifications
     */
    @RabbitListener(queues = RabbitMQConfig.ORDER_NOTIFICATION_QUEUE)
    public void handleNotification(OrderEvent event) {
        logger.info("Processing NOTIFICATION event for order: {}", event.orderNumber());

        try {
            notificationService.sendGenericNotification(event);
        } catch (Exception e) {
            logger.error("Failed to process NOTIFICATION event for order: {}", event.orderNumber(), e);
            throw e;
        }
    }

}
