package kood.eshop.orders.service;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import kood.eshop.orders.entity.Order;
import kood.eshop.orders.entity.OrderItem;
import kood.eshop.product.entity.Product;
import kood.eshop.product.repository.ProductRepository;

@SuppressWarnings("null")
@SpringBootTest
public class ReservationConcurrencyTest {

    @Autowired
    private ReservationService reservationService;

    @Autowired
    private ProductRepository productRepository;

    private Product product;

    @BeforeEach
    void setup() {
        product = new Product();
        product.setName("Concurrent Widget");
        product.setQuantity(5);
        product.setReservedQuantity(0);
        product.setPrice(BigDecimal.valueOf(10));
        product.setCreatedAt(Instant.now());
        product = productRepository.save(product);
    }

    @AfterEach
    void cleanup() {
        try {
            productRepository.deleteById(product.getId());
        } catch (Exception ex) {
            // Ignore referential integrity issues from seeded data; leave DB state intact
        }
    }

    @Test
    void concurrentReservations_doNotOversell() throws Exception {
        // Two orders each attempting to reserve 3 units (total 6 > available 5)
        Order o1 = new Order();
        OrderItem i1 = new OrderItem(product, 3);
        o1.addItem(i1);

        Order o2 = new Order();
        OrderItem i2 = new OrderItem(product, 3);
        o2.addItem(i2);

        CountDownLatch readyLatch = new CountDownLatch(2);
        CountDownLatch startLatch = new CountDownLatch(1);

        Callable<String> task1 = () -> {
            readyLatch.countDown();
            startLatch.await();
            try {
                reservationService.reserveStock(o1);
                return "OK";
            } catch (RuntimeException ex) {
                return "FAIL:" + ex.getMessage();
            }
        };

        Callable<String> task2 = () -> {
            readyLatch.countDown();
            startLatch.await();
            try {
                reservationService.reserveStock(o2);
                return "OK";
            } catch (RuntimeException ex) {
                return "FAIL:" + ex.getMessage();
            }
        };

        ExecutorService exe = Executors.newFixedThreadPool(2);
        Future<String> f1 = exe.submit(task1);
        Future<String> f2 = exe.submit(task2);

        // Wait until both tasks are ready
        readyLatch.await();
        // Start both at same time
        startLatch.countDown();

        String r1 = f1.get();
        String r2 = f2.get();

        List<String> results = Arrays.asList(r1, r2);

        // Exactly one should succeed, the other should fail due to insufficient stock
        long okCount = results.stream().filter(s -> s.equals("OK")).count();
        long failCount = results.stream().filter(s -> s.startsWith("FAIL")).count();

        assertEquals(1, okCount, "Exactly one reservation should succeed");
        assertEquals(1, failCount, "Exactly one reservation should fail");

        // Verify reserved quantity does not exceed available quantity
        Product refreshed = productRepository.findById(product.getId()).orElseThrow();
        assertTrue(refreshed.getReservedQuantity() <= refreshed.getQuantity());

        exe.shutdownNow();
    }
}
