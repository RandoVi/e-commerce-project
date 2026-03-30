package kood.eshop.recommendation.service;

import kood.eshop.product.entity.Product;
import kood.eshop.product.repository.ProductRepository;
import kood.eshop.recommendation.dto.ProductRecommendationResponse;
import kood.eshop.recommendation.dto.RecommendationRequest;
import kood.eshop.orders.entity.Order;
import kood.eshop.orders.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * RecommendationService
 * 
 * Service for generating product recommendations based on:
 * 1. Cart contents (complementary products)
 * 2. User purchase history (products customers also bought)
 * 3. Current product (similar products in same category)
 * 4. Trending products (highest rated in category)
 * 
 * Strategies:
 * - Content-based: Similar products in same category
 * - Collaborative: Products bought by users who bought same items
 * - Popularity-based: Highest rated products in category
 */
@Service
@Transactional(readOnly = true)
public class RecommendationService {

    private static final Logger logger = LoggerFactory.getLogger(RecommendationService.class);

    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;

    public RecommendationService(ProductRepository productRepository,
            OrderRepository orderRepository) {
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
    }

    public List<ProductRecommendationResponse> getRecommendations(RecommendationRequest request) {
        logger.debug("Getting recommendations for type: {}", request.getType());

        switch (request.getType().toUpperCase()) {
            case "CART":
                return getCartBasedRecommendations(request.getCartProductIds(), request.getLimit());
            case "PRODUCT":
                return getProductBasedRecommendations(request.getProductId(), request.getLimit());
            case "HISTORY":
                return getUserHistoryRecommendations(request.getUserId(), request.getLimit());
            case "TRENDING":
                return getTrendingRecommendations(request.getLimit());
            default:
                logger.warn("Unknown recommendation type: {}", request.getType());
                return getTrendingRecommendations(request.getLimit());
        }
    }

    private List<ProductRecommendationResponse> getCartBasedRecommendations(
            List<Long> cartProductIds, Integer limit) {

        if (cartProductIds == null || cartProductIds.isEmpty()) {
            return getTrendingRecommendations(limit);
        }

        logger.debug("Getting cart-based recommendations for {} products", cartProductIds.size());

        List<Product> cartProducts = productRepository.findAllById(cartProductIds);
        Set<Long> cartCategoryIds = cartProducts.stream()
                .filter(p -> p.getProductCategory() != null)
                .map(p -> p.getProductCategory().getId())
                .collect(Collectors.toSet());

        if (cartCategoryIds.isEmpty()) {
            return getTrendingRecommendationsExcluding(limit, new HashSet<>(cartProductIds));
        }

        List<Product> recommendations = productRepository.findAll().stream()
                .filter(p -> p.getProductCategory() != null)
                .filter(p -> cartCategoryIds.contains(p.getProductCategory().getId()))
                .filter(p -> !cartProductIds.contains(p.getId()))
                .filter(p -> p.getQuantity() > 0)
                .sorted((a, b) -> {
                    Double ratingA = a.getRating() != null ? a.getRating() : 0.0;
                    Double ratingB = b.getRating() != null ? b.getRating() : 0.0;
                    return ratingB.compareTo(ratingA);
                })
                .limit(limit)
                .collect(Collectors.toList());

        logger.info("Found {} cart-based recommendations", recommendations.size());

        return recommendations.stream()
                .map(p -> new ProductRecommendationResponse(
                        p.getId(),
                        p.getName(),
                        p.getPrice() != null ? p.getPrice().doubleValue() : 0.0,
                        getProductImage(p),
                        p.getRating(),
                        "Popular in " + p.getProductCategory().getName()))
                .collect(Collectors.toList());
    }

    private List<ProductRecommendationResponse> getProductBasedRecommendations(
            Long productId, Integer limit) {

        logger.debug("Getting product-based recommendations for product: {}", productId);

        Optional<Product> product = productRepository.findById(Objects.requireNonNull(productId));
        if (product.isEmpty() || product.get().getProductCategory() == null) {
            return getTrendingRecommendationsExcluding(limit, new HashSet<>(Collections.singletonList(productId)));
        }

        Product currentProduct = product.get();
        Long categoryId = currentProduct.getProductCategory().getId();

        List<Product> recommendations = productRepository.findAll().stream()
                .filter(p -> p.getProductCategory() != null)
                .filter(p -> p.getProductCategory().getId().equals(categoryId))
                .filter(p -> !p.getId().equals(productId))
                .filter(p -> p.getQuantity() > 0)
                .sorted((a, b) -> {
                    Double ratingA = a.getRating() != null ? a.getRating() : 0.0;
                    Double ratingB = b.getRating() != null ? b.getRating() : 0.0;
                    return ratingB.compareTo(ratingA);
                })
                .limit(limit)
                .collect(Collectors.toList());

        logger.info("Found {} product-based recommendations for product {}",
                recommendations.size(), productId);

        return recommendations.stream()
                .map(p -> new ProductRecommendationResponse(
                        p.getId(),
                        p.getName(),
                        p.getPrice() != null ? p.getPrice().doubleValue() : 0.0,
                        getProductImage(p),
                        p.getRating(),
                        "Customers also viewed"))
                .collect(Collectors.toList());
    }

    private List<ProductRecommendationResponse> getUserHistoryRecommendations(
            Long userId, Integer limit) {

        if (userId == null) {
            return getTrendingRecommendations(limit);
        }

        logger.debug("Getting purchase history recommendations for user: {}", userId);

        // Load orders with items and products to avoid lazy initialization outside
        // transaction and N+1 problems
        List<Order> userOrders = orderRepository.findByUserIdWithItemsAndProducts(userId);
        Set<Long> userPurchasedProductIds = userOrders.stream()
                .flatMap(o -> o.getItems().stream())
                .map(oi -> oi.getProduct().getId())
                .collect(Collectors.toSet());

        if (userPurchasedProductIds.isEmpty()) {
            return getTrendingRecommendations(limit);
        }

        Set<Long> relatedProductIds = new HashSet<>();
        for (Long productId : userPurchasedProductIds) {
            List<Order> ordersWithProduct = orderRepository.findAll().stream()
                    .filter(o -> o.getItems().stream()
                            .anyMatch(oi -> oi.getProduct().getId().equals(productId)))
                    .collect(Collectors.toList());

            ordersWithProduct.forEach(o -> o.getItems().forEach(oi -> relatedProductIds.add(oi.getProduct().getId())));
        }

        relatedProductIds.removeAll(userPurchasedProductIds);

        List<Product> recommendations = Objects.requireNonNull(productRepository.findAllById(relatedProductIds))
                .stream()
                .filter(p -> p.getQuantity() > 0)
                .sorted((a, b) -> {
                    Double ratingA = a.getRating() != null ? a.getRating() : 0.0;
                    Double ratingB = b.getRating() != null ? b.getRating() : 0.0;
                    return ratingB.compareTo(ratingA);
                })
                .limit(limit)
                .collect(Collectors.toList());

        logger.info("Found {} purchase history recommendations for user {}",
                recommendations.size(), userId);

        return recommendations.stream()
                .map(p -> new ProductRecommendationResponse(
                        p.getId(),
                        p.getName(),
                        p.getPrice() != null ? p.getPrice().doubleValue() : 0.0,
                        getProductImage(p),
                        p.getRating(),
                        "Based on your purchases"))
                .collect(Collectors.toList());
    }

    private List<ProductRecommendationResponse> getTrendingRecommendationsExcluding(
            Integer limit, Set<Long> excludeIds) {
        logger.debug("Getting trending product recommendations excluding {} items",
                excludeIds.size());

        List<Product> trendingProducts = productRepository.findAll().stream()
                .filter(p -> !excludeIds.contains(p.getId()))
                .filter(p -> p.getQuantity() > 0)
                .sorted((a, b) -> {
                    Double ratingA = a.getRating() != null ? a.getRating() : 0.0;
                    Double ratingB = b.getRating() != null ? b.getRating() : 0.0;
                    return ratingB.compareTo(ratingA);
                })
                .limit(limit)
                .collect(Collectors.toList());

        logger.info("Found {} trending recommendations (excluding {})",
                trendingProducts.size(), excludeIds.size());

        return trendingProducts.stream()
                .map(p -> new ProductRecommendationResponse(
                        p.getId(),
                        p.getName(),
                        p.getPrice() != null ? p.getPrice().doubleValue() : 0.0,
                        getProductImage(p),
                        p.getRating(),
                        "Trending now"))
                .collect(Collectors.toList());
    }

    private List<ProductRecommendationResponse> getTrendingRecommendations(Integer limit) {
        logger.debug("Getting trending product recommendations");

        List<Product> trendingProducts = productRepository.findAll().stream()
                .filter(p -> p.getQuantity() > 0)
                .sorted((a, b) -> {
                    Double ratingA = a.getRating() != null ? a.getRating() : 0.0;
                    Double ratingB = b.getRating() != null ? b.getRating() : 0.0;
                    return ratingB.compareTo(ratingA);
                })
                .limit(limit)
                .collect(Collectors.toList());

        logger.info("Found {} trending recommendations", trendingProducts.size());

        return trendingProducts.stream()
                .map(p -> new ProductRecommendationResponse(
                        p.getId(),
                        p.getName(),
                        p.getPrice() != null ? p.getPrice().doubleValue() : 0.0,
                        getProductImage(p),
                        p.getRating(),
                        "Trending now"))
                .collect(Collectors.toList());
    }

    /**
     * Helper method to get product image URL
     */
    private String getProductImage(Product product) {
        if (product.getImages() != null && !product.getImages().isEmpty()) {
            return product.getImages().get(0).getImageUrl();
        }
        return "/images/placeholder-product.png";
    }
}
