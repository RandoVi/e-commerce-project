package kood.eshop.orders;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.stripe.exception.StripeException;
import com.stripe.exception.InvalidRequestException;
import com.stripe.model.PaymentIntent;

import kood.eshop.cart.entity.Cart;
import kood.eshop.cart.entity.CartItem;
import kood.eshop.cart.repository.CartRepository;
import kood.eshop.orders.dto.CheckoutRequest;
import kood.eshop.orders.dto.CheckoutResponse;
import kood.eshop.orders.entity.Order;
import kood.eshop.orders.entity.OrderStatus;
import kood.eshop.orders.entity.ShippingAddress;
import kood.eshop.orders.repository.OrderRepository;
import kood.eshop.orders.service.OrderService;
import kood.eshop.orders.service.ReservationService;
import kood.eshop.payment.service.StripePaymentService;
import kood.eshop.product.entity.Product;
import kood.eshop.product.repository.ProductRepository;
import kood.security.auth.entity.UserInfo;
import kood.security.auth.repository.UserRepository;
import kood.security.encryption.EmailHashService;

/**
 * Comprehensive integration tests for the checkout flow covering all scenarios:
 * - Successful checkout and payment
 * - Stripe API failures (connection errors, rate limits, etc.)
 * - Payment declined with user-friendly error messages
 * - Retry scenarios with order persistence
 * - Order history for authenticated users
 */
@SuppressWarnings("null")
@SpringBootTest
@ActiveProfiles("test")
@DisplayName("Checkout Flow Integration Tests")
public class CheckoutFlowIntegrationTest {

    @Autowired
    private OrderService orderService;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EmailHashService emailHashService;

    @MockitoBean
    private StripePaymentService stripePaymentService;

    @MockitoBean
    private ReservationService reservationService;

    private Product testProduct;
    private Cart testCart;
    private UserInfo testUser;
    private ShippingAddress shippingAddress;
    private final String TEST_EMAIL = "test@example.com";
    private final String GUEST_EMAIL = "guest@example.com";

    @BeforeEach
    void setUp() {
        // Clean up test data between tests (orders and carts only to avoid FK
        // constraints)
        orderRepository.deleteAll();
        cartRepository.deleteAll();
        // Create fresh test data

        // Create test product
        testProduct = new Product();
        testProduct.setName("Test Product");
        testProduct.setPrice(BigDecimal.valueOf(100.00));
        testProduct.setQuantity(100);
        testProduct = productRepository.save(testProduct);

        // Create test user
        testUser = new UserInfo();
        String uniqueTestEmail = "test+" + UUID.randomUUID() + "@example.com";
        testUser.setEmail(uniqueTestEmail);
        // Ensure email hash is populated to satisfy NOT NULL DB constraint
        testUser.setEmailHash(emailHashService.generateEmailHash(uniqueTestEmail));
        testUser.setName("Test User");
        testUser.setPassword("hashedPassword");
        testUser = userRepository.save(testUser);

        // Create test cart with items
        testCart = new Cart();
        testCart.setUser(testUser);
        CartItem cartItem = new CartItem();
        cartItem.setProduct(testProduct);
        cartItem.setQuantity(2);
        cartItem.setCart(testCart);
        testCart.addItem(cartItem);
        testCart = cartRepository.save(testCart);

        // Create shipping address
        shippingAddress = new ShippingAddress(
                "John", "Doe", "123 Main St", "Apt 1",
                "Springfield", "IL", "62701", "USA",
                "+1234567890");

        // Mock reservation service - allow stock reservations
        doNothing().when(reservationService).reserveStock(any());
        doNothing().when(reservationService).releaseReservation(any());
        doNothing().when(reservationService).confirmReservation(any());
    }

    @Nested
    @DisplayName("Successful Checkout Scenarios")
    class SuccessfulCheckoutScenarios {

        @Test
        @DisplayName("User should successfully initiate checkout and receive payment intent")
        void testInitiateCheckout_Success() throws StripeException {
            // Arrange
            CheckoutRequest request = createCheckoutRequest(TEST_EMAIL, true);
            PaymentIntent mockPaymentIntent = createMockPaymentIntent("pi_success_1", "requires_payment_method");
            when(stripePaymentService.createPaymentIntent(any())).thenReturn(mockPaymentIntent);

            // Act
            CheckoutResponse response = orderService.initiateCheckout(request, testUser.getId());

            // Assert
            assertNotNull(response);
            assertNotNull(response.clientSecret());
            assertEquals("pi_success_1", response.paymentIntentId());

            // Order should be persisted in PENDING status
            Optional<Order> savedOrder = orderRepository.findByPaymentIntentId("pi_success_1");
            assertTrue(savedOrder.isPresent());
            assertEquals(OrderStatus.PROCESSING, savedOrder.get().getStatus());
            assertEquals(testUser.getId(), savedOrder.get().getUser().getId());
        }

        @Test
        @DisplayName("Guest user should successfully initiate checkout")
        void testInitiateCheckout_Guest_Success() throws StripeException {
            // Arrange
            CheckoutRequest request = createCheckoutRequest(GUEST_EMAIL, false);
            PaymentIntent mockPaymentIntent = createMockPaymentIntent("pi_guest_1", "requires_payment_method");
            when(stripePaymentService.createPaymentIntent(any())).thenReturn(mockPaymentIntent);

            // Act
            CheckoutResponse response = orderService.initiateCheckout(request, null);

            // Assert
            Optional<Order> savedOrder = orderRepository.findByPaymentIntentId("pi_guest_1");
            assertTrue(savedOrder.isPresent());
            assertNull(savedOrder.get().getUser());
            assertEquals(GUEST_EMAIL, savedOrder.get().getGuestEmail());
        }

        @Test
        @DisplayName("Successful payment should move order to PROCESSING then PAID")
        void testPaymentFlow_Success() throws StripeException {
            // Arrange - Setup initial checkout
            CheckoutRequest request = createCheckoutRequest(TEST_EMAIL, true);
            PaymentIntent mockPaymentIntent = createMockPaymentIntent("pi_paid_1", "requires_payment_method");
            when(stripePaymentService.createPaymentIntent(any())).thenReturn(mockPaymentIntent);

            CheckoutResponse checkoutResponse = orderService.initiateCheckout(request, testUser.getId());

            // Act - Confirm payment
            PaymentIntent succeededIntent = createMockPaymentIntent("pi_paid_1", "succeeded");
            when(stripePaymentService.retrievePaymentIntent("pi_paid_1")).thenReturn(succeededIntent);
            when(stripePaymentService.isPaymentSuccessful(succeededIntent)).thenReturn(true);

            orderService.confirmPayment("pi_paid_1");

            // Assert - Order moved to PROCESSING
            Order order = orderRepository.findByPaymentIntentId("pi_paid_1").get();
            assertEquals(OrderStatus.PROCESSING, order.getStatus());

            // Act - Webhook receives succeeded event
            orderService.handlePaymentWebhook("pi_paid_1", "succeeded");

            // Assert - Order moved to PAID
            order = orderRepository.findByPaymentIntentId("pi_paid_1").get();
            assertEquals(OrderStatus.PAID, order.getStatus());
            assertEquals("card", order.getPaymentMethod());
        }

        @Test
        @DisplayName("Authenticated user should see their order in history after successful payment")
        void testUserOrderHistory_AfterSuccess() throws StripeException {
            // Arrange - Create and complete an order
            CheckoutRequest request = createCheckoutRequest(TEST_EMAIL, true);
            PaymentIntent mockPaymentIntent = createMockPaymentIntent("pi_hist_1", "requires_payment_method");
            when(stripePaymentService.createPaymentIntent(any())).thenReturn(mockPaymentIntent);

            orderService.initiateCheckout(request, testUser.getId());

            PaymentIntent succeededIntent = createMockPaymentIntent("pi_hist_1", "succeeded");
            when(stripePaymentService.retrievePaymentIntent("pi_hist_1")).thenReturn(succeededIntent);
            when(stripePaymentService.isPaymentSuccessful(succeededIntent)).thenReturn(true);

            orderService.confirmPayment("pi_hist_1");
            orderService.handlePaymentWebhook("pi_hist_1", "succeeded");

            // Act - Get user's orders
            var userOrders = orderService.getUserOrders(testUser.getId());

            // Assert - Order appears in history
            assertEquals(1, userOrders.size());
            assertEquals(OrderStatus.PAID, userOrders.get(0).status());
        }
    }

    @Nested
    @DisplayName("Stripe Failure Scenarios")
    class StripeFailureScenarios {

        @Test
        @DisplayName("Order should PERSIST when Stripe PaymentIntent creation fails")
        void testInitiateCheckout_StripeFailure_OrderPersists() throws StripeException {
            // Arrange
            CheckoutRequest request = createCheckoutRequest(TEST_EMAIL, true);
            InvalidRequestException stripeFailure = new InvalidRequestException(
                    "Connection timeout", "request_timeout", null, null, null, null);
            when(stripePaymentService.createPaymentIntent(any())).thenThrow(stripeFailure);

            // Act & Assert - Exception thrown
            StripeException thrown = assertThrows(StripeException.class,
                    () -> orderService.initiateCheckout(request, testUser.getId()));
            assertEquals("Connection timeout", thrown.getMessage());

            // Assert - Order was CREATED but reservation was RELEASED (for retry)
            List<Order> processingOrders = orderRepository.findByStatus(OrderStatus.PROCESSING);
            assertEquals(1, processingOrders.size());

            Order order = processingOrders.get(0);
            assertEquals(OrderStatus.PROCESSING, order.getStatus());
            assertNull(order.getPaymentIntentId()); // No payment intent since creation failed
            assertEquals(testUser.getId(), order.getUser().getId());

            // Verify reservation was released
            verify(reservationService, times(1)).releaseReservation(any());
        }

        @Test
        @DisplayName("User should be able to retry checkout after Stripe failure")
        void testRetryCheckout_AfterStripeFailure() throws StripeException {
            // Arrange - First attempt fails
            CheckoutRequest request = createCheckoutRequest(TEST_EMAIL, true);
            InvalidRequestException stripeFailure = new InvalidRequestException(
                    "Rate limit exceeded", "rate_limit", null, null, null, null);
            when(stripePaymentService.createPaymentIntent(any())).thenThrow(stripeFailure);

            // Act - First checkout attempt
            assertThrows(StripeException.class, () -> orderService.initiateCheckout(request, testUser.getId()));

            // Assert - Order exists in PENDING
            List<Order> pendingOrders = orderRepository.findByStatus(OrderStatus.PROCESSING);
            assertEquals(1, pendingOrders.size());
            Order firstAttemptOrder = pendingOrders.get(0);

            // Act - Retry checkout (within 5 minutes)
            PaymentIntent successIntent = createMockPaymentIntent("pi_retry_1", "requires_payment_method");
            when(stripePaymentService.createPaymentIntent(any())).thenReturn(successIntent);

            CheckoutResponse retryResponse = orderService.initiateCheckout(request, testUser.getId());

            // Assert - Should reuse the existing order
            assertNotNull(retryResponse);
            Order retryOrder = orderRepository.findByPaymentIntentId("pi_retry_1").get();
            assertEquals(firstAttemptOrder.getId(), retryOrder.getId()); // Same order ID
            assertEquals(OrderStatus.PROCESSING, retryOrder.getStatus());
            assertEquals("pi_retry_1", retryOrder.getPaymentIntentId());
        }

        @Test
        @DisplayName("Stripe rate limit failure should log error but preserve order for retry")
        void testInitiateCheckout_RateLimitExceeded() throws StripeException {
            // Arrange
            CheckoutRequest request = createCheckoutRequest(TEST_EMAIL, true);
            InvalidRequestException rateLimitError = new InvalidRequestException(
                    "Rate limit: Too many requests", "rate_limit", null, null, null, null);
            when(stripePaymentService.createPaymentIntent(any())).thenThrow(rateLimitError);

            // Act
            assertThrows(StripeException.class, () -> orderService.initiateCheckout(request, testUser.getId()));

            // Assert - Order persists
            List<Order> processingOrders = orderRepository.findByStatus(OrderStatus.PROCESSING);
            assertTrue(processingOrders.size() > 0, "Order should persist after rate limit failure");
        }
    }

    @Nested
    @DisplayName("Payment Failure Scenarios")
    class PaymentFailureScenarios {

        @Test
        @DisplayName("Declined payment should move order to FAILED status")
        void testPaymentDeclined_OrderFailed() throws StripeException {
            // Arrange - Setup checkout
            CheckoutRequest request = createCheckoutRequest(TEST_EMAIL, true);
            PaymentIntent mockPaymentIntent = createMockPaymentIntent("pi_decline_1", "requires_payment_method");
            when(stripePaymentService.createPaymentIntent(any())).thenReturn(mockPaymentIntent);

            orderService.initiateCheckout(request, testUser.getId());

            // Act - Payment fails via webhook
            orderService.handlePaymentWebhook("pi_decline_1", "payment_failed",
                    "Your card was declined. Please try another card.");

            // Assert - Order moved to FAILED
            Order order = orderRepository.findByPaymentIntentId("pi_decline_1").get();
            assertEquals(OrderStatus.FAILED, order.getStatus());
            assertEquals("Your card was declined. Please try another card.",
                    order.getPaymentFailureMessage());

            // Stock reservation should be released
            verify(reservationService, times(1)).releaseReservation(any());
        }

        @Test
        @DisplayName("Insufficient funds error should provide user-friendly message")
        void testPaymentDeclined_InsufficientFunds() throws StripeException {
            // Arrange - Setup checkout
            CheckoutRequest request = createCheckoutRequest(TEST_EMAIL, true);
            PaymentIntent mockPaymentIntent = createMockPaymentIntent("pi_insufficient_1", "requires_payment_method");
            when(stripePaymentService.createPaymentIntent(any())).thenReturn(mockPaymentIntent);

            orderService.initiateCheckout(request, testUser.getId());

            // Act - Payment fails with insufficient funds
            String friendlyMessage = "Your card has insufficient funds. Please use a different card or payment method.";
            orderService.handlePaymentWebhook("pi_insufficient_1", "payment_failed", friendlyMessage);

            // Assert
            Order order = orderRepository.findByPaymentIntentId("pi_insufficient_1").get();
            assertEquals(OrderStatus.FAILED, order.getStatus());
            assertEquals(friendlyMessage, order.getPaymentFailureMessage());
        }

        @Test
        @DisplayName("User should be able to create new order after payment decline")
        void testRetryCheckout_AfterPaymentDecline() throws StripeException {
            // Arrange - First payment declines
            CheckoutRequest request = createCheckoutRequest(TEST_EMAIL, true);
            PaymentIntent firstIntent = createMockPaymentIntent("pi_decline_retry_1", "requires_payment_method");
            when(stripePaymentService.createPaymentIntent(any())).thenReturn(firstIntent);

            orderService.initiateCheckout(request, testUser.getId());
            orderService.handlePaymentWebhook("pi_decline_retry_1", "payment_failed");

            // Assert - First order is FAILED
            Order failedOrder = orderRepository.findByPaymentIntentId("pi_decline_retry_1").get();
            assertEquals(OrderStatus.FAILED, failedOrder.getStatus());

            // Act - Retry with new payment (new cart or retry same checkout)
            testCart = cartRepository.save(testCart); // Reset cart
            PaymentIntent secondIntent = createMockPaymentIntent("pi_decline_retry_2", "requires_payment_method");
            when(stripePaymentService.createPaymentIntent(any())).thenReturn(secondIntent);

            CheckoutResponse retryResponse = orderService.initiateCheckout(request, testUser.getId());

            // Assert - New order created with new payment intent
            assertNotNull(retryResponse);
            Order newOrder = orderRepository.findByPaymentIntentId("pi_decline_retry_2").get();
            assertEquals(OrderStatus.PROCESSING, newOrder.getStatus());
            assertNotEquals(failedOrder.getId(), newOrder.getId()); // Different order
        }
    }

    @Nested
    @DisplayName("Order History and Status Tracking")
    class OrderHistoryAndStatusTracking {

        @Test
        @DisplayName("Authenticated user should see orders with all statuses")
        void testUserOrderHistory_AllStatuses() throws StripeException {
            // Arrange - Create multiple orders with different statuses

            // 1. PENDING order
            CheckoutRequest pending_request = createCheckoutRequest(TEST_EMAIL, true);
            PaymentIntent pending_intent = createMockPaymentIntent("pi_pending", "requires_payment_method");
            when(stripePaymentService.createPaymentIntent(any())).thenReturn(pending_intent);
            orderService.initiateCheckout(pending_request, testUser.getId());

            // 2. PAID order
            resetCartForNextOrder();
            CheckoutRequest paid_request = createCheckoutRequest(TEST_EMAIL, true);
            PaymentIntent paid_intent = createMockPaymentIntent("pi_paid", "requires_payment_method");
            when(stripePaymentService.createPaymentIntent(any())).thenReturn(paid_intent);
            orderService.initiateCheckout(paid_request, testUser.getId());

            PaymentIntent paid_succeeded = createMockPaymentIntent("pi_paid", "succeeded");
            when(stripePaymentService.retrievePaymentIntent("pi_paid")).thenReturn(paid_succeeded);
            when(stripePaymentService.isPaymentSuccessful(paid_succeeded)).thenReturn(true);
            orderService.confirmPayment("pi_paid");
            orderService.handlePaymentWebhook("pi_paid", "succeeded");

            // 3. FAILED order
            resetCartForNextOrder();
            CheckoutRequest failed_request = createCheckoutRequest(TEST_EMAIL, true);
            PaymentIntent failed_intent = createMockPaymentIntent("pi_failed", "requires_payment_method");
            when(stripePaymentService.createPaymentIntent(any())).thenReturn(failed_intent);
            orderService.initiateCheckout(failed_request, testUser.getId());
            orderService.handlePaymentWebhook("pi_failed", "payment_failed");

            // Act - Get user's order history
            var userOrders = orderService.getUserOrders(testUser.getId());

            // Assert
            assertEquals(3, userOrders.size());

            var statusCounts = userOrders.stream()
                    .collect(java.util.stream.Collectors.groupingBy(
                            dto -> dto.status(),
                            java.util.stream.Collectors.counting()));

            assertEquals(1, statusCounts.get(OrderStatus.PROCESSING),
                    "Should have 1 PENDING order");
            assertEquals(1, statusCounts.get(OrderStatus.PAID),
                    "Should have 1 PAID order");
            assertEquals(1, statusCounts.get(OrderStatus.FAILED),
                    "Should have 1 FAILED order");
        }

        @Test
        @DisplayName("Order history should be ordered by creation time descending")
        void testUserOrderHistory_OrderedByCreationTime() throws StripeException {
            // Arrange - Create multiple orders with slight delays
            for (int i = 0; i < 3; i++) {
                CheckoutRequest request = createCheckoutRequest(TEST_EMAIL, true);
                PaymentIntent intent = createMockPaymentIntent("pi_order_" + i, "requires_payment_method");
                when(stripePaymentService.createPaymentIntent(any())).thenReturn(intent);
                orderService.initiateCheckout(request, testUser.getId());

                if (i < 2) {
                    resetCartForNextOrder();
                    try {
                        Thread.sleep(100); // Small delay for order creation time
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
            }

            // Act
            var userOrders = orderService.getUserOrders(testUser.getId());

            // Assert - Orders should be in descending order by creation time
            assertEquals(3, userOrders.size());
            for (int i = 0; i < userOrders.size() - 1; i++) {
                assertTrue(
                        userOrders.get(i).createdAt().isAfter(userOrders.get(i + 1).createdAt()) ||
                                userOrders.get(i).createdAt().equals(userOrders.get(i + 1).createdAt()),
                        "Orders should be ordered by creation time descending");
            }
        }

        @Test
        @DisplayName("Guest can retrieve their order by order number")
        void testGuestOrderRetrieval_ByOrderNumber() throws StripeException {
            // Arrange - Guest checkout
            CheckoutRequest request = createCheckoutRequest(GUEST_EMAIL, false);
            PaymentIntent intent = createMockPaymentIntent("pi_guest_order", "requires_payment_method");
            when(stripePaymentService.createPaymentIntent(any())).thenReturn(intent);

            orderService.initiateCheckout(request, null);

            // Act - Get order by number
            Order guestOrder = orderRepository.findByPaymentIntentId("pi_guest_order").get();
            String orderNumber = guestOrder.getOrderNumber();

            var orderDTO = orderService.getOrderByNumber(orderNumber);

            // Assert
            assertNotNull(orderDTO);
            assertEquals(orderNumber, orderDTO.orderNumber());
            assertEquals(GUEST_EMAIL, orderDTO.customerEmail());
        }
    }

    @Nested
    @DisplayName("Edge Cases and Error Handling")
    class EdgeCasesAndErrorHandling {

        @Test
        @DisplayName("Empty cart checkout should fail")
        void testCheckout_EmptyCart_Fails() {
            // Arrange - Empty cart
            testCart.clear();
            cartRepository.save(testCart);

            CheckoutRequest request = createCheckoutRequest(TEST_EMAIL, true);
            request.setCartId(testCart.getId());

            // Act & Assert
            RuntimeException thrown = assertThrows(RuntimeException.class,
                    () -> orderService.initiateCheckout(request, testUser.getId()));
            assertTrue(thrown.getMessage().contains("empty cart"));
        }

        @Test
        @DisplayName("Insufficient stock should fail at checkout")
        void testCheckout_InsufficientStock_Fails() {
            // Arrange
            testProduct.setQuantity(0); // No stock
            productRepository.save(testProduct);

            CheckoutRequest request = createCheckoutRequest(TEST_EMAIL, true);

            // Act & Assert
            RuntimeException thrown = assertThrows(RuntimeException.class,
                    () -> orderService.initiateCheckout(request, testUser.getId()));
            assertTrue(thrown.getMessage().toLowerCase().contains("stock"));
        }

        @Test
        @DisplayName("Duplicate checkout attempts within 5 minutes should return existing order")
        void testDuplicateCheckout_ReusesOrder() throws StripeException {
            // Arrange
            CheckoutRequest request = createCheckoutRequest(TEST_EMAIL, true);
            PaymentIntent intent = createMockPaymentIntent("pi_dup", "requires_payment_method");
            when(stripePaymentService.createPaymentIntent(any())).thenReturn(intent);

            // Act - First checkout
            CheckoutResponse response1 = orderService.initiateCheckout(request, testUser.getId());
            String orderNumber1 = response1.order().orderNumber();

            // Act - Second checkout immediately after (duplicate attempt)
            CheckoutResponse response2 = orderService.initiateCheckout(request, testUser.getId());

            // Assert - Should reuse existing order
            assertEquals(orderNumber1, response2.order().orderNumber());
        }
    }

    // ====== Helper Methods ======

    private CheckoutRequest createCheckoutRequest(String email, boolean sameAsShipping) {
        CheckoutRequest request = new CheckoutRequest();
        request.setCartId(testCart.getId());
        request.setGuestEmail(email);
        request.setShippingAddress(shippingAddress);
        request.setBillingAddress(sameAsShipping ? shippingAddress
                : new ShippingAddress("Jane", "Doe", "456 Side St", "",
                        "Springfield", "IL", "62702", "USA", "+1987654321"));
        request.setSameAsShipping(sameAsShipping);
        request.setCustomerNotes("Please leave at door");
        return request;
    }

    private PaymentIntent createMockPaymentIntent(String id, String status) {
        PaymentIntent intent = new PaymentIntent();
        intent.setId(id);
        intent.setStatus(status);
        intent.setClientSecret(id + "_secret_123");
        intent.setAmount(20000L); // $200.00
        intent.setCurrency("usd");
        return intent;
    }

    private void resetCartForNextOrder() {
        Cart newCart = new Cart();
        newCart.setUser(testUser);
        CartItem cartItem = new CartItem();
        cartItem.setProduct(testProduct);
        cartItem.setQuantity(2);
        cartItem.setCart(newCart);
        newCart.addItem(cartItem);
        testCart = cartRepository.save(newCart);
    }
}
