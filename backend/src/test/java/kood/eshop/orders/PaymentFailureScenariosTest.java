package kood.eshop.orders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.stripe.exception.StripeException;

import kood.eshop.messaging.dto.OrderEvent;
import kood.eshop.messaging.service.OrderEventProducer;
import kood.eshop.orders.entity.Order;
import kood.eshop.orders.entity.OrderStatus;
import kood.eshop.orders.service.OrderService;
import kood.eshop.orders.service.ReservationService;
import kood.eshop.orders.repository.OrderRepository;
import kood.eshop.cart.repository.CartRepository;
import kood.eshop.product.repository.ProductRepository;
import kood.security.auth.repository.UserRepository;
import kood.eshop.payment.service.StripePaymentService;

import java.util.Optional;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.context.ApplicationContext;

@ExtendWith(MockitoExtension.class)
public class PaymentFailureScenariosTest {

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

    @Captor
    ArgumentCaptor<OrderEvent> eventCaptor;

    private OrderService orderService;

    @BeforeEach
    public void setup() {
        orderService = new OrderService(orderRepository, cartRepository, productRepository,
                userRepository, stripePaymentService, Optional.of(orderEventProducer), reservationService,
                taskScheduler, applicationContext);
    }

    @Test
    public void handlePaymentFailed_releasesReservationAndPublishesFailedEvent() throws StripeException {
        Order order = new Order();
        order.setOrderNumber("TST-123");
        order.setPaymentIntentId("pi_test_failed");
        order.updateStatus(OrderStatus.PROCESSING);
        order.setTotalAmount(BigDecimal.valueOf(10));

        when(orderRepository.findByPaymentIntentId("pi_test_failed")).thenReturn(Optional.of(order));

        // Simulate Stripe sending a payment_failed webhook with a friendly message
        orderService.handlePaymentWebhook("pi_test_failed", "payment_failed", "insufficient_funds");

        // Reservation should be released
        verify(reservationService, times(1)).releaseReservation(order);

        // Order status should be updated to FAILED and saved
        verify(orderRepository, times(1)).save(order);
        assert (order.getStatus() == OrderStatus.FAILED);

        // A status change event should be published
        verify(orderEventProducer, times(1)).publishStatusChange(eventCaptor.capture());
        OrderEvent published = eventCaptor.getValue();
        assert (published.status().equals("FAILED"));
    }

    @Test
    public void handlePaymentSucceeded_confirmsReservationAndPublishesPaymentEvent() throws StripeException {
        Order order = new Order();
        order.setOrderNumber("TST-456");
        order.setPaymentIntentId("pi_test_succeeded");
        order.updateStatus(OrderStatus.PROCESSING);
        order.setTotalAmount(BigDecimal.valueOf(25));

        when(orderRepository.findByPaymentIntentId("pi_test_succeeded")).thenReturn(Optional.of(order));

        // Simulate Stripe succeeded webhook
        orderService.handlePaymentWebhook("pi_test_succeeded", "succeeded", null);

        // Reservation should be confirmed (deducted)
        verify(reservationService, times(1)).confirmReservation(order);

        // Order status should be updated to PAID and saved
        verify(orderRepository, times(1)).save(order);
        assert (order.getStatus() == OrderStatus.PAID);

        // A payment received event should be published
        verify(orderEventProducer, times(1)).publishPaymentReceived(any(OrderEvent.class));
    }
}
