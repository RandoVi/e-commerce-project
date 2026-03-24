package kood.eshop.cart.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.List;

import kood.eshop.cart.dto.AddToCartRequest;
import kood.eshop.cart.entity.Cart;
import kood.eshop.cart.entity.CartItem;
import kood.eshop.cart.repository.CartRepository;
import kood.eshop.product.entity.Product;
import kood.eshop.product.entity.ProductCategory;
import kood.eshop.product.repository.ProductCategoryRepository;
import kood.eshop.product.repository.ProductRepository;
import kood.eshop.review.repository.ReviewRepository;
import kood.security.auth.entity.UserInfo;
import kood.security.auth.repository.UserRepository;
import kood.security.util.enums.AuthType;

@SuppressWarnings("null")
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
public class CartControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private ProductCategoryRepository categoryRepository;

	@Autowired
	private CartRepository cartRepository;

	@Autowired
	private ReviewRepository reviewRepository;

	private AddToCartRequest addToCartRequest;
	private UserInfo testUser;
	private Product testProduct;
	private CartItem testCartItem;
	private Cart testCart;

	@BeforeEach
	@Transactional
	void setUp() {
		// Clean up data - delete in proper order to avoid FK violations
		reviewRepository.deleteAll();
		cartRepository.deleteAll();
		productRepository.deleteAll();
		categoryRepository.deleteAll();
		userRepository.deleteAll();

		// Create test user with all required fields
		testUser = new UserInfo();
		testUser.setEmail("test@example.com");
		testUser.setEmailHash("hash_test_at_example_dot_com");
		testUser.setName("Test User");
		testUser.setPassword("password");
		testUser.setAuthType(AuthType.PASSWORD);
		testUser.setRoles(List.of("ROLE_CUSTOMER"));
		testUser.setEnabled(true);
		testUser.setAccountNonExpired(true);
		testUser.setAccountNonLocked(true);
		testUser.setCredentialsNonExpired(true);
		testUser = userRepository.save(testUser);

		// Create test category and product
		ProductCategory testCategory = new ProductCategory();
		testCategory.setName("Test Category");
		testCategory.setSlug("test-category");
		testCategory = categoryRepository.save(testCategory);

		testProduct = new Product();
		testProduct.setName("Test Product");
		testProduct.setDescription("Test product for cart operations");
		testProduct.setPrice(new BigDecimal("99.99"));
		testProduct.setQuantity(100);
		testProduct.setRating(4.5);
		testProduct.setReviewCount(10);
		testProduct.setCategory(testCategory);
		testProduct = productRepository.save(testProduct);

		// Create test cart for the user

		testCart = new Cart(testUser);
		testCart = cartRepository.saveAndFlush(testCart);


		// Create and add a test cart item
		CartItem newItem = new CartItem(testProduct, 1);
		testCart.addItem(newItem);
		testCart = cartRepository.saveAndFlush(testCart);
		// Retrieve the persisted CartItem with ID
		testCartItem = testCart.getItems().get(0);

		// Setup test request
		addToCartRequest = new AddToCartRequest();
		addToCartRequest.setProductId(testProduct.getId());
		addToCartRequest.setQuantity(2);
	}

	@Test
	@DisplayName("Should get user cart successfully")
	void testGetCart_Success() throws Exception {
		UserInfo authenticatedUser = userRepository.findById(testUser.getId()).orElseThrow();
		mockMvc.perform(get("/api/cart")
				.contentType(MediaType.APPLICATION_JSON)
				.with(user(authenticatedUser)))
				.andExpect(status().isOk());
	}

	@Test
	@DisplayName("Should add item to cart")
	void testAddToCart_Success() throws Exception {
		UserInfo authenticatedUser = userRepository.findById(testUser.getId()).orElseThrow();
		mockMvc.perform(post("/api/cart/items")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(addToCartRequest))
				.with(user(authenticatedUser)))
				.andExpect(status().isOk());
	}

	@Test
	@DisplayName("Should reject null product ID")
	void testAddToCart_NullProductId() throws Exception {
		UserInfo authenticatedUser = userRepository.findById(testUser.getId()).orElseThrow();
		AddToCartRequest invalidRequest = new AddToCartRequest();
		invalidRequest.setProductId(null);
		invalidRequest.setQuantity(1);

		mockMvc.perform(post("/api/cart/items")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(invalidRequest))
				.with(user(authenticatedUser)))
				.andExpect(status().isBadRequest());
	}

	@Test
	@DisplayName("Should reject zero quantity")
	void testAddToCart_ZeroQuantity() throws Exception {
		UserInfo authenticatedUser = userRepository.findById(testUser.getId()).orElseThrow();
		AddToCartRequest invalidRequest = new AddToCartRequest();
		invalidRequest.setProductId(1L);
		invalidRequest.setQuantity(0);

		mockMvc.perform(post("/api/cart/items")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(invalidRequest))
				.with(user(authenticatedUser)))
				.andExpect(status().isBadRequest());
	}

	@Test
	@DisplayName("Should handle update item quantity endpoint")
	void testUpdateItemQuantity_Success() throws Exception {
		// Retrieve the persisted test user from the database to ensure it's attached to
		// session
		UserInfo authenticatedUser = userRepository.findById(testUser.getId()).orElseThrow();

		mockMvc.perform(patch("/api/cart/items/{itemId}", testCartItem.getId())
				.param("quantity", "5")
				.contentType(MediaType.APPLICATION_JSON)
				.with(user(authenticatedUser)))
				.andExpect(status().isOk());
	}

	@Test
	@DisplayName("Should handle remove item from cart endpoint")
	void testRemoveItem_Success() throws Exception {
		// Retrieve the persisted test user from the database to ensure it's attached to
		// session
		UserInfo authenticatedUser = userRepository.findById(testUser.getId()).orElseThrow();

		mockMvc.perform(delete("/api/cart/items/{itemId}", testCartItem.getId())
				.contentType(MediaType.APPLICATION_JSON)
				.with(user(authenticatedUser)))
				.andExpect(status().isOk());
	}

	@Test
	@DisplayName("Should handle clear cart endpoint")
	void testClearCart_Success() throws Exception {
		// Retrieve the persisted test user from the database to ensure it's attached to
		// session
		UserInfo authenticatedUser = userRepository.findById(testUser.getId()).orElseThrow();

		mockMvc.perform(delete("/api/cart")
				.contentType(MediaType.APPLICATION_JSON)
				.with(user(authenticatedUser)))
				.andExpect(status().isOk());
	}

	@Test
	@DisplayName("Should handle multiple item additions")
	void testAddMultipleItems() throws Exception {
		UserInfo authenticatedUser = userRepository.findById(testUser.getId()).orElseThrow();
		// Add first item
		mockMvc.perform(post("/api/cart/items")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(addToCartRequest))
				.with(user(authenticatedUser)))
				.andExpect(status().isOk());

		// Add same item again
		mockMvc.perform(post("/api/cart/items")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(addToCartRequest))
				.with(user(authenticatedUser)))
				.andExpect(status().isOk());
	}
}
