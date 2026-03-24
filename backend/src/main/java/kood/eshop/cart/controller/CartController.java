package kood.eshop.cart.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import kood.eshop.cart.dto.AddToCartRequest;
import kood.eshop.cart.dto.CartDTO;
import kood.eshop.cart.service.CartService;
import kood.security.auth.entity.UserInfo;
import java.util.UUID;

/**
 * Cart Controller - REST API for shopping cart operations
 * 
 * Supports both guest and authenticated users:
 * - Guest: Uses session ID stored in cookie
 * - Authenticated: Uses customer ID from JWT token
 */
@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;

    private static final String CART_SESSION_COOKIE = "cart_session";
    private static final int COOKIE_MAX_AGE = 60 * 60 * 24 * 30; // 30 days

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public ResponseEntity<CartDTO> getCart(
            @CookieValue(name = CART_SESSION_COOKIE, required = false) String sessionId,
            HttpServletResponse response,
            @AuthenticationPrincipal UserInfo user) {
        if (user != null) {
            CartDTO cart = cartService.getOrCreateUserCart(user.getId());
            return ResponseEntity.ok(cart);
        } else {
            String effectiveSessionId = ensureSessionId(sessionId, response);
            CartDTO cart = cartService.getOrCreateGuestCart(effectiveSessionId);
            return ResponseEntity.ok(cart);
        }
    }

    @PostMapping("/items")
    public ResponseEntity<CartDTO> addToCart(
            @Valid @RequestBody AddToCartRequest request,
            @CookieValue(name = CART_SESSION_COOKIE, required = false) String sessionId,
            HttpServletResponse response,
            @AuthenticationPrincipal UserInfo user) {
        try {
            if (request == null) {
                System.err.println("[CartController.addToCart] ERROR: Request body is null");
                return ResponseEntity.badRequest().body(null);
            }

            if (request.getProductId() == null) {
                System.err.println("[CartController.addToCart] ERROR: productId is null");
                return ResponseEntity.badRequest().body(null);
            }

            if (request.getQuantity() < 1) {
                System.err
                        .println("[CartController.addToCart] ERROR: quantity is less than 1: " + request.getQuantity());
                return ResponseEntity.badRequest().body(null);
            }

            if (user != null) {
                CartDTO cart = cartService.addToUserCart(user.getId(), request);
                return ResponseEntity.ok(cart);
            } else {
                String effectiveSessionId = ensureSessionId(sessionId, response);
                CartDTO cart = cartService.addToGuestCart(effectiveSessionId, request);
                return ResponseEntity.ok(cart);
            }
        } catch (RuntimeException e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().body(null);
        }
    }

    /**
     * Update item quantity
     */
    @PatchMapping("/items/{itemId}")
    public ResponseEntity<CartDTO> updateItemQuantity(
            @PathVariable Long itemId,
            @RequestParam int quantity,
            @CookieValue(name = CART_SESSION_COOKIE, required = false) String sessionId,
            @AuthenticationPrincipal UserInfo user) {
        try {
            CartDTO cart;
            if (user != null) {
                CartDTO userCart = cartService.getOrCreateUserCart(user.getId());
                cart = cartService.updateItemQuantity(userCart.getId(), itemId, quantity);
            } else if (sessionId != null) {
                CartDTO guestCart = cartService.getOrCreateGuestCart(sessionId);
                cart = cartService.updateItemQuantity(guestCart.getId(), itemId, quantity);
            } else {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
            }
            return ResponseEntity.ok(cart);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Remove item from cart
     */
    @DeleteMapping("/items/{itemId}")
    public ResponseEntity<CartDTO> removeItem(
            @PathVariable Long itemId,
            @CookieValue(name = CART_SESSION_COOKIE, required = false) String sessionId,
            @AuthenticationPrincipal UserInfo user) {
        try {
            CartDTO cart;
            if (user != null) {
                CartDTO userCart = cartService.getOrCreateUserCart(user.getId());
                cart = cartService.removeItem(userCart.getId(), itemId);
            } else if (sessionId != null) {
                CartDTO guestCart = cartService.getOrCreateGuestCart(sessionId);
                cart = cartService.removeItem(guestCart.getId(), itemId);
            } else {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
            }
            return ResponseEntity.ok(cart);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Clear cart
     */
    @DeleteMapping
    public ResponseEntity<CartDTO> clearCart(
            @CookieValue(name = CART_SESSION_COOKIE, required = false) String sessionId,
            @AuthenticationPrincipal UserInfo user) {
        try {
            CartDTO cart;
            if (user != null) {
                CartDTO userCart = cartService.getOrCreateUserCart(user.getId());
                cart = cartService.clearCart(userCart.getId());
            } else if (sessionId != null) {
                CartDTO guestCart = cartService.getOrCreateGuestCart(sessionId);
                cart = cartService.clearCart(guestCart.getId());
            } else {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
            }
            return ResponseEntity.ok(cart);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @PostMapping("/merge")
    public ResponseEntity<CartDTO> mergeCart(
            @CookieValue(name = CART_SESSION_COOKIE, required = false) String sessionId,
            HttpServletResponse response,
            @AuthenticationPrincipal UserInfo user) {

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        // Check if authentication is set and principal is UserInfo
        if (auth == null || !(auth.getPrincipal() instanceof UserInfo)) {
        }
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        if (sessionId == null) {
            CartDTO cart = cartService.getOrCreateUserCart(user.getId());
            return ResponseEntity.ok(cart);
        }
        CartDTO cart = cartService.mergeGuestCartToUser(sessionId, user.getId());
        Cookie cookie = new Cookie(CART_SESSION_COOKIE, "");
        cookie.setMaxAge(0);
        cookie.setPath("/");
        response.addCookie(cookie);
        return ResponseEntity.ok(cart);
    }

    /**
     * Ensure session ID exists, create new one if not
     */
    private String ensureSessionId(String sessionId, HttpServletResponse response) {
        if (sessionId != null && !sessionId.isEmpty()) {
            return sessionId;
        }

        String newSessionId = UUID.randomUUID().toString();
        Cookie cookie = new Cookie(CART_SESSION_COOKIE, newSessionId);
        cookie.setMaxAge(COOKIE_MAX_AGE);
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        response.addCookie(cookie);

        return newSessionId;
    }
}
