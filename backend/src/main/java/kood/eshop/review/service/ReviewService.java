
package kood.eshop.review.service;

import java.util.Optional;
import java.util.Objects;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.lang.NonNull;

import kood.eshop.orders.entity.OrderStatus;
import kood.eshop.orders.repository.OrderRepository;
import kood.eshop.product.entity.Product;
import kood.eshop.product.repository.ProductRepository;
import kood.eshop.review.dto.ReviewDTO;
import kood.eshop.review.exception.DuplicateReviewException;
import kood.eshop.review.entity.Review;
import kood.eshop.review.entity.ReviewStatus;
import kood.eshop.review.entity.ReviewVote;
import kood.eshop.review.entity.ReviewVote.VoteType;
import kood.eshop.review.moderation.ReviewContentPolicyValidator;
import kood.eshop.review.repository.ReviewRepository;
import kood.eshop.review.repository.ReviewVoteRepository;
import kood.security.auth.entity.UserInfo;

@Service
public class ReviewService {

	@Autowired
	private ReviewRepository reviewRepository;

	@Autowired
	private ReviewVoteRepository reviewVoteRepository;

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private OrderRepository orderRepository;

	@Autowired
	private ReviewContentPolicyValidator reviewContentPolicyValidator;

	/**
	 * Create a product review (verifies purchase first)
	 * Throws DuplicateReviewException if user already reviewed
	 */
	@Transactional
	@CacheEvict(value = { "product-reviews", "pending-reviews", "products", "product", "product-search",
			"featured-products" }, allEntries = true)
	public Review createReview(@NonNull UserInfo user, @NonNull Long productId, @NonNull Integer rating,
			String comment, boolean anonymous) {
		Product product = productRepository.findById(productId)
				.orElseThrow(() -> new RuntimeException("Product not found"));

		// Check eligibility first
		if (!canUserReviewProduct(user, productId)) {
			throw new RuntimeException("You have not purchased this product or payment has not completed");
		}

		// Check if user already reviewed this product
		if (reviewRepository.findByProductIdAndUserId(productId, user.getId()).isPresent()) {
			throw new DuplicateReviewException("You have already reviewed this product");
		}

		if (reviewContentPolicyValidator.containsForbiddenContent(comment)) {
			throw new RuntimeException("Review contains disallowed content. Please revise your text.");
		}

		// Create review with verified purchase flag
		Review review = new Review(product, user, rating, comment);
		review.setVerifiedPurchase(true); // We know they purchased since we checked eligibility
		review.setAnonymous(anonymous);
		review.setStatus(ReviewStatus.APPROVED);

		Review saved = reviewRepository.save(review);
		updateProductRating(productId);

		return saved;
	}

	/**
	 * Check whether a user can review a product (has completed purchase)
	 * 
	 * @return true if user has a delivered order for the product
	 */
	private boolean canUserReviewProduct(@NonNull UserInfo user, @NonNull Long productId) {
		return orderRepository.existsByUserIdAndProductIdAndStatusIn(
				user.getId(), productId, List.of(OrderStatus.PAID, OrderStatus.SHIPPED, OrderStatus.DELIVERED));
	}

	/**
	 * Get approved reviews for a product (sorted by helpfulness)
	 */
	public Page<Review> getProductReviews(Long productId, Pageable pageable) {
		return reviewRepository.findApprovedByProductIdOrderByHelpfulness(productId, pageable);
	}

	/**
	 * Vote review as helpful (one vote per user per review)
	 * Allows changing vote type (from unhelpful to helpful)
	 */
	@Transactional
	@CacheEvict(value = "product-reviews", allEntries = true)
	public void voteHelpful(Long reviewId, @NonNull UserInfo user) {
		Review review = reviewRepository.findById(Objects.requireNonNull(reviewId))
				.orElseThrow(() -> new RuntimeException("Review not found"));

		Optional<ReviewVote> existingVote = reviewVoteRepository.findByReviewIdAndUserId(reviewId, user.getId());

		if (existingVote.isPresent()) {
			ReviewVote vote = existingVote.get();
			// If already voted helpful, do nothing
			if (vote.getVoteType() == VoteType.HELPFUL) {
				throw new RuntimeException("You have already voted this review as helpful");
			}
			// If voted unhelpful, change to helpful
			review.decrementUnhelpfulVotes();
			vote.setVoteType(VoteType.HELPFUL);
			reviewVoteRepository.save(vote);
			review.incrementHelpfulVotes();
		} else {
			// New vote
			ReviewVote newVote = new ReviewVote(review, user, VoteType.HELPFUL);
			reviewVoteRepository.save(newVote);
			review.incrementHelpfulVotes();
		}

		reviewRepository.save(review);
	}

	/**
	 * Vote review as unhelpful (one vote per user per review)
	 * Allows changing vote type (from helpful to unhelpful)
	 */
	@Transactional
	@CacheEvict(value = "product-reviews", allEntries = true)
	public void voteUnhelpful(Long reviewId, @NonNull UserInfo user) {
		Review review = reviewRepository.findById(Objects.requireNonNull(reviewId))
				.orElseThrow(() -> new RuntimeException("Review not found"));

		Optional<ReviewVote> existingVote = reviewVoteRepository.findByReviewIdAndUserId(reviewId, user.getId());

		if (existingVote.isPresent()) {
			ReviewVote vote = existingVote.get();
			// If already voted unhelpful, do nothing
			if (vote.getVoteType() == VoteType.UNHELPFUL) {
				throw new RuntimeException("You have already voted this review as unhelpful");
			}
			// If voted helpful, change to unhelpful
			review.decrementHelpfulVotes();
			vote.setVoteType(VoteType.UNHELPFUL);
			reviewVoteRepository.save(vote);
			review.incrementUnhelpfulVotes();
		} else {
			// New vote
			ReviewVote newVote = new ReviewVote(review, user, VoteType.UNHELPFUL);
			reviewVoteRepository.save(newVote);
			review.incrementUnhelpfulVotes();
		}

		reviewRepository.save(review);
	}

	/**
	 * Get pending reviews for moderation
	 */
	public Page<Review> getPendingReviews(Pageable pageable) {
		return reviewRepository.findPendingOrReported(pageable);
	}

	@Transactional
	@CacheEvict(value = { "product-reviews", "pending-reviews", "products", "product", "product-search",
			"featured-products" }, allEntries = true)
	public void reportReview(Long reviewId, @NonNull UserInfo user, String reason) {
		Review review = reviewRepository.findById(Objects.requireNonNull(reviewId))
				.orElseThrow(() -> new RuntimeException("Review not found"));
		if (review.getUser() != null && review.getUser().getId().equals(user.getId())) {
			throw new RuntimeException("You cannot report your own review");
		}
		review.report(reason);
		reviewRepository.save(review);
	}

	/**
	 * Check whether a user has already reviewed a product (public method for
	 * controller)
	 */
	public boolean hasReviewed(@NonNull UserInfo user, @NonNull Long productId) {
		return reviewRepository.findByProductIdAndUserId(productId, user.getId()).isPresent();
	}

	/**
	 * Determine whether a user is eligible to review a product (public method for
	 * controller)
	 * 
	 * @return true if user has a delivered order for the product
	 */
	public boolean isEligibleToReview(@NonNull UserInfo user, @NonNull Long productId) {
		return canUserReviewProduct(user, productId);
	}

	/**
	 * Approve review (admin)
	 */
	@Transactional
	@CacheEvict(value = { "product-reviews", "pending-reviews", "products", "product", "product-search",
			"featured-products" }, allEntries = true)
	public void approveReview(Long reviewId) {
		Review review = reviewRepository.findById(Objects.requireNonNull(reviewId))
				.orElseThrow(() -> new RuntimeException("Review not found"));
		review.approve();
		reviewRepository.save(review);
		updateProductRating(Objects.requireNonNull(review.getProduct().getId()));
	}

	/**
	 * Reject review (admin)
	 */
	@Transactional
	@CacheEvict(value = { "product-reviews", "pending-reviews", "products", "product", "product-search",
			"featured-products" }, allEntries = true)
	public void rejectReview(Long reviewId, String reason) {
		Review review = reviewRepository.findById(Objects.requireNonNull(reviewId))
				.orElseThrow(() -> new RuntimeException("Review not found"));
		review.reject(reason);
		reviewRepository.save(review);
	}

	/**
	 * Delete review (admin)
	 */
	@Transactional
	@CacheEvict(value = { "product-reviews", "pending-reviews", "products", "product", "product-search",
			"featured-products" }, allEntries = true)
	public void deleteReview(Long reviewId) {
		Review review = reviewRepository.findById(Objects.requireNonNull(reviewId))
				.orElseThrow(() -> new RuntimeException("Review not found"));
		Long productId = review.getProduct().getId();
		reviewRepository.deleteById(Objects.requireNonNull(reviewId));
		updateProductRating(Objects.requireNonNull(productId));
	}

	/**
	 * Update product average rating and review count
	 */
	private void updateProductRating(@NonNull Long productId) {
		Product product = productRepository.findById(Objects.requireNonNull(productId)).orElse(null);
		if (product == null)
			return;

		Double avgRating = reviewRepository.calculateAverageRating(productId);
		Long reviewCount = reviewRepository.countApprovedByProductId(productId);

		product.setRating(avgRating != null ? avgRating : 0.0);
		product.setReviewCount(reviewCount != null ? reviewCount.intValue() : 0);
		productRepository.save(Objects.requireNonNull(product));
	}

	/**
	 * Convert Review entity to ReviewDTO
	 * Excludes nested collections to avoid lazy loading issues
	 * Includes product SKU to help identify which model/generation was reviewed
	 * and review createdAt for temporal context
	 */
	public ReviewDTO toDTO(@NonNull Review review) {
		String displayName = review.isAnonymous() ? "Anonymous" : review.getUser().getUsername();
		String productThumb = null;
		try {
			productThumb = productRepository.findMainImageUrlByProductId(review.getProduct().getId());
		} catch (Exception e) {
			// Ignore and leave thumbnail null if not available or query fails
		}
		String userPic = review.getUser() != null ? review.getUser().getProfilePicture() : null;
		// Fallback to default avatar when user has no profile picture
		if (userPic == null || userPic.isBlank()) {
			userPic = "/images/default-avatar.svg";
		}
		return new ReviewDTO(
				review.getId(),
				review.getProduct().getId(),
				review.getProduct().getName(),
				review.getProduct().getSku(), // SKU identifies specific product variant/generation
				review.getUser().getId(),
				displayName,
				review.getRating(),
				review.getComment(),
				review.getCreatedAt(), // Review date for temporal context
				review.getUpdatedAt(),
				review.getHelpfulVotes(),
				review.getUnhelpfulVotes(),
				review.getStatus().toString(),
				review.getReportCount(),
				review.isVerifiedPurchase(),
				review.isAnonymous(),
				userPic,
				productThumb);
	}

}
