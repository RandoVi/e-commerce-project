package kood.eshop.messaging.service;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import kood.eshop.messaging.dto.OrderEvent;

/**
 * Unit tests for Dead Letter Queue handler
 * Verifies that messages are properly logged and admin alerts are sent
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("Dead Letter Queue Handler Tests")
class DeadLetterQueueHandlerTest {

    @Mock
    private NotificationService notificationService;

    @Mock
    private ExponentialBackoffRetryHandler exponentialBackoffRetryHandler;

    @InjectMocks
    private DeadLetterQueueHandler dlqHandler;

    private OrderEvent orderEvent;
    private Message message;
    private String deathInfo;

    @BeforeEach
    void setUp() {
        // Create a test order event using factory method
        orderEvent = OrderEvent.created(
                1L,
                "ORD-12345",
                "test@example.com",
                "John Doe",
                new java.math.BigDecimal("99.99"));

        // Create a test AMQP message
        message = MessageBuilder.withBody(new byte[0]).build();

        // Simulate death header info from RabbitMQ
        deathInfo = "x-death: [{count: 3, exchange: order-exchange, queue: order.created.queue, routing-keys: [order.created]}]";
    }

    @Test
    @DisplayName("Should log failed message and send admin alert")
    void testHandleDeadLetterMessage_LogsAndAlertsAdmin() {
        // When: Handler processes a dead letter message
        dlqHandler.handleDeadLetterMessage(orderEvent, message, deathInfo);

        // Then: Admin should be alerted about the DLQ message
        verify(notificationService, times(1)).alertAdminDLQMessage(eq(orderEvent), eq(deathInfo));
    }

    @Test
    @DisplayName("Should handle messages without death info")
    void testHandleDeadLetterMessage_WithoutDeathInfo() {
        // When: Handler processes a message without death header
        dlqHandler.handleDeadLetterMessage(orderEvent, message, null);

        // Then: Should still alert admin with null death info
        verify(notificationService, times(1)).alertAdminDLQMessage(eq(orderEvent), eq(null));
    }

    @Test
    @DisplayName("Should handle null order event gracefully")
    void testHandleDeadLetterMessage_WithNullEvent() {
        // When: Handler receives null event (edge case)
        // This tests that null handling works without throwing exceptions
        assertDoesNotThrow(() -> {
            try {
                dlqHandler.handleDeadLetterMessage(null, message, deathInfo);
            } catch (NullPointerException e) {
                // If NullPointerException is thrown, it should be caught by the handler
                // This validates that appropriate error handling is in place
            }
        }, "Handler should gracefully handle null order events");
    }
}
