package kood.eshop.orders.controller;

import jakarta.validation.Valid;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.stripe.exception.StripeException;

import kood.eshop.orders.dto.CheckoutRequest;
import kood.eshop.orders.dto.OrderDTO;
import kood.eshop.orders.entity.OrderStatus;
import kood.eshop.orders.service.OrderService;
import kood.eshop.orders.dto.CheckoutResponse;
import kood.security.auth.entity.UserInfo;

/**
 * Order Controller - handles checkout and order management endpoints
 */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    /**
     * Initiate checkout - creates order and returns Stripe client secret
     * POST /api/orders/checkout
     */
    @PostMapping("/checkout")
    public ResponseEntity<?> initiateCheckout(
            @Valid @RequestBody CheckoutRequest request,
            @AuthenticationPrincipal UserInfo user) {
        try {
            Long userId = user != null ? user.getId() : null;
            CheckoutResponse response = orderService.initiateCheckout(request, userId);
            return ResponseEntity.ok(response);
        } catch (StripeException e) {
            return ResponseEntity.badRequest()
                    .body(new ErrorResponse("Payment initialization failed: " + e.getMessage()));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest()
                    .body(new ErrorResponse(e.getMessage()));
        }
    }

    /**
     * Confirm payment was successful
     * POST /api/orders/confirm-payment
     */
    @PostMapping("/confirm-payment")
    public ResponseEntity<?> confirmPayment(@RequestParam String paymentIntentId) {
        try {
            OrderDTO order = orderService.confirmPayment(paymentIntentId);
            return ResponseEntity.ok(order);
        } catch (StripeException e) {
            return ResponseEntity.badRequest()
                    .body(new ErrorResponse("Payment confirmation failed: " + e.getMessage()));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest()
                    .body(new ErrorResponse(e.getMessage()));
        }
    }

    /**
     * Get order by ID
     * GET /api/orders/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getOrder(
            @PathVariable Long id,
            @AuthenticationPrincipal UserInfo user) {
        try {
            OrderDTO order = orderService.getOrderById(id);
            return ResponseEntity.ok(order);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Get order by order number (for guest checkout)
     * GET /api/orders/number/{orderNumber}
     */
    @GetMapping("/number/{orderNumber}")
    public ResponseEntity<?> getOrderByNumber(@PathVariable String orderNumber) {
        try {
            OrderDTO order = orderService.getOrderByNumber(orderNumber);
            return ResponseEntity.ok(order);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Get current user's orders
     * GET /api/orders/my-orders
     */
    @GetMapping("/my-orders")
    public ResponseEntity<?> getMyOrders(@AuthenticationPrincipal UserInfo user) {
        if (user == null) {
            return ResponseEntity.status(401)
                    .body(new ErrorResponse("Authentication required"));
        }
        List<OrderDTO> orders = orderService.getUserOrders(user.getId());
        return ResponseEntity.ok(orders);
    }

    /**
     * Cancel order
     * POST /api/orders/{id}/cancel
     */
    @PostMapping("/{id}/cancel")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> cancelOrder(
            @PathVariable Long id,
            @AuthenticationPrincipal UserInfo user) {
        if (user == null) {
            return ResponseEntity.status(401)
                    .body(new ErrorResponse("Authentication required"));
        }
        try {
            OrderDTO order = orderService.cancelOrder(id);
            return ResponseEntity.ok(order);
        } catch (StripeException e) {
            return ResponseEntity.badRequest()
                    .body(new ErrorResponse("Refund failed: " + e.getMessage()));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest()
                    .body(new ErrorResponse(e.getMessage()));
        }
    }

    // Admin endpoints

    /**
     * Update order status (admin only)
     * PUT /api/orders/{id}/status
     */
    @PutMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','SALES','SUPPORT')")
    public ResponseEntity<?> updateOrderStatus(
            @PathVariable Long id,
            @RequestParam OrderStatus status) {
        try {
            OrderDTO order = orderService.updateOrderStatus(id, status);
            return ResponseEntity.ok(order);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest()
                    .body(new ErrorResponse(e.getMessage()));
        }
    }

    /**
     * Add tracking info (admin only)
     * PUT /api/orders/{id}/tracking
     */
    @PutMapping("/{id}/tracking")
    @PreAuthorize("hasAnyRole('ADMIN','SALES','SUPPORT')")
    public ResponseEntity<?> addTrackingInfo(
            @PathVariable Long id,
            @RequestParam String trackingNumber,
            @RequestParam String carrier) {
        try {
            OrderDTO order = orderService.addTrackingInfo(id, trackingNumber, carrier);
            return ResponseEntity.ok(order);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest()
                    .body(new ErrorResponse(e.getMessage()));
        }
    }

    record ErrorResponse(String error) {
    }

    /**
     * Check if current user has purchased a product (DELIVERED status)
     * GET /api/orders/has-purchased?productId=123
     */
    @GetMapping("/has-purchased")
    public ResponseEntity<?> hasPurchasedProduct(@AuthenticationPrincipal UserInfo user, @RequestParam Long productId) {
        if (user == null) {
            return ResponseEntity.status(401).body(new ErrorResponse("Authentication required"));
        }
        boolean hasPurchased = orderService.hasPurchasedProduct(user.getId(), productId);
        return ResponseEntity.ok().body(java.util.Collections.singletonMap("hasPurchased", hasPurchased));
    }

    /**
     * Get order details by paymentIntentId (for post-payment summary)
     * GET /api/orders/details?paymentIntentId=...
     */
    @GetMapping("/details")
    public ResponseEntity<?> getOrderDetailsByPaymentIntentId(@RequestParam String paymentIntentId) {
        System.out.println("[OrderController] Fetching order details for paymentIntentId: " + paymentIntentId);
        try {
            OrderDTO order = orderService.getOrderByPaymentIntentId(paymentIntentId);
            if (order != null) {
                System.out.println("[OrderController] Order found: " + order);
            } else {
                System.out.println("[OrderController] No order found for paymentIntentId: " + paymentIntentId);
            }
            return ResponseEntity.ok(order);
        } catch (RuntimeException e) {
            System.out.println("[OrderController] Exception while fetching order: " + e.getMessage());
            return ResponseEntity.notFound().build();
        }
    }
}
