package kood.eshop.review.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;

import java.math.BigDecimal;
import java.util.List;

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

import kood.eshop.orders.entity.Order;
import kood.eshop.orders.entity.OrderItem;
import kood.eshop.orders.entity.OrderStatus;
import kood.eshop.orders.repository.OrderRepository;
import kood.eshop.product.entity.Product;
import kood.eshop.product.entity.ProductCategory;
import kood.eshop.product.repository.ProductCategoryRepository;
import kood.eshop.product.repository.ProductRepository;
import kood.eshop.review.dto.CreateReviewRequest;
import kood.eshop.review.repository.ReviewRepository;
import kood.security.auth.entity.UserInfo;
import kood.security.auth.repository.UserRepository;
import kood.security.util.enums.AuthType;

@SuppressWarnings("null")
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
@DisplayName("Review Controller Tests")
public class ReviewControllerTest {

    @Autowired
    private OrderRepository orderRepository;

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
    private ReviewRepository reviewRepository;

    private UserInfo testUser;
    private Product testProduct;
    private ProductCategory testCategory;

    @BeforeEach
    @Transactional
    void setUp() {
        // Clean up
        reviewRepository.deleteAll();
        productRepository.deleteAll();
        categoryRepository.deleteAll();
        userRepository.deleteAll();

        // Create test user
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

        // Create test category
        testCategory = new ProductCategory();
        testCategory.setName("Test Category");
        testCategory.setSlug("test-category");
        testCategory = categoryRepository.save(testCategory);

        // Create test product
        testProduct = new Product();
        testProduct.setName("Test Product");
        testProduct.setDescription("Test product for reviews");
        testProduct.setPrice(new BigDecimal("99.99"));
        testProduct.setQuantity(100);
        testProduct.setCategory(testCategory);
        testProduct = productRepository.save(testProduct);

        // Insert delivered order for test user and product
        Order deliveredOrder = new Order();
        deliveredOrder.setUser(testUser);
        deliveredOrder.setStatus(OrderStatus.DELIVERED);
        deliveredOrder.setOrderNumber("TEST-ORDER-" + System.currentTimeMillis());
        // Create order item for the test product
        OrderItem orderItem = new OrderItem();
        orderItem.setOrder(deliveredOrder);
        orderItem.setProduct(testProduct);
        orderItem.setProductName(testProduct.getName());
        orderItem.setProductSku(testProduct.getSku());
        orderItem.setQuantity(1);
        orderItem.setUnitPrice(testProduct.getPrice());
        orderItem.setLineTotal(testProduct.getPrice());
        deliveredOrder.setItems(List.of(orderItem));
        orderRepository.saveAndFlush(deliveredOrder);
    }

    @Test
    @DisplayName("Should get product reviews without authentication")
    void testGetProductReviews_Success() throws Exception {
        mockMvc.perform(get("/api/reviews")
                .param("productId", testProduct.getId().toString())
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    @DisplayName("Should get reviews with pagination")
    void testGetProductReviews_WithPagination() throws Exception {
        mockMvc.perform(get("/api/reviews")
                .param("productId", testProduct.getId().toString())
                .param("page", "0")
                .param("size", "10")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pageable.pageSize").value(10));
    }

    @Test
    @DisplayName("Should get reviews sorted by creation date")
    void testGetProductReviews_SortedByDate() throws Exception {
        mockMvc.perform(get("/api/reviews")
                .param("productId", testProduct.getId().toString())
                .param("sort", "createdAt,desc")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Should return 401 when creating review without authentication")
    void testCreateReview_Unauthenticated() throws Exception {
        CreateReviewRequest request = new CreateReviewRequest();
        request.productId = testProduct.getId();
        request.rating = 5;
        request.comment = "Great product!";
        request.anonymous = false;

        mockMvc.perform(post("/api/reviews")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Should create review with authentication")
    void testCreateReview_Authenticated() throws Exception {
        UserInfo authenticatedUser = userRepository.findById(testUser.getId()).orElseThrow();

        CreateReviewRequest request = new CreateReviewRequest();
        request.productId = testProduct.getId();
        request.rating = 5;
        request.comment = "Great product!";
        request.anonymous = false;

        mockMvc.perform(post("/api/reviews")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
                .with(user(authenticatedUser)))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Should create anonymous review")
    void testCreateReview_Anonymous() throws Exception {
        UserInfo authenticatedUser = userRepository.findById(testUser.getId()).orElseThrow();

        CreateReviewRequest request = new CreateReviewRequest();
        request.productId = testProduct.getId();
        request.rating = 4;
        request.comment = "Good value for money";
        request.anonymous = true;

        mockMvc.perform(post("/api/reviews")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
                .with(user(authenticatedUser)))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Should reject review with invalid rating")
    void testCreateReview_InvalidRating() throws Exception {
        UserInfo authenticatedUser = userRepository.findById(testUser.getId()).orElseThrow();

        CreateReviewRequest request = new CreateReviewRequest();
        request.productId = testProduct.getId();
        request.rating = 10; // Invalid: should be 1-5
        request.comment = "Invalid rating";
        request.anonymous = false;

        mockMvc.perform(post("/api/reviews")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
                .with(user(authenticatedUser)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should vote review as helpful")
    void testVoteHelpful_Success() throws Exception {
        UserInfo authenticatedUser = userRepository.findById(testUser.getId()).orElseThrow();

        // First create a review
        CreateReviewRequest request = new CreateReviewRequest();
        request.productId = testProduct.getId();
        request.rating = 5;
        request.comment = "Great product!";
        request.anonymous = false;

        mockMvc.perform(post("/api/reviews")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
                .with(user(authenticatedUser)))
                .andExpect(status().isOk());

        // Get review ID
        long reviewId = reviewRepository.findAll().get(0).getId();

        // Vote helpful
        mockMvc.perform(post("/api/reviews/{reviewId}/vote/helpful", reviewId)
                .contentType(MediaType.APPLICATION_JSON)
                .with(user(authenticatedUser)))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Should return 401 when voting without authentication")
    void testVoteHelpful_Unauthenticated() throws Exception {
        mockMvc.perform(post("/api/reviews/1/vote/helpful")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Should vote review as unhelpful")
    void testVoteUnhelpful_Success() throws Exception {
        UserInfo authenticatedUser = userRepository.findById(testUser.getId()).orElseThrow();

        // First create a review
        CreateReviewRequest request = new CreateReviewRequest();
        request.productId = testProduct.getId();
        request.rating = 3;
        request.comment = "Average product";
        request.anonymous = false;

        mockMvc.perform(post("/api/reviews")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
                .with(user(authenticatedUser)))
                .andExpect(status().isOk());

        // Get review ID
        long reviewId = reviewRepository.findAll().get(0).getId();

        // Vote unhelpful
        mockMvc.perform(post("/api/reviews/{reviewId}/vote/unhelpful", reviewId)
                .contentType(MediaType.APPLICATION_JSON)
                .with(user(authenticatedUser)))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Should reject negative rating")
    void testCreateReview_NegativeRating() throws Exception {
        UserInfo authenticatedUser = userRepository.findById(testUser.getId()).orElseThrow();

        CreateReviewRequest request = new CreateReviewRequest();
        request.productId = testProduct.getId();
        request.rating = -1;
        request.comment = "Negative rating";
        request.anonymous = false;

        mockMvc.perform(post("/api/reviews")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
                .with(user(authenticatedUser)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should create review with empty comment")
    void testCreateReview_EmptyComment() throws Exception {
        UserInfo authenticatedUser = userRepository.findById(testUser.getId()).orElseThrow();

        CreateReviewRequest request = new CreateReviewRequest();
        request.productId = testProduct.getId();
        request.rating = 5;
        request.comment = "";
        request.anonymous = false;

        mockMvc.perform(post("/api/reviews")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
                .with(user(authenticatedUser)))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Should handle vote on non-existent review")
    void testVoteHelpful_NonExistentReview() throws Exception {
        UserInfo authenticatedUser = userRepository.findById(testUser.getId()).orElseThrow();

        mockMvc.perform(post("/api/reviews/99999/vote/helpful")
                .contentType(MediaType.APPLICATION_JSON)
                .with(user(authenticatedUser)))
                .andExpect(status().isBadRequest());
    }
}
