package kood.eshop.test;

import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.stripe.exception.StripeException;

import kood.eshop.orders.dto.OrderDTO;
import kood.eshop.orders.service.OrderService;

/**
 * Test endpoints enabled only in the 'test' profile to help E2E scripts.
 */
@Profile("test")
@RestController
@RequestMapping("/__test")
public class TestController {

    private final OrderService orderService;

    public TestController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/orders/{id}/force-cancel")
    public ResponseEntity<?> forceCancel(@PathVariable Long id) {
        try {
            OrderDTO order = orderService.cancelOrder(id);
            return ResponseEntity.ok(order);
        } catch (StripeException e) {
            return ResponseEntity.badRequest().body(java.util.Map.of("error", "Refund failed: " + e.getMessage()));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(java.util.Map.of("error", e.getMessage()));
        }
    }
}
