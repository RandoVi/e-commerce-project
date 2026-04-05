package kood.eshop.orders.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.Objects;
import java.util.stream.Collectors;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;

import jakarta.transaction.Transactional;
import kood.eshop.cart.entity.Cart;
import kood.eshop.cart.entity.CartItem;
import kood.eshop.cart.repository.CartRepository;
import kood.security.auth.repository.UserRepository;
import kood.eshop.messaging.dto.OrderEvent;
import kood.eshop.messaging.service.OrderEventProducer;
import kood.eshop.orders.dto.CheckoutRequest;
import kood.eshop.orders.dto.OrderDTO;
import kood.eshop.orders.dto.OrderItemDTO;
import kood.eshop.orders.dto.ShippingAddressDTO;
import kood.eshop.orders.dto.CheckoutResponse;
import kood.eshop.orders.entity.Order;
import kood.eshop.orders.entity.OrderItem;
import kood.eshop.orders.entity.OrderStatus;
import kood.eshop.orders.entity.ShippingAddress;
import kood.eshop.orders.repository.OrderRepository;
import kood.eshop.payment.service.StripePaymentService;
import kood.eshop.product.entity.Product;
import kood.eshop.product.repository.ProductRepository;
import kood.security.auth.entity.UserInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.context.ApplicationContext;
import java.util.Date;

/**
 * Message Queue Integration:
 * - Publishes events for order lifecycle changes (when RabbitMQ is enabled)
 * - Enables async processing of notifications and fulfillment
 * 
 * Note: Address validation is handled on frontend using Maa-amet InAadress
 * component
 * Backend accepts validated addresses from frontend
 */
@Service
public class OrderService {

    private static final Logger logger = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final StripePaymentService stripePaymentService;
    private final Optional<OrderEventProducer> orderEventProducer;
    private final ReservationService reservationService;
    private final TaskScheduler taskScheduler;
    private final ApplicationContext applicationContext;

    public OrderService(OrderRepository orderRepository, CartRepository cartRepository,
            ProductRepository productRepository, UserRepository userRepository,
            StripePaymentService stripePaymentService,
            Optional<OrderEventProducer> orderEventProducer,
            ReservationService reservationService,
            TaskScheduler taskScheduler,
            ApplicationContext applicationContext) {
        this.orderRepository = orderRepository;
        this.cartRepository = cartRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.stripePaymentService = stripePaymentService;
        this.orderEventProducer = orderEventProducer;
        this.reservationService = reservationService;
        this.taskScheduler = taskScheduler;
        this.applicationContext = applicationContext;
    }

    /**
     * Create order from cart and initiate checkout
     * Returns order with Stripe client secret for payment
     */
    public CheckoutResponse initiateCheckout(CheckoutRequest request, Long userId) throws StripeException {
        logger.info("[CHECKOUT] Starting checkout for cart: {}", request.getCartId());

        Cart cart = cartRepository.findByIdWithItems(request.getCartId())
                .orElseThrow(() -> new RuntimeException("Cart not found"));

        if (cart.isEmpty()) {
            throw new RuntimeException("Cannot checkout empty cart");
        }

        // Check for recent orders with processing payment intents to prevent duplicates
        // This handles cases where checkout is called multiple times for the same
        // session
        List<Order> processingOrders = orderRepository.findByStatus(OrderStatus.PROCESSING);

        for (Order existingOrder : processingOrders) {
            if (existingOrder.getPaymentIntentId() != null) {
                // Only reuse if order was created very recently (within last 5 minutes)
                long minutesSinceCreation = ChronoUnit.MINUTES
                        .between(existingOrder.getCreatedAt(), Instant.now());

                if (minutesSinceCreation <= 5) {
                    logger.info("[CHECKOUT] Found existing recent order {} with payment intent {}, reusing it",
                            existingOrder.getOrderNumber(), existingOrder.getPaymentIntentId());

                    try {
                        PaymentIntent paymentIntent = stripePaymentService.retrievePaymentIntent(
                                existingOrder.getPaymentIntentId());

                        // If payment intent is still in requires_payment_method, return it
                        if ("requires_payment_method".equals(paymentIntent.getStatus())) {
                            return new CheckoutResponse(
                                    toDTO(existingOrder),
                                    paymentIntent.getClientSecret(),
                                    paymentIntent.getId());
                        }
                    } catch (StripeException e) {
                        logger.warn("[CHECKOUT] Failed to retrieve existing payment intent, will create new one", e);
                    }
                }
            }
        }

        // Validate stock availability
        validateStock(cart);

        logger.info("Accepting pre-validated shipping address from frontend");
        if (!request.isSameAsShipping()) {
            logger.info("Accepting pre-validated billing address from frontend");
        }

        // Create order
        Order order = new Order();
        order.setOrderNumber(generateOrderNumber());

        // Set user or guest email
        String customerEmail;
        if (userId != null) {
            UserInfo user = userRepository.findById(userId)
                    .orElseThrow(() -> new RuntimeException("User not found"));
            order.setUser(user);
            customerEmail = user.getEmail();
        } else {
            order.setGuestEmail(request.getGuestEmail());
            customerEmail = request.getGuestEmail();
        }

        // Set shipping address
        order.setShippingAddress(request.getShippingAddress());

        // Set billing address
        ShippingAddress billingAddress = request.isSameAsShipping()
                ? request.getShippingAddress()
                : request.getBillingAddress();
        order.setBillingAddress(billingAddress);

        order.setCustomerNotes(request.getCustomerNotes());

        // Convert cart items to order items
        for (CartItem cartItem : cart.getItems()) {
            OrderItem orderItem = new OrderItem(cartItem.getProduct(), cartItem.getQuantity());
            order.addItem(orderItem);
        }

        // Calculate shipping and tax
        BigDecimal flatShipping = BigDecimal.valueOf(5);
        BigDecimal subtotal = order.getItems().stream()
                .map(OrderItem::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal tax = subtotal.multiply(BigDecimal.valueOf(0.10));
        order.setShippingCost(flatShipping);
        order.setTaxAmount(tax);

        order.recalculateTotals();

        // Persist order and reserve stock in a transaction
        Order savedOrder = createOrderAndReserve(request, userId);

        // Now call external Stripe service outside of the DB transaction
        try {
            PaymentIntent paymentIntent = stripePaymentService.createPaymentIntent(savedOrder);
            logger.info("Creating Stripe PaymentIntent for order: {}", savedOrder.getOrderNumber());
            logger.info("Stripe PaymentIntent created: {}", paymentIntent.getId());

            savedOrder.setPaymentIntentId(paymentIntent.getId());
            orderRepository.save(savedOrder);

            // Publish order created event (no active transaction); publish immediately
            String customerName = savedOrder.getUser() != null ? savedOrder.getUser().getName()
                    : (savedOrder.getShippingAddress() != null ? savedOrder.getShippingAddress().firstName() + " "
                            + savedOrder.getShippingAddress().lastName() : "Guest");
            OrderEvent orderCreatedEvent = OrderEvent.created(
                    savedOrder.getId(),
                    savedOrder.getOrderNumber(),
                    customerEmail,
                    customerName,
                    savedOrder.getTotalAmount());
            orderEventProducer.ifPresent(producer -> producer.publishOrderCreated(orderCreatedEvent));

            return new CheckoutResponse(
                    toDTO(savedOrder),
                    paymentIntent.getClientSecret(),
                    paymentIntent.getId());
        } catch (StripeException e) {
            // On Stripe failures, release stock reservation but KEEP the order in
            // PROCESSING
            // state
            // This allows the user to retry checkout and the system will reuse this order
            // if they retry within 5 minutes (see duplicate order prevention logic above)
            logger.error("[CHECKOUT] Stripe PaymentIntent creation failed for order {}: {}",
                    savedOrder.getOrderNumber(), e.getMessage());

            try {
                reservationService.releaseReservation(savedOrder);
                logger.info("[CHECKOUT] Stock reservation released for order {} due to Stripe failure: {}",
                        savedOrder.getOrderNumber(), e.getMessage());
            } catch (Exception ex) {
                logger.warn("[CHECKOUT] Failed to release reservation after Stripe error for order {}: {}",
                        savedOrder.getOrderNumber(), ex.getMessage());
            }

            // Order remains in PENDING status - user can retry checkout
            // The duplicate order prevention logic will find and reuse this order
            throw e;
        }
    }

    @Transactional
    protected Order createOrderAndReserve(CheckoutRequest request, Long userId) {
        Cart cart = cartRepository.findByIdWithItems(request.getCartId())
                .orElseThrow(() -> new RuntimeException("Cart not found"));

        if (cart.isEmpty()) {
            throw new RuntimeException("Cannot checkout empty cart");
        }

        // Validate stock availability
        validateStock(cart);

        // Create order entity inside transaction to ensure managed product references
        Order order = new Order();
        order.setOrderNumber(generateOrderNumber());

        // Set user or guest email
        if (userId != null) {
            UserInfo user = userRepository.findById(userId)
                    .orElseThrow(() -> new RuntimeException("User not found"));
            order.setUser(user);
        } else {
            order.setGuestEmail(request.getGuestEmail());
        }

        // Set shipping and billing addresses
        order.setShippingAddress(request.getShippingAddress());
        ShippingAddress billingAddress = request.isSameAsShipping()
                ? request.getShippingAddress()
                : request.getBillingAddress();
        order.setBillingAddress(billingAddress);

        order.setCustomerNotes(request.getCustomerNotes());

        // Convert cart items to order items using managed product references
        for (CartItem cartItem : cart.getItems()) {
            Product managedProduct = productRepository.findById(cartItem.getProduct().getId())
                    .orElseThrow(() -> new RuntimeException("Product not found"));
            OrderItem orderItem = new OrderItem(managedProduct, cartItem.getQuantity());
            order.addItem(orderItem);
        }

        // Calculate shipping and tax
        BigDecimal flatShipping = BigDecimal.valueOf(5);
        BigDecimal subtotal = order.getItems().stream()
                .map(OrderItem::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal tax = subtotal.multiply(BigDecimal.valueOf(0.10));
        order.setShippingCost(flatShipping);
        order.setTaxAmount(tax);

        order.recalculateTotals();

        Order savedOrder = orderRepository.save(order);

        // Ensure items collection is initialized while still in the transaction
        // to avoid LazyInitializationException when DTO conversion happens
        // after the transaction has closed.
        savedOrder.getItems().size();

        // Reserve stock for this order (prevents overselling during payment processing)
        try {
            reservationService.reserveStock(savedOrder);
            logger.info("Stock reserved for order: {}", savedOrder.getOrderNumber());
        } catch (RuntimeException e) {
            logger.error("Stock reservation failed for order: {}", savedOrder.getOrderNumber(), e);
            // Delete the order if reservation fails
            orderRepository.delete(savedOrder);
            throw e;
        }

        return savedOrder;
    }

    /**
     * Confirm payment was initiated and set to PROCESSING state
     * The scheduled task will finalize to PAID after checking payment status
     */
    @Transactional
    public OrderDTO confirmPayment(String paymentIntentId) throws StripeException {
        Order order = orderRepository.findByPaymentIntentId(paymentIntentId)
                .orElseThrow(() -> new RuntimeException("Order not found for payment: " + paymentIntentId));

        try {
            PaymentIntent paymentIntent = stripePaymentService.retrievePaymentIntent(paymentIntentId);
            String status = paymentIntent.getStatus();

            // Check for explicit payment failure
            if ("payment_failed".equals(status)) {
                throw new RuntimeException("Payment has failed. Please try again with another payment method.");
            }

            // For any other status (succeeded, processing, requires_action, etc.), move to
            // PROCESSING
            // The scheduled task will check the final status after 30 seconds
            if (order.getStatus() != OrderStatus.PROCESSING) {
                order.updateStatus(OrderStatus.PROCESSING);
            }
            order.setPaymentMethod("card");

            // Persist the processing state
            Order savedOrder = orderRepository.save(order);

            // Publish a status change event to notify user that order is PROCESSING
            String customerEmail = order.getUser() != null ? order.getUser().getEmail() : order.getGuestEmail();
            OrderEvent processingEvent = OrderEvent.statusChanged(
                    savedOrder.getId(), savedOrder.getOrderNumber(), customerEmail, OrderStatus.PROCESSING.name());
            orderEventProducer.ifPresent(producer -> {
                try {
                    TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            producer.publishStatusChange(processingEvent);
                        }
                    });
                } catch (IllegalStateException e) {
                    // No active transaction (unit tests), publish immediately
                    producer.publishStatusChange(processingEvent);
                }
            });

            // Schedule automatic confirmation after 30 seconds (simulates payment
            // processing delay)
            final String piId = paymentIntentId;
            try {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        long delayMs = 30_000L; // 30 seconds to simulate payment processing
                        schedulePaymentConfirmation(piId, delayMs);
                    }
                });
            } catch (IllegalStateException e) {
                // No active transaction (unit tests), schedule immediately
                long delayMs = 30_000L;
                schedulePaymentConfirmation(piId, delayMs);
            }

            return toDTO(savedOrder);
        } catch (StripeException e) {
            logger.warn("StripeException while retrieving PaymentIntent {}: {}.", paymentIntentId, e.getMessage());
            throw e;
        }
    }

    /**
     * Schedule payment confirmation check
     * Checks payment status and handles success/failure accordingly
     */
    private void schedulePaymentConfirmation(String paymentIntentId, long delayMs) {
        taskScheduler.schedule(() -> {
            try {
                PaymentIntent pi = stripePaymentService.retrievePaymentIntent(paymentIntentId);
                logger.info("Scheduled confirmation check for {}: status = {}", paymentIntentId, pi.getStatus());

                if (stripePaymentService.isPaymentSuccessful(pi)) {
                    // Payment succeeded - finalize to PAID
                    logger.info("Payment succeeded for {}, finalizing to PAID", paymentIntentId);
                    OrderService proxy = applicationContext.getBean(OrderService.class);
                    proxy.handlePaymentWebhook(paymentIntentId, "succeeded");
                } else if ("payment_failed".equals(pi.getStatus())) {
                    // Payment failed - update order to FAILED and send notification
                    logger.warn("Payment failed for {}, updating order to FAILED", paymentIntentId);
                    String failureMsg = pi.getLastPaymentError() != null
                            ? pi.getLastPaymentError().getMessage()
                            : "Payment was declined";
                    OrderService proxy = applicationContext.getBean(OrderService.class);
                    proxy.handlePaymentWebhook(paymentIntentId, "payment_failed", failureMsg);
                } else {
                    // Payment still pending
                    logger.info("Payment still pending for {}: {}", paymentIntentId, pi.getStatus());
                }
            } catch (com.stripe.exception.StripeException se) {
                logger.warn("Stripe API error during scheduled confirmation for {}: {}", paymentIntentId,
                        se.getMessage());
            } catch (Exception ex) {
                logger.error("Unexpected error during scheduled payment confirmation for {}: {}", paymentIntentId,
                        ex.getMessage(), ex);
            }
        }, new Date(System.currentTimeMillis() + delayMs));
    }

    /**
     * Handle Stripe webhook for payment confirmation
     */
    @Transactional
    @CacheEvict(value = { "order", "user-orders" }, allEntries = true)
    public void handlePaymentWebhook(String paymentIntentId, String status) {
        // Delegate to the richer handler that accepts a failure message
        handlePaymentWebhook(paymentIntentId, status, null);
    }

    /**
     * Handle Stripe webhook for payment confirmation with optional failure message.
     */
    @Transactional
    @CacheEvict(value = { "order", "user-orders" }, allEntries = true)
    public void handlePaymentWebhook(String paymentIntentId, String status, String failureMessage) {
        orderRepository.findByPaymentIntentId(paymentIntentId).ifPresent(order -> {
            String customerEmail = order.getUser() != null ? order.getUser().getEmail() : order.getGuestEmail();
            // Accept succeeded events for both PENDING and PROCESSING orders so that
            // orders moved to PROCESSING by the client-side confirmation are finalized
            // when the webhook arrives.
            if ("succeeded".equals(status) && order.getStatus() == OrderStatus.PROCESSING) {
                order.updateStatus(OrderStatus.PAID);
                order.setPaymentMethod("card");
                deductStock(order);

                if (order.getUser() != null) {
                    cartRepository.findByUserIdWithItems(order.getUser().getId())
                            .ifPresent(cart -> {
                                cart.clear();
                                cartRepository.save(cart);
                            });
                }

                orderRepository.save(order);

                // Publish payment event only after transaction commit
                OrderEvent paymentEvent = OrderEvent.paymentReceived(
                        order.getId(), order.getOrderNumber(), customerEmail,
                        order.getTotalAmount(), paymentIntentId);
                orderEventProducer.ifPresent(producer -> {
                    try {
                        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                            @Override
                            public void afterCommit() {
                                producer.publishPaymentReceived(paymentEvent);
                            }
                        });
                    } catch (IllegalStateException e) {
                        // No active transaction (unit tests), publish immediately
                        producer.publishPaymentReceived(paymentEvent);
                    }
                });

            } else if ("payment_failed".equals(status)) {
                order.updateStatus(OrderStatus.FAILED);

                // Store user-facing failure message on order if provided
                if (failureMessage != null) {
                    order.setPaymentFailureMessage(failureMessage);
                }

                // Release the reservation since payment failed
                reservationService.releaseReservation(order);
                logger.info("Stock reservation released for failed order: {}", order.getOrderNumber());

                Order savedOrder = orderRepository.save(order);
                if (savedOrder == null) {
                    savedOrder = order;
                }
                final Order persistedOrder = savedOrder;

                // Publish failure event after status is persisted
                // This ensures the email notification reflects the FAILED status stored in the
                // database
                orderEventProducer.ifPresent(producer -> {
                    try {
                        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                            @Override
                            public void afterCommit() {
                                OrderEvent failEvent = OrderEvent.failed(
                                        persistedOrder.getId(), persistedOrder.getOrderNumber(), customerEmail);
                                producer.publishStatusChange(failEvent);
                                logger.info("Published FAILED event for order: {} with email notification",
                                        persistedOrder.getOrderNumber());
                            }
                        });
                    } catch (IllegalStateException e) {
                        // No active transaction (unit tests), publish immediately
                        OrderEvent failEvent = OrderEvent.failed(
                                persistedOrder.getId(), persistedOrder.getOrderNumber(), customerEmail);
                        producer.publishStatusChange(failEvent);
                    }
                });
            }
        });
    }

    /**
     * Get order by ID
     */
    @Cacheable(value = "order", key = "#orderId", unless = "#result == null")
    public OrderDTO getOrderById(Long orderId) {
        Order order = orderRepository.findByIdWithItems(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));
        return toDTO(order);
    }

    /**
     * Get order by order number
     */
    @Cacheable(value = "order", key = "#orderNumber", unless = "#result == null")
    public OrderDTO getOrderByNumber(String orderNumber) {
        Order order = orderRepository.findByOrderNumberWithItemsAndProducts(orderNumber)
                .orElseThrow(() -> new RuntimeException("Order not found"));
        return toDTO(order);
    }

    /**
     * Get order by paymentIntentId (for frontend summary)
     */
    @Cacheable(value = "order", key = "#paymentIntentId", unless = "#result == null")
    public OrderDTO getOrderByPaymentIntentId(String paymentIntentId) {
        System.out.println("[OrderService] Looking up order by paymentIntentId: " + paymentIntentId);
        Optional<Order> orderOpt = orderRepository.findByPaymentIntentId(paymentIntentId);
        if (orderOpt.isPresent()) {
            System.out.println("[OrderService] Order found for paymentIntentId: " + paymentIntentId + ", orderNumber: "
                    + orderOpt.get().getOrderNumber());
            return toDTO(orderOpt.get());
        } else {
            System.out.println("[OrderService] No order found for paymentIntentId: " + paymentIntentId);
            throw new RuntimeException("Order not found for paymentIntentId: " + paymentIntentId);
        }
    }

    /**
     * Get orders for a user
     */
    @Cacheable(value = "user-orders", key = "#userId", unless = "#result == null || #result.isEmpty()")
    public List<OrderDTO> getUserOrders(Long userId) {
        List<Order> orders = orderRepository.findByUserIdWithItemsAndProducts(userId);
        return orders.stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    /**
     * Update order status (admin)
     */
    @Transactional
    @CacheEvict(value = { "order", "user-orders" }, allEntries = true)
    public OrderDTO updateOrderStatus(Long orderId, OrderStatus newStatus) {
        Order order = orderRepository.findById(Objects.requireNonNull(orderId))
                .orElseThrow(() -> new RuntimeException("Order not found"));

        order.updateStatus(newStatus);
        Order savedOrder = orderRepository.save(order);

        // Publish status change event
        String customerEmail = order.getUser() != null ? order.getUser().getEmail() : order.getGuestEmail();
        orderEventProducer.ifPresent(producer -> {
            OrderEvent statusEvent = OrderEvent.statusChanged(
                    savedOrder.getId(), savedOrder.getOrderNumber(), customerEmail, newStatus.name());
            producer.publishStatusChange(statusEvent);
        });

        return toDTO(savedOrder);
    }

    /**
     * Add tracking information to order
     */
    @Transactional
    public OrderDTO addTrackingInfo(Long orderId, String trackingNumber, String carrier) {
        Order order = orderRepository.findById(Objects.requireNonNull(orderId))
                .orElseThrow(() -> new RuntimeException("Order not found"));

        order.setTrackingNumber(trackingNumber);
        order.setShippingCarrier(carrier);
        order.updateStatus(OrderStatus.SHIPPED);

        Order savedOrder = orderRepository.save(order);

        // Publish shipped event
        String customerEmail = order.getUser() != null ? order.getUser().getEmail() : order.getGuestEmail();
        orderEventProducer.ifPresent(producer -> {
            OrderEvent shippedEvent = OrderEvent.shipped(
                    savedOrder.getId(), savedOrder.getOrderNumber(), customerEmail, trackingNumber, carrier);
            producer.publishStatusChange(shippedEvent);
        });

        return toDTO(savedOrder);
    }

    /**
     * Cancel order and process refund if paid
     */
    @Transactional
    @CacheEvict(value = { "order", "user-orders" }, allEntries = true)
    public OrderDTO cancelOrder(Long orderId) throws StripeException {
        Order order = orderRepository.findById(Objects.requireNonNull(orderId))
                .orElseThrow(() -> new RuntimeException("Order not found"));

        if (order.getStatus() == OrderStatus.SHIPPED || order.getStatus() == OrderStatus.DELIVERED) {
            throw new RuntimeException("Cannot cancel shipped or delivered orders");
        }

        String customerEmail = order.getUser() != null ? order.getUser().getEmail() : order.getGuestEmail();

        // If paid or processing, process refund
        if ((order.getStatus() == OrderStatus.PAID || order.getStatus() == OrderStatus.PROCESSING)
                && order.getPaymentIntentId() != null) {
            stripePaymentService.createFullRefund(order.getPaymentIntentId());
            order.updateStatus(OrderStatus.REFUNDED);

            // Restore stock
            restoreStock(order);

            // Publish refund event
            orderEventProducer.ifPresent(producer -> {
                OrderEvent refundEvent = OrderEvent.refunded(
                        order.getId(), order.getOrderNumber(), customerEmail, order.getTotalAmount());
                producer.publishStatusChange(refundEvent);
            });
        } else if (order.getStatus() == OrderStatus.PROCESSING) {
            // If processing, release the reservation
            reservationService.releaseReservation(order);
            logger.info("Stock reservation released for cancelled order: {}", order.getOrderNumber());

            order.updateStatus(OrderStatus.CANCELLED);

            // Publish cancellation event
            orderEventProducer.ifPresent(producer -> {
                OrderEvent cancelEvent = OrderEvent.cancelled(
                        order.getId(), order.getOrderNumber(), customerEmail);
                producer.publishStatusChange(cancelEvent);
            });
        } else {
            order.updateStatus(OrderStatus.CANCELLED);

            // Publish cancellation event
            orderEventProducer.ifPresent(producer -> {
                OrderEvent cancelEvent = OrderEvent.cancelled(
                        order.getId(), order.getOrderNumber(), customerEmail);
                producer.publishStatusChange(cancelEvent);
            });
        }

        Order savedOrder = orderRepository.save(order);
        return toDTO(savedOrder);
    }

    // Helper methods

    private void validateStock(Cart cart) {
        for (CartItem item : cart.getItems()) {
            Product product = item.getProduct();
            int availableForReservation = product.getQuantity() - product.getReservedQuantity();
            if (availableForReservation < item.getQuantity()) {
                throw new RuntimeException(
                        "Insufficient stock for " + product.getName() +
                                ". Available: " + availableForReservation);
            }
        }
    }

    private void deductStock(Order order) {
        // Confirm reservations - converts reserved quantity to actual deduction
        reservationService.confirmReservation(order);
        logger.info("Stock deducted and reservation confirmed for order: {}", order.getOrderNumber());
    }

    private void restoreStock(Order order) {
        for (OrderItem item : order.getItems()) {
            Product product = item.getProduct();
            product.setQuantity(product.getQuantity() + item.getQuantity());
            productRepository.save(product);
        }
    }

    private String generateOrderNumber() {
        return "ORD-" + Instant.now().toEpochMilli() + "-" +
                UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private OrderDTO toDTO(Order order) {
        List<OrderItemDTO> itemDTOs = order.getItems().stream()
                .map(this::toItemDTO)
                .collect(Collectors.toList());

        ShippingAddressDTO shippingAddress = order.getShippingAddress() == null ? null
                : new ShippingAddressDTO(
                        order.getShippingAddress().firstName(),
                        order.getShippingAddress().lastName(),
                        order.getShippingAddress().addressLine1(),
                        "",
                        order.getShippingAddress().addressLine2(),
                        order.getShippingAddress().city(),
                        order.getShippingAddress().state(),
                        order.getShippingAddress().postalCode(),
                        order.getShippingAddress().country(),
                        order.getShippingAddress().phone());

        ShippingAddressDTO billingAddress = order.getBillingAddress() == null ? null
                : new ShippingAddressDTO(
                        order.getBillingAddress().firstName(),
                        order.getBillingAddress().lastName(),
                        order.getBillingAddress().addressLine1(),
                        "",
                        order.getBillingAddress().addressLine2(),
                        order.getBillingAddress().city(),
                        order.getBillingAddress().state(),
                        order.getBillingAddress().postalCode(),
                        order.getBillingAddress().country(),
                        order.getBillingAddress().phone());

        String customerEmail = order.getUser() != null ? order.getUser().getEmail() : order.getGuestEmail();
        String customerName = order.getUser() != null ? order.getUser().getFullName()
                : (order.getShippingAddress() != null
                        ? order.getShippingAddress().firstName() + " " + order.getShippingAddress().lastName()
                        : "Guest");

        return new OrderDTO(
                order.getId(),
                order.getOrderNumber(),
                order.getStatus(),
                itemDTOs,
                order.getSubtotal(),
                order.getShippingCost(),
                order.getTaxAmount(),
                order.getTotalAmount(),
                order.getTotalItems(),
                shippingAddress,
                billingAddress,
                customerEmail,
                customerName,
                order.getTrackingNumber(),
                order.getShippingCarrier(),
                order.getCreatedAt(),
                order.getPaidAt(),
                order.getShippedAt(),
                order.getDeliveredAt());
    }

    private OrderItemDTO toItemDTO(OrderItem item) {
        String imageUrl = null;
        Product product = item.getProduct();
        if (product != null) {
            // Fetch main image only if available
            imageUrl = productRepository.findMainImageUrlByProductId(product.getId());
        }
        return new OrderItemDTO(
                item.getId(),
                product != null ? product.getId() : null,
                item.getProductName(),
                imageUrl,
                item.getQuantity(),
                item.getUnitPrice(),
                item.getLineTotal());
    }

    public boolean hasPurchasedProduct(Long userId, Long productId) {
        // Allow reviews once payment is completed or order is already in
        // fulfillment/delivery
        return orderRepository.existsByUserIdAndProductIdAndStatusIn(
                userId,
                productId,
                List.of(OrderStatus.PAID, OrderStatus.SHIPPED, OrderStatus.DELIVERED));
    }

}
