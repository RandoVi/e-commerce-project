package kood.eshop.admin.controller;

import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import kood.eshop.admin.dto.ReviewDTO;
import kood.eshop.admin.dto.RejectRequest;
import kood.eshop.admin.service.AdminDashboardService;
import kood.eshop.common.dto.PaginatedResponse;
import kood.eshop.review.service.ReviewService;

@RestController
@RequestMapping("/api/admin/reviews")
@PreAuthorize("hasAnyRole('ADMIN','SUPPORT')")
public class AdminReviewController {

	@Autowired
	private AdminDashboardService adminService;

	@Autowired
	private ReviewService reviewService;

	@GetMapping("/pending")
	public ResponseEntity<PaginatedResponse<ReviewDTO>> getPendingReviews(
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size) {
		return ResponseEntity.ok(adminService.getPendingReviews(page, size));
	}

	@PostMapping("/{reviewId}/approve")
	public ResponseEntity<?> approveReview(@PathVariable Long reviewId) {
		reviewService.approveReview(reviewId);
		return ResponseEntity.ok().build();
	}

	@PostMapping("/{reviewId}/reject")
	public ResponseEntity<?> rejectReview(@PathVariable Long reviewId, @Valid @RequestBody RejectRequest request) {
		reviewService.rejectReview(reviewId, request.reason());
		return ResponseEntity.ok().build();
	}

	@DeleteMapping("/{reviewId}")
	public ResponseEntity<?> deleteReview(@PathVariable Long reviewId) {
		reviewService.deleteReview(reviewId);
		return ResponseEntity.ok().build();
	}

}
