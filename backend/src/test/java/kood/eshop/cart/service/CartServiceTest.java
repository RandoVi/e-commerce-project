package kood.eshop.cart.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import kood.eshop.cart.dto.AddToCartRequest;
import kood.eshop.cart.entity.Cart;
import kood.eshop.cart.entity.CartItem;
import kood.eshop.cart.repository.CartItemRepository;
import kood.eshop.cart.repository.CartRepository;
import kood.eshop.product.entity.Product;
import kood.eshop.product.repository.ProductRepository;
import kood.security.auth.entity.UserInfo;
import kood.security.auth.repository.UserRepository;

/**
 * Unit tests for CartService
 * Tests stock validation, cart operations, and guest/user cart management
 */
@SuppressWarnings("null")
@ExtendWith(MockitoExtension.class)
public class CartServiceTest {

	@Mock
	private CartRepository cartRepository;

	@Mock
	private CartItemRepository cartItemRepository;

	@Mock
	private ProductRepository productRepository;

	@Mock
	private UserRepository userRepository;

	@InjectMocks
	private CartService cartService;

	private Product testProduct;
	private UserInfo testUser;

	@BeforeEach
	void setUp() {
		testProduct = new Product();
		testProduct.setId(1L);
		testProduct.setName("Test Product");
		testProduct.setPrice(new BigDecimal("29.99"));
		testProduct.setQuantity(10);

		testUser = new UserInfo();
		testUser.setId(1L);
		testUser.setEmail("test@example.com");
		testProduct.setImages(new java.util.ArrayList<>());
	}

	@Test
	void testAddToCart_Success() {
		// Arrange
		Cart cart = new Cart(testUser);
		AddToCartRequest request = new AddToCartRequest();
		request.setProductId(1L);
		request.setQuantity(2);

		when(cartRepository.findByUserIdWithItems(1L)).thenReturn(Optional.of(cart));
		when(productRepository.findById(1L)).thenReturn(Optional.of(testProduct));
		when(cartRepository.save(any(Cart.class))).thenReturn(cart);

		// Act
		var result = cartService.addToUserCart(1L, request);

		// Assert
		assertNotNull(result);
		assertEquals(1, result.getItems().size());
		verify(cartRepository, times(1)).save(any(Cart.class));
	}

	@Test
	void testAddToCart_InsufficientStock() {
		// Arrange
		Cart cart = new Cart(testUser);
		AddToCartRequest request = new AddToCartRequest();
		request.setProductId(1L);
		request.setQuantity(20); // More than available

		when(cartRepository.findByUserIdWithItems(1L)).thenReturn(Optional.of(cart));
		when(productRepository.findById(1L)).thenReturn(Optional.of(testProduct));

		// Act & Assert
		Exception exception = assertThrows(RuntimeException.class, () -> {
			cartService.addToUserCart(1L, request);
		});

		assertTrue(exception.getMessage().contains("Insufficient stock"));
	}

	@Test
	void testGuestCart_Creation() {
		// Arrange
		String sessionId = "test-session-123";
		when(cartRepository.findBySessionIdWithItems(sessionId)).thenReturn(Optional.empty());
		when(cartRepository.save(any(Cart.class))).thenAnswer(i -> i.getArgument(0));

		// Act
		var result = cartService.getOrCreateGuestCart(sessionId);

		// Assert
		assertNotNull(result);
		verify(cartRepository, times(1)).save(any(Cart.class));
	}

	@Test
	void testUpdateItemQuantity_Remove() {
		// Arrange
		Cart cart = new Cart(testUser);
		CartItem item = new CartItem(testProduct, 2);
		item.setId(1L);
		cart.addItem(item);

		when(cartRepository.findByIdWithItems(1L)).thenReturn(Optional.of(cart));
		when(cartRepository.save(any(Cart.class))).thenReturn(cart);

		// Act
		var result = cartService.updateItemQuantity(1L, 1L, 0);

		// Assert
		assertTrue(result.getItems().isEmpty());
		verify(cartItemRepository, times(1)).delete(any(CartItem.class));
	}
}
