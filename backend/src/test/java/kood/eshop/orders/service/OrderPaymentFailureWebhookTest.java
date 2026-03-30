package kood.eshop.orders.service;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import kood.eshop.orders.entity.Order;
import kood.eshop.orders.entity.OrderItem;
import kood.eshop.orders.entity.OrderStatus;
import kood.eshop.product.entity.Product;
import kood.eshop.product.repository.ProductRepository;
import kood.eshop.orders.repository.OrderRepository;

@SuppressWarnings("null")
@SpringBootTest
public class OrderPaymentFailureWebhookTest {

    @Autowired
    private OrderService orderService;

    @Autowired
    private ReservationService reservationService;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderRepository orderRepository;

    private Product product;

    @BeforeEach
    void setup() {
        product = new Product();
        product.setName("Webhook Widget");
        product.setQuantity(10);
        product.setReservedQuantity(0);
        product.setPrice(BigDecimal.valueOf(5));
        product.setCreatedAt(Instant.now());
        product = productRepository.save(product);
    }

    @Test
    @Transactional
    void paymentFailed_releasesReservation_andStoresMessage() {
        // Create order and item
        Order order = new Order();
        order.setOrderNumber("WEBHOOK-1");
        order.setTotalAmount(BigDecimal.valueOf(15));
        order.setStatus(OrderStatus.PROCESSING);
        order.setPaymentIntentId("pi_test_webhook_1");

        OrderItem item = new OrderItem(product, 3);
        order.addItem(item);

        Order saved = orderRepository.save(order);

        // Reserve stock
        reservationService.reserveStock(saved);

        Product afterReserve = productRepository.findById(product.getId()).orElseThrow();
        assertEquals(3, afterReserve.getReservedQuantity());

        // Call webhook handler with friendly message
        String friendly = "Your card has insufficient funds.";
        orderService.handlePaymentWebhook(saved.getPaymentIntentId(), "payment_failed", friendly);

        Order reloaded = orderRepository.findById(saved.getId()).orElseThrow();
        assertEquals(OrderStatus.FAILED, reloaded.getStatus());
        assertEquals(friendly, reloaded.getPaymentFailureMessage());

        // Reservation should be released
        Product afterRelease = productRepository.findById(product.getId()).orElseThrow();
        assertTrue(afterRelease.getReservedQuantity() < 3 || afterRelease.getReservedQuantity() == 0);
    }
}
