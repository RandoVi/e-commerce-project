package kood.eshop.review.dto;

import java.time.Instant;

/**
 * ReviewDTO - Response DTO for Review data
 * Excludes nested collections (Product.images) to avoid lazy loading issues
 * Includes essential review data, basic product reference (name, SKU, ID)
 * and user info with temporal context (review createdAt)
 * 
 * This allows customers to:
 * - See what product model/generation was reviewed (via SKU and name)
 * - Identify when the review was written (review date)
 * - Determine if they're looking at a review for their generation
 */
public class ReviewDTO {
    private Long id;
    private Long productId;
    private String productName;
    private String productSku; // SKU identifies specific model/generation
    private Long userId;
    private String userName;
    private Integer rating;
    private String comment;
    private Instant createdAt;
    private Instant updatedAt;
    private Integer helpfulVotes;
    private Integer unhelpfulVotes;
    private String status;
    private Integer reportCount;
    private boolean verifiedPurchase;
    private boolean anonymous;
    private String userProfilePicture;
    private String productThumbnailUrl;

    public ReviewDTO() {
    }

    public ReviewDTO(Long id, Long productId, String productName, String productSku, Long userId, String userName,
            Integer rating, String comment, Instant createdAt, Instant updatedAt,
            Integer helpfulVotes, Integer unhelpfulVotes, String status,
            Integer reportCount,
            boolean verifiedPurchase, boolean anonymous, String userProfilePicture, String productThumbnailUrl) {
        this.id = id;
        this.productId = productId;
        this.productName = productName;
        this.productSku = productSku;
        this.userId = userId;
        this.userName = userName;
        this.rating = rating;
        this.comment = comment;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.helpfulVotes = helpfulVotes;
        this.unhelpfulVotes = unhelpfulVotes;
        this.status = status;
        this.reportCount = reportCount;
        this.verifiedPurchase = verifiedPurchase;
        this.anonymous = anonymous;
        this.userProfilePicture = userProfilePicture;
        this.productThumbnailUrl = productThumbnailUrl;
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public String getProductSku() {
        return productSku;
    }

    public void setProductSku(String productSku) {
        this.productSku = productSku;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public Integer getRating() {
        return rating;
    }

    public void setRating(Integer rating) {
        this.rating = rating;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Integer getHelpfulVotes() {
        return helpfulVotes;
    }

    public void setHelpfulVotes(Integer helpfulVotes) {
        this.helpfulVotes = helpfulVotes;
    }

    public Integer getUnhelpfulVotes() {
        return unhelpfulVotes;
    }

    public void setUnhelpfulVotes(Integer unhelpfulVotes) {
        this.unhelpfulVotes = unhelpfulVotes;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getReportCount() {
        return reportCount;
    }

    public void setReportCount(Integer reportCount) {
        this.reportCount = reportCount;
    }

    public boolean isVerifiedPurchase() {
        return verifiedPurchase;
    }

    public void setVerifiedPurchase(boolean verifiedPurchase) {
        this.verifiedPurchase = verifiedPurchase;
    }

    public boolean isAnonymous() {
        return anonymous;
    }

    public void setAnonymous(boolean anonymous) {
        this.anonymous = anonymous;
    }

    public String getUserProfilePicture() {
        return userProfilePicture;
    }

    public void setUserProfilePicture(String userProfilePicture) {
        this.userProfilePicture = userProfilePicture;
    }

    public String getProductThumbnailUrl() {
        return productThumbnailUrl;
    }

    public void setProductThumbnailUrl(String productThumbnailUrl) {
        this.productThumbnailUrl = productThumbnailUrl;
    }
}
