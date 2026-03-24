package kood.eshop.review.dto;

public class ReviewFeedbackDTO {
    private Long reviewId;
    private boolean helpful;

    public ReviewFeedbackDTO() {
    }

    public ReviewFeedbackDTO(Long reviewId, boolean helpful) {
        this.reviewId = reviewId;
        this.helpful = helpful;
    }

    public Long getReviewId() {
        return reviewId;
    }

    public void setReviewId(Long reviewId) {
        this.reviewId = reviewId;
    }

    public boolean isHelpful() {
        return helpful;
    }

    public void setHelpful(boolean helpful) {
        this.helpful = helpful;
    }
}