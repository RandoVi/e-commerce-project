package kood.eshop.review.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Table;
import kood.eshop.product.entity.Product;
import kood.security.auth.entity.UserInfo;

/**
 * Product Review Entity
 * Supports star ratings, text reviews, and helpfulness voting
 */
@Entity
@Table(name = "reviews")
public class Review {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne
	@JoinColumn(name = "product_id", nullable = false)
	@JsonIgnore
	private Product product;

	@ManyToOne
	@JoinColumn(name = "user_id", nullable = false)
	@JsonIgnore
	private UserInfo user;

	@Column(nullable = false)
	private Integer rating; // 1-5 stars

	// Anonymous review flag
	@Column(nullable = false)
	private boolean anonymous = false;

	@Column(length = 1000)
	private String comment;

	@Column(nullable = false, updatable = false)
	private Instant createdAt = Instant.now();

	private Instant updatedAt;

	// Helpfulness voting
	@Column(nullable = false)
	private Integer helpfulVotes = 0;

	@Column(nullable = false)
	private Integer unhelpfulVotes = 0;

	// Moderation
	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private ReviewStatus status = ReviewStatus.PENDING;

	private String moderationNotes;

	@Column(nullable = false)
	private Integer reportCount = 0;

	// Verified purchase check
	@Column(nullable = false)
	private boolean verifiedPurchase = false;

	public Review() {
	}

	public Review(Product product, UserInfo user, Integer rating, String comment) {
		this.product = product;
		this.user = user;
		this.rating = rating;
		this.comment = comment;
		this.createdAt = Instant.now();
		this.anonymous = false;
	}

	public boolean isAnonymous() {
		return anonymous;
	}

	public void setAnonymous(boolean anonymous) {
		this.anonymous = anonymous;
	}

	public void incrementHelpfulVotes() {
		this.helpfulVotes++;
	}

	public void incrementUnhelpfulVotes() {
		this.unhelpfulVotes++;
	}

	public void decrementHelpfulVotes() {
		if (this.helpfulVotes > 0) {
			this.helpfulVotes--;
		}
	}

	public void decrementUnhelpfulVotes() {
		if (this.unhelpfulVotes > 0) {
			this.unhelpfulVotes--;
		}
	}

	public void approve() {
		this.status = ReviewStatus.APPROVED;
		this.updatedAt = Instant.now();
	}

	public void reject(String notes) {
		this.status = ReviewStatus.REJECTED;
		this.moderationNotes = notes;
		this.updatedAt = Instant.now();
	}

	public void report(String reason) {
		this.reportCount = this.reportCount == null ? 1 : this.reportCount + 1;
		if (reason != null && !reason.isBlank()) {
			this.moderationNotes = reason.trim();
		}
		this.updatedAt = Instant.now();
	}

	// Getters and Setters
	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public Product getProduct() {
		return product;
	}

	public void setProduct(Product product) {
		this.product = product;
	}

	public UserInfo getUser() {
		return user;
	}

	public void setUser(UserInfo user) {
		this.user = user;
	}

	public Integer getRating() {
		return rating;
	}

	public void setRating(Integer rating) {
		if (rating < 1 || rating > 5) {
			throw new IllegalArgumentException("Rating must be between 1 and 5");
		}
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

	public ReviewStatus getStatus() {
		return status;
	}

	public void setStatus(ReviewStatus status) {
		this.status = status;
	}

	public String getModerationNotes() {
		return moderationNotes;
	}

	public void setModerationNotes(String moderationNotes) {
		this.moderationNotes = moderationNotes;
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
}
