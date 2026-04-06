package kood.eshop.review.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import kood.eshop.review.entity.ReviewVote;
import kood.eshop.review.entity.ReviewVote.VoteType;

/**
 * ReviewVote Repository - Manages vote tracking
 */
@Repository
public interface ReviewVoteRepository extends JpaRepository<ReviewVote, Long> {

    /**
     * Check if user has already voted on a review
     */
    Optional<ReviewVote> findByReviewIdAndUserId(Long reviewId, Long userId);

    /**
     * Check if user has specific vote type on review
     */
    Optional<ReviewVote> findByReviewIdAndUserIdAndVoteType(Long reviewId, Long userId, VoteType voteType);

    /**
     * Delete user's vote on a review
     */
    void deleteByReviewIdAndUserId(Long reviewId, Long userId);

    long deleteByReviewProductId(Long productId);
}
