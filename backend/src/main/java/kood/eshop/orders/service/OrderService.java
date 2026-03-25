package kood.eshop.orders.service;

import java.math.BigDecimal;
import java.time.Instant;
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

    public OrderService(OrderRepository orderRepository, CartRepository cartRepository,
            ProductRepository productRepository, UserRepository userRepository,
            StripePaymentService stripePaymentService,
            Optional<OrderEventProducer> orderEventProducer,
            ReservationService reservationService) {
        this.orderRepository = orderRepository;
        this.cartRepository = cartRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.stripePaymentService = stripePaymentService;
        this.orderEventProducer = orderEventProducer;
        this.reservationService = reservationService;
    }

    /**
     * Create order from cart and initiate checkout
     * Returns order with Stripe client secret for payment
     */
    @Transactional
    public CheckoutResponse initiateCheckout(CheckoutRequest request, Long userId) throws StripeException {
        logger.info("[CHECKOUT] Starting checkout for cart: {}", request.getCartId());

        Cart cart = cartRepository.findByIdWithItems(request.getCartId())
                .orElseThrow(() -> new RuntimeException("Cart not found"));

        if (cart.isEmpty()) {
            throw new RuntimeException("Cannot checkout empty cart");
        }

        // Check for recent orders with pending payment intents to prevent duplicates
        // This handles cases where checkout is called multiple times for the same
        // session
        List<Order> pendingOrders = orderRepository.findByStatus(OrderStatus.PENDING);

        for (Order existingOrder : pendingOrders) {
            if (existingOrder.getPaymentIntentId() != null) {
                // Only reuse if order was created very recently (within last 5 minutes)
                long minutesSinceCreation = java.time.temporal.ChronoUnit.MINUTES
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

        // Addresses are validated on frontend using Maa-amet InAadress component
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

        Order savedOrder = orderRepository.save(order);

        // Reserve stock for this order (prevents overselling during payment processing)
        // This must be done immediately after order creation
        try {
            reservationService.reserveStock(savedOrder);
            logger.info("Stock reserved for order: {}", savedOrder.getOrderNumber());
        } catch (RuntimeException e) {
            logger.error("Stock reservation failed for order: {}", savedOrder.getOrderNumber(), e);
            // Delete the order if reservation fails
            orderRepository.delete(savedOrder);
            throw e;
        }

        // Create Stripe Payment Intent
        PaymentIntent paymentIntent = stripePaymentService.createPaymentIntent(savedOrder);
        logger.info("Creating Stripe PaymentIntent for order: {}", savedOrder.getOrderNumber());
        logger.info("Stripe PaymentIntent created: {}", paymentIntent.getId());
        logger.info("Stripe clientSecret: {}", paymentIntent.getClientSecret());
        savedOrder.setPaymentIntentId(paymentIntent.getId());
        orderRepository.save(savedOrder);

        // Publish order created event after order is saved
        String customerName = savedOrder.getUser() != null ? savedOrder.getUser().getName()
                : (savedOrder.getShippingAddress() != null ? savedOrder.getShippingAddress().firstName() + " "
                        + savedOrder.getShippingAddress().lastName() : "Guest");
        OrderEvent orderCreatedEvent = OrderEvent.created(
                savedOrder.getId(),
                savedOrder.getOrderNumber(),
                customerEmail,
                customerName,
                savedOrder.getTotalAmount());
        // Publish ORDER_CREATED event only after transaction commit
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        System.out.println("[OrderService] Publishing ORDER_CREATED event for order (after commit): "
                                + savedOrder.getOrderNumber());
                        orderEventProducer.ifPresent(producer -> {
                            producer.publishOrderCreated(orderCreatedEvent);
                            System.out.println("[OrderService] ORDER_CREATED event published for order (after commit): "
                                    + savedOrder.getOrderNumber());
                        });
                    }
                });

        return new CheckoutResponse(
                toDTO(savedOrder),
                paymentIntent.getClientSecret(),
                paymentIntent.getId());
    }

    /**
     * Confirm payment was successful and finalize order
     */
    @Transactional
    public OrderDTO confirmPayment(String paymentIntentId) throws StripeException {
        Order order = orderRepository.findByPaymentIntentId(paymentIntentId)
                .orElseThrow(() -> new RuntimeException("Order not found for payment: " + paymentIntentId));

        PaymentIntent paymentIntent = stripePaymentService.retrievePaymentIntent(paymentIntentId);

        if (stripePaymentService.isPaymentSuccessful(paymentIntent)) {
            // Update order status
            order.updateStatus(OrderStatus.PAID);
            order.setPaymentMethod("card");

            // Deduct stock
            deductStock(order);

            // Recalculate totals before saving
            order.recalculateTotals();
            Order savedOrder = orderRepository.save(order);

            // Publish payment received event to message queue only after transaction commit
            String customerEmail = order.getUser() != null ? order.getUser().getEmail() : order.getGuestEmail();
            OrderEvent paymentEvent = OrderEvent.paymentReceived(
                    savedOrder.getId(),
                    savedOrder.getOrderNumber(),
                    customerEmail,
                    savedOrder.getTotalAmount(),
                    paymentIntentId);
            orderEventProducer.ifPresent(producer -> {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        producer.publishPaymentReceived(paymentEvent);
                    }
                });
            });

            // Clear the user's cart
            if (order.getUser() != null) {
                cartRepository.findByUserIdWithItems(order.getUser().getId())
                        .ifPresent(cart -> {
                            cart.clear();
                            cartRepository.save(cart);
                            // Order status update notification is now handled by NotificationService via
                            // event
                        });
            }

            return toDTO(savedOrder);
        } else {
            throw new RuntimeException("Payment not successful. Status: " + paymentIntent.getStatus());
        }
    }

    /**
     * Handle Stripe webhook for payment confirmation
     */
    @Transactional
    public void handlePaymentWebhook(String paymentIntentId, String status) {
        // Delegate to the richer handler that accepts a failure message
        handlePaymentWebhook(paymentIntentId, status, null);
    }

    /**
     * Handle Stripe webhook for payment confirmation with optional failure message.
     */
    @Transactional
    public void handlePaymentWebhook(String paymentIntentId, String status, String failureMessage) {
        orderRepository.findByPaymentIntentId(paymentIntentId).ifPresent(order -> {
            String customerEmail = order.getUser() != null ? order.getUser().getEmail() : order.getGuestEmail();

            if ("succeeded".equals(status) && order.getStatus() == OrderStatus.PENDING) {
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
                    TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            producer.publishPaymentReceived(paymentEvent);
                        }
                    });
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

                orderRepository.save(order);

                // Publish failure event
                orderEventProducer.ifPresent(producer -> {
                    OrderEvent failEvent = OrderEvent.failed(
                            order.getId(), order.getOrderNumber(), customerEmail);
                    producer.publishStatusChange(failEvent);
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
        if ((order.getStatus() == OrderStatus.PAID || order.getStatus() == OrderStatus.PROCESSING) && order.getPaymentIntentId() != null) {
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
        } else if (order.getStatus() == OrderStatus.PENDING) {
            // If pending, release the reservation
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
        // Allow reviews only for delivered orders
        return orderRepository.existsByUserIdAndProductIdAndStatus(
                userId,
                productId,
                OrderStatus.DELIVERED);
    }

}
