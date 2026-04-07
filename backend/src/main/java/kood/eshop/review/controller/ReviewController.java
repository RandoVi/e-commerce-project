package kood.eshop.review.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import kood.eshop.review.entity.Review;
import kood.eshop.review.service.ReviewService;
import kood.security.auth.entity.UserInfo;

import jakarta.validation.Valid;
import kood.eshop.review.dto.CreateReviewRequest;
import kood.eshop.review.dto.ReportReviewRequest;
import kood.eshop.review.dto.ReviewDTO;
import java.util.Objects;
import kood.eshop.review.exception.DuplicateReviewException;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

	@Autowired
	private ReviewService reviewService;

	@GetMapping
	public ResponseEntity<Page<ReviewDTO>> getProductReviews(
			@RequestParam Long productId,
			@PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
		Page<Review> reviews = reviewService.getProductReviews(productId, pageable);
		Page<ReviewDTO> reviewDTOs = reviews.map(reviewService::toDTO);
		return ResponseEntity.ok(reviewDTOs);
	}

	@PostMapping
	public ResponseEntity<?> createReview(
			@AuthenticationPrincipal UserInfo user,
			@Valid @RequestBody CreateReviewRequest request) {
		if (user == null) {
			return ResponseEntity.status(401).body("Authentication required");
		}
		try {
			Review review = reviewService.createReview(user, Objects.requireNonNull(request.productId),
					Objects.requireNonNull(request.rating), request.comment,
					request.anonymous);
			ReviewDTO dto = reviewService.toDTO(Objects.requireNonNull(review));
			return ResponseEntity.ok(dto);
		} catch (DuplicateReviewException e) {
			return ResponseEntity.status(409).body(e.getMessage());
		} catch (RuntimeException e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}

	/**
	 * Check whether the authenticated user has already reviewed the given product
	 * GET /api/reviews/has-reviewed?productId=123
	 */
	@GetMapping("/has-reviewed")
	public ResponseEntity<?> hasReviewed(
			@AuthenticationPrincipal UserInfo user,
			@RequestParam Long productId) {
		if (user == null) {
			return ResponseEntity.status(401).body("Authentication required");
		}
		// Only allow this check for users who are eligible to review
		if (!reviewService.isEligibleToReview(user, Objects.requireNonNull(productId))) {
			return ResponseEntity.status(403).body("Not eligible to review");
		}

		boolean reviewed = reviewService.hasReviewed(user, Objects.requireNonNull(productId));
		return ResponseEntity.ok(reviewed);
	}

	@PostMapping("/{reviewId}/vote/helpful")
	public ResponseEntity<?> voteHelpful(
			@AuthenticationPrincipal UserInfo user,
			@PathVariable Long reviewId) {
		if (user == null) {
			return ResponseEntity.status(401).body("Authentication required");
		}
		try {
			reviewService.voteHelpful(reviewId, user);
			return ResponseEntity.ok().build();
		} catch (RuntimeException e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}

	@PostMapping("/{reviewId}/vote/unhelpful")
	public ResponseEntity<?> voteUnhelpful(
			@AuthenticationPrincipal UserInfo user,
			@PathVariable Long reviewId) {
		if (user == null) {
			return ResponseEntity.status(401).body("Authentication required");
		}
		try {
			reviewService.voteUnhelpful(reviewId, user);
			return ResponseEntity.ok().build();
		} catch (RuntimeException e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}

	@PostMapping("/{reviewId}/report")
	public ResponseEntity<?> reportReview(
			@AuthenticationPrincipal UserInfo user,
			@PathVariable Long reviewId,
			@Valid @RequestBody ReportReviewRequest request) {
		if (user == null) {
			return ResponseEntity.status(401).body("Authentication required");
		}
		try {
			reviewService.reportReview(reviewId, user, request.reason);
			return ResponseEntity.ok().build();
		} catch (RuntimeException e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}
}
