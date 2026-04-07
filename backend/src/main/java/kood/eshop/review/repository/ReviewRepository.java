package kood.eshop.review.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import kood.eshop.review.entity.Review;
import kood.eshop.review.entity.ReviewStatus;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {

	// Find approved reviews for a product, ordered by helpfulness
	@Query("SELECT r FROM Review r WHERE r.product.id = :productId AND r.status = 'APPROVED' " +
			"ORDER BY (r.helpfulVotes - r.unhelpfulVotes) DESC, r.createdAt DESC")
	Page<Review> findApprovedByProductIdOrderByHelpfulness(@Param("productId") Long productId, Pageable pageable);

	// Find all reviews by product (for admin)
	List<Review> findByProductId(Long productId);

	// Find reviews by status (for moderation) with eager loading of relationships
	@Query("SELECT r FROM Review r JOIN FETCH r.product JOIN FETCH r.user WHERE r.status = :status")
	Page<Review> findByStatus(@Param("status") ReviewStatus status, Pageable pageable);

	@Query("SELECT r FROM Review r JOIN FETCH r.product JOIN FETCH r.user WHERE r.status = 'PENDING' OR r.reportCount > 0")
	Page<Review> findPendingOrReported(Pageable pageable);

	// Check if user has already reviewed a product
	Optional<Review> findByProductIdAndUserId(Long productId, Long userId);

	// Calculate average rating for a product
	@Query("SELECT AVG(r.rating) FROM Review r WHERE r.product.id = :productId AND r.status = 'APPROVED'")
	Double calculateAverageRating(@Param("productId") Long productId);

	// Count approved reviews for a product
	@Query("SELECT COUNT(r) FROM Review r WHERE r.product.id = :productId AND r.status = 'APPROVED'")
	Long countApprovedByProductId(@Param("productId") Long productId);

	long deleteByProductId(Long productId);
}
