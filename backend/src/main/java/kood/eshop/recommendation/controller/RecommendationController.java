package kood.eshop.recommendation.controller;

import jakarta.validation.Valid;
import kood.eshop.recommendation.dto.ProductRecommendationResponse;
import kood.eshop.recommendation.dto.RecommendationRequest;
import kood.eshop.recommendation.service.RecommendationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/recommendations")
public class RecommendationController {

    private static final Logger logger = LoggerFactory.getLogger(RecommendationController.class);

    private final RecommendationService recommendationService;

    public RecommendationController(RecommendationService recommendationService) {
        this.recommendationService = recommendationService;
    }

    @PostMapping("/cart")
    public ResponseEntity<?> getCartRecommendations(
            @Valid @RequestBody RecommendationRequest request) {

        try {
            logger.info("Cart recommendations requested for {} products",
                    request.getCartProductIds().size());

            request.setType("CART");
            List<ProductRecommendationResponse> recommendations = recommendationService.getRecommendations(request);

            return ResponseEntity.ok(recommendations);

        } catch (Exception e) {
            logger.error("Error getting cart recommendations", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to get recommendations"));
        }
    }

    @GetMapping("/product/{productId}")
    public ResponseEntity<?> getProductRecommendations(
            @PathVariable Long productId,
            @RequestParam(defaultValue = "5") Integer limit) {

        try {
            logger.info("Product recommendations requested for product: {}", productId);

            RecommendationRequest request = new RecommendationRequest(productId, limit);
            List<ProductRecommendationResponse> recommendations = recommendationService.getRecommendations(request);

            return ResponseEntity.ok(recommendations);

        } catch (Exception e) {
            logger.error("Error getting product recommendations for product: {}", productId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to get recommendations"));
        }
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<?> getUserHistoryRecommendations(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "5") Integer limit) {

        try {
            logger.info("User history recommendations requested for user: {}", userId);

            RecommendationRequest request = new RecommendationRequest();
            request.setUserId(userId);
            request.setType("HISTORY");
            request.setLimit(limit);

            List<ProductRecommendationResponse> recommendations = recommendationService.getRecommendations(request);

            return ResponseEntity.ok(recommendations);

        } catch (Exception e) {
            logger.error("Error getting user history recommendations for user: {}", userId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to get recommendations"));
        }
    }

    @GetMapping("/trending")
    public ResponseEntity<?> getTrendingRecommendations(
            @RequestParam(defaultValue = "5") Integer limit) {

        try {
            logger.info("Trending recommendations requested with limit: {}", limit);

            RecommendationRequest request = new RecommendationRequest("TRENDING", limit);
            List<ProductRecommendationResponse> recommendations = recommendationService.getRecommendations(request);

            return ResponseEntity.ok(recommendations);

        } catch (Exception e) {
            logger.error("Error getting trending recommendations", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to get recommendations"));
        }
    }

    @GetMapping("/health")
    public ResponseEntity<?> health() {
        return ResponseEntity.ok(Map.of(
                "status", "healthy",
                "service", "RecommendationService"));
    }
}
