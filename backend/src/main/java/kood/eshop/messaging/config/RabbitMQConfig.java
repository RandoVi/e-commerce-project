package kood.eshop.messaging.config;

import java.util.Objects;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * RabbitMQ Configuration for Order Processing
 * 
 * Features:
 * - Dead Letter Queue (DLQ) for failed messages
 * - Retry queues with TTL-based delay
 * - Message persistence
 * 
 * Queues:
 * - order.created: New orders for processing
 * - order.payment: Payment confirmation events
 * - order.status: Order status change notifications
 * - order.notification: Email/SMS notifications
 * - order.deadletter: Failed messages (manual inspection)
 * - order.retry: Retry queue with configurable delay
 * 
 * Enable with: spring.rabbitmq.enabled=true
 */
@Configuration
@ConditionalOnProperty(name = "spring.rabbitmq.enabled", havingValue = "true", matchIfMissing = false)
public class RabbitMQConfig {

    private static final Logger logger = LoggerFactory.getLogger(RabbitMQConfig.class);

    @Value("${rabbitmq.retry-delay:5000}")
    private long retryDelay;

    @Value("${rabbitmq.message-ttl:3600000}")
    private long messageTTL;

    @Value("${rabbitmq.exponential-backoff.enabled:true}")
    private boolean exponentialBackoffEnabled;

    // Exchange
    public static final String ORDER_EXCHANGE = "order.exchange";

    // Queues
    public static final String ORDER_CREATED_QUEUE = "order.created.queue";
    public static final String ORDER_PAYMENT_QUEUE = "order.payment.queue";
    public static final String ORDER_STATUS_QUEUE = "order.status.queue";
    public static final String ORDER_NOTIFICATION_QUEUE = "order.notification.queue";
    public static final String ORDER_DEAD_LETTER_QUEUE = "order.deadletter.queue";

    // Exponential Backoff Retry Queues
    public static final String ORDER_RETRY_1_QUEUE = "order.retry.1.queue"; // 5 seconds
    public static final String ORDER_RETRY_2_QUEUE = "order.retry.2.queue"; // 10 seconds
    public static final String ORDER_RETRY_3_QUEUE = "order.retry.3.queue"; // 20 seconds

    // Routing Keys
    public static final String ORDER_CREATED_KEY = "order.created";
    public static final String ORDER_PAYMENT_KEY = "order.payment";
    public static final String ORDER_STATUS_KEY = "order.status";
    public static final String ORDER_NOTIFICATION_KEY = "order.notification";

    // Dead Letter Exchange
    public static final String DEAD_LETTER_EXCHANGE = "order.deadletter.exchange";
    public static final String RETRY_EXCHANGE = "order.retry.exchange";

    @Bean
    public TopicExchange orderExchange() {
        return new TopicExchange(ORDER_EXCHANGE);
    }

    @Bean
    public DirectExchange deadLetterExchange() {
        return new DirectExchange(DEAD_LETTER_EXCHANGE);
    }

    @Bean
    public DirectExchange retryExchange() {
        return new DirectExchange(RETRY_EXCHANGE);
    }

    @Bean
    public Queue orderCreatedQueue() {
        return QueueBuilder.durable(ORDER_CREATED_QUEUE)
                .withArgument("x-dead-letter-exchange", DEAD_LETTER_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", "deadletter")
                .build();
    }

    @Bean
    public Queue orderPaymentQueue() {
        return QueueBuilder.durable(ORDER_PAYMENT_QUEUE)
                .withArgument("x-dead-letter-exchange", DEAD_LETTER_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", "deadletter")
                .build();
    }

    @Bean
    public Queue orderStatusQueue() {
        return QueueBuilder.durable(ORDER_STATUS_QUEUE)
                .withArgument("x-dead-letter-exchange", DEAD_LETTER_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", "deadletter")
                .build();
    }

    @Bean
    public Queue orderNotificationQueue() {
        return QueueBuilder.durable(ORDER_NOTIFICATION_QUEUE)
                .withArgument("x-dead-letter-exchange", DEAD_LETTER_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", "deadletter")
                .build();
    }

    @Bean
    public Queue deadLetterQueue() {
        return QueueBuilder.durable(ORDER_DEAD_LETTER_QUEUE).build();
    }

    /**
     * Exponential Backoff Retry Queues
     * - Attempt 1: 5 seconds
     * - Attempt 2: 10 seconds
     * - Attempt 3: 20 seconds
     */
    @Bean
    public Queue orderRetry1Queue() {
        return QueueBuilder.durable(ORDER_RETRY_1_QUEUE)
                .withArgument("x-dead-letter-exchange", ORDER_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", ORDER_CREATED_KEY)
                .withArgument("x-message-ttl", 5000L) // 5 seconds
                .build();
    }

    @Bean
    public Queue orderRetry2Queue() {
        return QueueBuilder.durable(ORDER_RETRY_2_QUEUE)
                .withArgument("x-dead-letter-exchange", ORDER_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", ORDER_CREATED_KEY)
                .withArgument("x-message-ttl", 10000L) // 10 seconds
                .build();
    }

    @Bean
    public Queue orderRetry3Queue() {
        return QueueBuilder.durable(ORDER_RETRY_3_QUEUE)
                .withArgument("x-dead-letter-exchange", ORDER_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", ORDER_CREATED_KEY)
                .withArgument("x-message-ttl", 20000L) // 20 seconds
                .build();
    }

    @Bean
    public Binding orderCreatedBinding(Queue orderCreatedQueue, TopicExchange orderExchange) {
        return BindingBuilder.bind(orderCreatedQueue).to(orderExchange).with(ORDER_CREATED_KEY);
    }

    @Bean
    public Binding orderPaymentBinding(Queue orderPaymentQueue, TopicExchange orderExchange) {
        return BindingBuilder.bind(orderPaymentQueue).to(orderExchange).with(ORDER_PAYMENT_KEY);
    }

    @Bean
    public Binding orderStatusBinding(Queue orderStatusQueue, TopicExchange orderExchange) {
        return BindingBuilder.bind(orderStatusQueue).to(orderExchange).with(ORDER_STATUS_KEY);
    }

    @Bean
    public Binding orderNotificationBinding(Queue orderNotificationQueue, TopicExchange orderExchange) {
        return BindingBuilder.bind(orderNotificationQueue).to(orderExchange).with(ORDER_NOTIFICATION_KEY);
    }

    @Bean
    public Binding deadLetterBinding(Queue deadLetterQueue, DirectExchange deadLetterExchange) {
        return BindingBuilder.bind(deadLetterQueue).to(deadLetterExchange).with("deadletter");
    }

    /**
     * Bindings for Exponential Backoff Retry Queues
     */
    @Bean
    public Binding orderRetry1Binding(Queue orderRetry1Queue, DirectExchange retryExchange) {
        return BindingBuilder.bind(orderRetry1Queue).to(retryExchange).with("retry.1");
    }

    @Bean
    public Binding orderRetry2Binding(Queue orderRetry2Queue, DirectExchange retryExchange) {
        return BindingBuilder.bind(orderRetry2Queue).to(retryExchange).with("retry.2");
    }

    @Bean
    public Binding orderRetry3Binding(Queue orderRetry3Queue, DirectExchange retryExchange) {
        return BindingBuilder.bind(orderRetry3Queue).to(retryExchange).with("retry.3");
    }

    /**
     * Legacy: Retry queue - messages with TTL will be moved back to order.exchange
     * after delay
     * (Kept for backwards compatibility, new code should use exponential backoff
     * queues)
     */
    @Bean
    public Queue orderRetryQueue() {
        return QueueBuilder.durable("order.retry.queue")
                .withArgument("x-dead-letter-exchange", ORDER_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", ORDER_CREATED_KEY)
                .withArgument("x-message-ttl", retryDelay)
                .build();
    }

    /**
     * Binding retry queue to dead letter exchange
     */
    @Bean
    public Binding orderRetryBinding(Queue orderRetryQueue, DirectExchange deadLetterExchange) {
        return BindingBuilder.bind(orderRetryQueue).to(deadLetterExchange).with("retry");
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate rabbitTemplate = new RabbitTemplate(Objects.requireNonNull(connectionFactory));
        rabbitTemplate.setMessageConverter(Objects.requireNonNull(jsonMessageConverter()));
        return rabbitTemplate;
    }

    @Bean
    public RabbitAdmin rabbitAdmin(ConnectionFactory connectionFactory) {
        RabbitAdmin admin = new RabbitAdmin(Objects.requireNonNull(connectionFactory));
        // Suppress declaration exceptions (queues may already exist with same
        // definition)
        admin.setIgnoreDeclarationExceptions(true);
        logger.info("RabbitAdmin configured with ignoreDeclarationExceptions=true");
        return admin;
    }

    /**
     * Handle startup: Log queue configuration results
     */
    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        logger.info("RabbitMQ Configuration initialized:");
        logger.info("  - Exchange: {} [TopicExchange]", ORDER_EXCHANGE);
        logger.info("  - Dead Letter Exchange: {} [DirectExchange]", DEAD_LETTER_EXCHANGE);
        logger.info("  - Retry Exchange: {} [DirectExchange]", RETRY_EXCHANGE);
        logger.info("  - Main Queues: {}, {}, {}, {}",
                ORDER_CREATED_QUEUE, ORDER_PAYMENT_QUEUE, ORDER_STATUS_QUEUE, ORDER_NOTIFICATION_QUEUE);
        logger.info("  - Dead Letter Queue: {}", ORDER_DEAD_LETTER_QUEUE);
        logger.info("  - Retry Queues: {}, {}, {}",
                ORDER_RETRY_1_QUEUE, ORDER_RETRY_2_QUEUE, ORDER_RETRY_3_QUEUE);
        logger.info("  - Retry Delay: {} ms, Message TTL: {} ms", retryDelay, messageTTL);
    }
}
