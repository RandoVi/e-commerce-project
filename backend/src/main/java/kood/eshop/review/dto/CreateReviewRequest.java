package kood.eshop.review.dto;

import jakarta.validation.constraints.*;

public class CreateReviewRequest {
    @NotNull(message = "Product ID is required")
    public Long productId;

    @NotNull(message = "Rating is required")
    @Min(value = 1, message = "Rating must be between 1 and 5")
    @Max(value = 5, message = "Rating must be between 1 and 5")
    public Integer rating;

    @Size(max = 1000, message = "Comment must not exceed 1000 characters")
    public String comment;

    public boolean anonymous = false;
}