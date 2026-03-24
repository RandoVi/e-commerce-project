package kood.eshop.recommendation.dto;

import java.io.Serializable;
import java.util.List;

public class RecommendationRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    // For cart-based recommendations
    private List<Long> cartProductIds;

    // For product-based recommendations (similar products)
    private Long productId;

    // For user purchase history recommendations
    private Long userId;

    // Number of recommendations to return
    private Integer limit;

    // Recommendation type: CART, PRODUCT, HISTORY, TRENDING
    private String type;

    // Constructors
    public RecommendationRequest() {
    }

    public RecommendationRequest(String type, Integer limit) {
        this.type = type;
        this.limit = limit != null ? limit : 5;
    }

    public RecommendationRequest(Long productId, Integer limit) {
        this.productId = productId;
        this.type = "PRODUCT";
        this.limit = limit != null ? limit : 5;
    }

    public RecommendationRequest(List<Long> cartProductIds, Integer limit) {
        this.cartProductIds = cartProductIds;
        this.type = "CART";
        this.limit = limit != null ? limit : 5;
    }

    // Getters and Setters
    public List<Long> getCartProductIds() {
        return cartProductIds;
    }

    public void setCartProductIds(List<Long> cartProductIds) {
        this.cartProductIds = cartProductIds;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Integer getLimit() {
        return limit;
    }

    public void setLimit(Integer limit) {
        this.limit = limit != null ? limit : 5;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    @Override
    public String toString() {
        return "RecommendationRequest{" +
                "type='" + type + '\'' +
                ", limit=" + limit +
                ", productId=" + productId +
                ", cartProductIds=" + cartProductIds +
                '}';
    }
}
