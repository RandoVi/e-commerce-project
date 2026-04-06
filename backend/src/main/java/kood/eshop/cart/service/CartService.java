package kood.eshop.cart.service;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.Objects;

import org.springframework.stereotype.Service;

import jakarta.transaction.Transactional;
import kood.eshop.cart.dto.AddToCartRequest;
import kood.eshop.cart.dto.CartDTO;
import kood.eshop.cart.dto.CartItemDTO;
import kood.eshop.cart.entity.Cart;
import kood.eshop.cart.entity.CartItem;
import kood.eshop.cart.repository.CartItemRepository;
import kood.eshop.cart.repository.CartRepository;
import kood.security.auth.repository.UserRepository;
import kood.eshop.product.entity.Product;
import kood.eshop.product.entity.ProductImage;
import kood.eshop.product.repository.ProductRepository;
import kood.security.auth.entity.UserInfo;

/**
 * Cart Service - handles shopping cart operations for both guest and
 * authenticated users
 * 
 * ACID Compliance:
 * - All cart modifications are wrapped in @Transactional
 * - Optimistic locking prevents concurrent modification issues
 * - Stock validation before adding items
 */
@Service
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public CartService(CartRepository cartRepository, CartItemRepository cartItemRepository,
            ProductRepository productRepository, UserRepository userRepository) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    /**
     * Get or create cart for guest user (by session ID)
     */
    @Transactional
    public CartDTO getOrCreateGuestCart(String sessionId) {
        Cart cart = cartRepository.findBySessionIdWithItems(sessionId)
                .orElseGet(() -> {
                    Cart newCart = new Cart(sessionId);
                    return cartRepository.save(newCart);
                });
        return toDTO(cart);
    }

    /**
     * Get or create cart for authenticated user
     */
    @Transactional
    public CartDTO getOrCreateUserCart(Long userId) {
        Cart cart = cartRepository.findByUserIdWithItems(Objects.requireNonNull(userId))
                .orElseGet(() -> {
                    UserInfo user = userRepository.findById(userId)
                            .orElseThrow(() -> new RuntimeException("User not found"));
                    Cart newCart = new Cart(user);
                    return cartRepository.save(newCart);
                });
        return toDTO(cart);
    }

    /**
     * Add item to cart (guest)
     */
    @Transactional
    public CartDTO addToGuestCart(String sessionId, AddToCartRequest request) {
        Cart cart = cartRepository.findBySessionIdWithItems(sessionId)
                .orElseGet(() -> cartRepository.save(new Cart(sessionId)));
        return addItemToCart(cart, request);
    }

    /**
     * Add item to cart (authenticated user)
     */
    @Transactional
    public CartDTO addToUserCart(Long userId, AddToCartRequest request) {
        Cart cart = cartRepository.findByUserIdWithItems(Objects.requireNonNull(userId))
                .orElseGet(() -> {
                    UserInfo user = userRepository.findById(userId)
                            .orElseThrow(() -> new RuntimeException("User not found"));
                    return cartRepository.save(new Cart(user));
                });
        return addItemToCart(cart, request);
    }

    /**
     * Internal method to add item to cart with stock validation
     */
    private CartDTO addItemToCart(Cart cart, AddToCartRequest request) {
        Product product = productRepository.findById(Objects.requireNonNull(request.getProductId()))
                .orElseThrow(() -> new RuntimeException("Product not found: " + request.getProductId()));

        if (product.getQuantity() == null || product.getQuantity() <= 0) {
            throw new RuntimeException("Product is out of stock");
        }

        // Check stock availability
        if (product.getQuantity() < request.getQuantity()) {
            throw new RuntimeException("Insufficient stock. Available: " + product.getQuantity());
        }

        // Check if item already exists in cart
        Optional<CartItem> existingItem = cart.getItems().stream()
                .filter(item -> item.getProduct().getId().equals(request.getProductId()))
                .findFirst();

        if (existingItem.isPresent()) {
            // Update quantity
            CartItem item = existingItem.get();
            int newQuantity = item.getQuantity() + request.getQuantity();
            if (newQuantity > product.getQuantity()) {
                throw new RuntimeException("Cannot add more. Max available: " + product.getQuantity());
            }
            item.setQuantity(newQuantity);
        } else {
            // Add new item
            CartItem newItem = new CartItem(product, request.getQuantity());
            cart.addItem(newItem);
        }

        Cart savedCart = cartRepository.save(cart);
        return toDTO(savedCart);
    }

    /**
     * Update item quantity in cart
     */
    @Transactional
    public CartDTO updateItemQuantity(Long cartId, Long itemId, int quantity) {
        Cart cart = cartRepository.findByIdWithItems(cartId)
                .orElseThrow(() -> new RuntimeException("Cart not found"));

        CartItem item = cart.getItems().stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Item not found in cart"));

        if (quantity <= 0) {
            cart.removeItem(item);
            cartItemRepository.delete(Objects.requireNonNull(item));
        } else {
            // Validate stock
            if (quantity > item.getProduct().getQuantity()) {
                throw new RuntimeException("Insufficient stock. Available: " + item.getProduct().getQuantity());
            }
            item.setQuantity(quantity);
        }

        Cart savedCart = cartRepository.save(cart);
        return toDTO(savedCart);
    }

    /**
     * Remove item from cart
     */
    @Transactional
    public CartDTO removeItem(Long cartId, Long itemId) {
        Cart cart = cartRepository.findByIdWithItems(cartId)
                .orElseThrow(() -> new RuntimeException("Cart not found"));

        CartItem item = cart.getItems().stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Item not found in cart"));

        cart.removeItem(item);
        cartItemRepository.delete(Objects.requireNonNull(item));

        Cart savedCart = cartRepository.save(Objects.requireNonNull(cart));
        return toDTO(savedCart);
    }

    /**
     * Clear all items from cart
     */
    @Transactional
    public CartDTO clearCart(Long cartId) {
        Cart cart = cartRepository.findByIdWithItems(cartId)
                .orElseThrow(() -> new RuntimeException("Cart not found"));

        cart.clear();
        Cart savedCart = cartRepository.save(Objects.requireNonNull(cart));
        return toDTO(savedCart);
    }

    /**
     * Merge guest cart into user cart after login
     */
    @Transactional
    public CartDTO mergeGuestCartToUser(String sessionId, Long userId) {
        Optional<Cart> guestCartOpt = cartRepository.findBySessionIdWithItems(sessionId);
        if (guestCartOpt.isEmpty() || guestCartOpt.get().isEmpty()) {
            return getOrCreateUserCart(userId);
        }
        Cart guestCart = guestCartOpt.get();
        Cart userCart = cartRepository.findByUserIdWithItems(userId)
                .orElseGet(() -> {
                    UserInfo user = userRepository.findById(Objects.requireNonNull(userId))
                            .orElseThrow(() -> new RuntimeException("User not found"));
                    return cartRepository.save(new Cart(user));
                });

        for (CartItem guestItem : guestCart.getItems()) {
            Optional<CartItem> existingItem = userCart.getItems().stream()
                    .filter(item -> item.getProduct().getId().equals(guestItem.getProduct().getId()))
                    .findFirst();
            if (existingItem.isPresent()) {
                CartItem userItem = existingItem.get();
                int newQuantity = Math.min(
                        userItem.getQuantity() + guestItem.getQuantity(),
                        guestItem.getProduct().getQuantity());
                userItem.setQuantity(newQuantity);
            } else {
                CartItem newItem = new CartItem(guestItem.getProduct(), guestItem.getQuantity());
                userCart.addItem(newItem);
            }
        }

        cartRepository.delete(guestCart);
        Cart savedCart = cartRepository.save(Objects.requireNonNull(userCart));
        return toDTO(savedCart);
    }

    /**
     * Get cart by ID
     */
    public Optional<CartDTO> getCartById(Long cartId) {
        return cartRepository.findByIdWithItems(cartId).map(this::toDTO);
    }

    /**
     * Convert Cart entity to DTO
     */
    private CartDTO toDTO(Cart cart) {
        List<CartItemDTO> itemDTOs = cart.getItems().stream()
                .map(this::toItemDTO)
                .collect(Collectors.toList());

        return new CartDTO(
                cart.getId(),
                itemDTOs,
                cart.getSubtotal(),
                cart.getTotalItems(),
                cart.isEmpty());
    }

    /**
     * Convert CartItem entity to DTO
     */
    private CartItemDTO toItemDTO(CartItem item) {
        Product product = item.getProduct();
        String imageUrl = product.getImages().stream()
                .filter(ProductImage::getIsPrimary)
                .findFirst()
                .map(ProductImage::getImageUrl)
                .orElse(product.getImages().isEmpty() ? null : product.getImages().get(0).getImageUrl());

        return new CartItemDTO(
                item.getId(),
                product.getId(),
                product.getName(),
                imageUrl,
                item.getQuantity(),
                item.getUnitPrice(),
                item.getLineTotal(),
                product.getQuantity() > 0,
                product.getQuantity());
    }
}
