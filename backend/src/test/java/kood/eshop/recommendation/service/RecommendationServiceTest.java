package kood.eshop.recommendation.service;

import kood.eshop.product.entity.Product;
import kood.eshop.product.repository.ProductRepository;
import kood.eshop.orders.repository.OrderRepository;
import kood.eshop.review.repository.ReviewRepository;
import kood.eshop.recommendation.dto.ProductRecommendationResponse;
import kood.eshop.recommendation.dto.RecommendationRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * RecommendationServiceTest
 */
@SpringBootTest
@ActiveProfiles("test")
@DisplayName("RecommendationService Tests")
class RecommendationServiceTest {

    @Autowired
    private RecommendationService recommendationService;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private ReviewRepository reviewRepository;

    @BeforeEach
    void setUp() {
        // Delete in dependency order to avoid foreign key constraints
        reviewRepository.deleteAll();
        orderRepository.deleteAll();
        productRepository.deleteAll();
    }

    @Test
    @DisplayName("Should return trending products when no cart items provided")
    void testGetRecommendationsWithEmptyCart() {
        createTestProducts();
        RecommendationRequest request = new RecommendationRequest(Arrays.asList(), 5);

        List<ProductRecommendationResponse> recommendations = recommendationService.getRecommendations(request);

        assertThat(recommendations).isNotEmpty();
    }

    @Test
    @DisplayName("Should return cart-based recommendations")
    void testGetCartBasedRecommendations() {
        createTestProducts();
        List<Product> allProducts = productRepository.findAll();
        Long cartProductId = allProducts.get(0).getId();

        RecommendationRequest request = new RecommendationRequest(
                Arrays.asList(cartProductId), 5);

        List<ProductRecommendationResponse> recommendations = recommendationService.getRecommendations(request);

        assertThat(recommendations).isNotEmpty();
        assertThat(recommendations).noneMatch(r -> r.getId().equals(cartProductId));
    }

    @Test
    @DisplayName("Should return product-based recommendations")
    void testGetProductBasedRecommendations() {
        createTestProducts();
        List<Product> allProducts = productRepository.findAll();
        Long productId = allProducts.get(0).getId();

        RecommendationRequest request = new RecommendationRequest(productId, 5);

        List<ProductRecommendationResponse> recommendations = recommendationService.getRecommendations(request);

        assertThat(recommendations).isNotEmpty();
        assertThat(recommendations).noneMatch(r -> r.getId().equals(productId));
    }

    @Test
    @DisplayName("Should limit recommendations to specified count")
    void testRecommendationLimitRespected() {
        createTestProducts();
        int limit = 3;
        RecommendationRequest request = new RecommendationRequest("TRENDING", limit);

        List<ProductRecommendationResponse> recommendations = recommendationService.getRecommendations(request);

        assertThat(recommendations).hasSizeLessThanOrEqualTo(limit);
    }

    @Test
    @DisplayName("Should not recommend out of stock items")
    void testOutOfStockItemsNotRecommended() {
        Product inStock = new Product();
        inStock.setName("In Stock Product");
        inStock.setPrice(BigDecimal.valueOf(99.99));
        inStock.setQuantity(10);
        inStock.setRating(4.5);

        Product outOfStock = new Product();
        outOfStock.setName("Out of Stock Product");
        outOfStock.setPrice(BigDecimal.valueOf(199.99));
        outOfStock.setQuantity(0);
        outOfStock.setRating(5.0);

        productRepository.saveAll(Objects.requireNonNull(Arrays.asList(inStock, outOfStock)));

        RecommendationRequest request = new RecommendationRequest("TRENDING", 5);

        List<ProductRecommendationResponse> recommendations = recommendationService.getRecommendations(request);

        assertThat(recommendations)
                .noneMatch(r -> r.getName().equals("Out of Stock Product"));
    }

    private void createTestProducts() {
        Product product1 = new Product();
        product1.setName("Product 1");
        product1.setPrice(BigDecimal.valueOf(99.99));
        product1.setQuantity(10);
        product1.setRating(4.5);

        Product product2 = new Product();
        product2.setName("Product 2");
        product2.setPrice(BigDecimal.valueOf(199.99));
        product2.setQuantity(5);
        product2.setRating(4.2);

        Product product3 = new Product();
        product3.setName("Product 3");
        product3.setPrice(BigDecimal.valueOf(149.99));
        product3.setQuantity(8);
        product3.setRating(4.8);

        productRepository.saveAll(Objects.requireNonNull(Arrays.asList(product1, product2, product3)));
    }
}
