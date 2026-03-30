package kood.eshop.orders.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.context.ApplicationContext;

import kood.eshop.orders.entity.Order;
import kood.eshop.orders.entity.OrderStatus;
import kood.eshop.orders.repository.OrderRepository;
import kood.eshop.cart.repository.CartRepository;
import kood.eshop.product.repository.ProductRepository;
import kood.security.auth.repository.UserRepository;
import kood.eshop.payment.service.StripePaymentService;
import kood.eshop.messaging.service.OrderEventProducer;

@ExtendWith(MockitoExtension.class)
class OrderServicePaymentWebhookTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private CartRepository cartRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private StripePaymentService stripePaymentService;

    @Mock
    private OrderEventProducer orderEventProducer;

    @Mock
    private ReservationService reservationService;

    @Mock
    private TaskScheduler taskScheduler;

    @Mock
    private ApplicationContext applicationContext;

    private OrderService orderService;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(orderRepository, cartRepository, productRepository, userRepository,
                stripePaymentService, Optional.of(orderEventProducer), reservationService,
                taskScheduler, applicationContext);
    }

    @Test
    void handlePaymentWebhook_paymentFailed_releasesReservationAndSetsMessage() {
        String paymentIntentId = "pi_test_123";

        Order order = new Order();
        order.setPaymentIntentId(paymentIntentId);
        order.setOrderNumber("ORD-123");
        order.setPaymentFailureMessage(null);
        order.setReservationExpiryAt(java.time.Instant.now());

        when(orderRepository.findByPaymentIntentId(paymentIntentId)).thenReturn(Optional.of(order));

        orderService.handlePaymentWebhook(paymentIntentId, "payment_failed", "Card was declined");

        // Verify order updated
        assertEquals(OrderStatus.FAILED, order.getStatus());
        assertEquals("Card was declined", order.getPaymentFailureMessage());

        // Verify reservation released and order saved
        verify(reservationService, times(1)).releaseReservation(order);
        verify(orderRepository, times(1)).save(order);
    }
}
