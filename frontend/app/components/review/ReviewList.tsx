"use client";
import styles from './ReviewList.module.css';

import { useEffect, useState } from 'react';
import Image from 'next/image';
import StarRating from './StarRating';
import ReviewForm from './ReviewForm';
import { fetchReviews, createReview, checkHasReviewed } from '../../services/reviewService';
import { fetchWithRefresh } from '../../services/fetchWithRefresh';
import { approveReview as adminApproveReview, rejectReview as adminRejectReview } from '../../services/adminService';
import { hasPurchasedProduct } from '../../services/purchaseService';

import type { Review } from '../../types/review';

interface ReviewListProps {
  productId: number;
  user?: { email: string, tokenStatus: string, roles?: string[], id?: number } | null;
  onReviewSubmitted?: () => void;
}

export default function ReviewList({ productId, user, onReviewSubmitted }: ReviewListProps) {
  const [canReview, setCanReview] = useState(false);
  const [checkingPurchase, setCheckingPurchase] = useState(true);
  const [pendingReview, setPendingReview] = useState<Review | null>(null);
  const [reviews, setReviews] = useState<Review[]>([]);
  const [loading, setLoading] = useState(true);
  const [page, setPage] = useState(0);
  const [hasMore, setHasMore] = useState(true);
  const [hasReviewed, setHasReviewed] = useState<boolean | null>(null); // null = checking, true = reviewed, false = not reviewed

  // Helper to check if user is admin
  const isAdmin = user?.roles?.includes('ADMIN');

  // Admin moderation handlers
  const handleApprove = async (reviewId: number) => {
    try {
      await adminApproveReview(reviewId);
      setLoading(true);
      fetchReviews(productId, 0)
        .then(data => setReviews(data))
        .finally(() => setLoading(false));
    } catch (err) {
      alert('Failed to approve review');
    }
  };

  const handleReject = async (reviewId: number) => {
    const reason = prompt('Reason for rejection:');
    if (!reason) return;
    try {
      await adminRejectReview(reviewId, reason);
      setLoading(true);
      fetchReviews(productId, 0)
        .then(data => setReviews(data))
        .finally(() => setLoading(false));
    } catch (err) {
      alert('Failed to reject review');
    }
  };

  // Mask name utility
  function maskName(name: string): string {
    if (!name) return '';
    const parts = name.split(' ');
    return parts
      .map(part => part[0] + '*'.repeat(Math.max(0, part.length - 1)))
      .join(' ');
  }

  // Fetch reviews for product
  useEffect(() => {
    setLoading(true);
    fetchReviews(productId, page)
      .then(data => {
        if (page === 0) {
          setReviews(data);
        } else {
          setReviews(prev => [...prev, ...data]);
        }
        setHasMore(data.length === 10);
      })
      .catch(error => {
        console.error('Failed to fetch reviews:', error);
      })
      .finally(() => setLoading(false));
  }, [productId, page]);

  // Check if user can review (has purchased)
  useEffect(() => {
    if (!user) {
      setCanReview(false);
      setCheckingPurchase(false);
      return;
    }
    setCheckingPurchase(true);
    hasPurchasedProduct(productId)
      .then(setCanReview)
      .catch(() => setCanReview(false))
      .finally(() => setCheckingPurchase(false));
  }, [user, productId]);

  // If user can review, check whether they've already submitted a review
  useEffect(() => {
    if (!user || !canReview) {
      setHasReviewed(false);
      return;
    }
    let mounted = true;
    setHasReviewed(null); // start checking
    checkHasReviewed(productId)
      .then(result => { if (mounted) setHasReviewed(result); })
      .catch(err => {
        console.error('Error checking review status:', err);
        if (mounted) setHasReviewed(false);
      });
    return () => { mounted = false; };
  }, [user, canReview, productId]);

  const canVote = !!user;
  const handleVote = async (reviewId: number, helpful: boolean) => {
    if (!canVote) return;
    try {
      await fetchWithRefresh(`/api/reviews/${reviewId}/vote/${helpful ? 'helpful' : 'unhelpful'}`, {
        method: 'POST'
      });
      // Refresh reviews
      fetchReviews(productId, 0)
        .then(data => setReviews(data))
        .catch(error => console.error('Failed to fetch reviews:', error));
    } catch (error) {
      console.error('Failed to vote:', error);
    }
  };

  const formatDate = (dateString: string) => {
    const date = new Date(dateString);
    const now = new Date();
    const diff = Math.floor((now.getTime() - date.getTime()) / (1000 * 60 * 60 * 24));
    if (diff === 0) return 'Today';
    if (diff === 1) return 'Yesterday';
    if (diff < 7) return `${diff} days ago`;
    return date.toLocaleDateString('en-US', {
      year: 'numeric',
      month: 'long',
      day: 'numeric'
    });
  };

  if (loading && page === 0) {
    return <div className="loading">Loading reviews...</div>;
  }

  // Review submission handler
  const handleReviewSubmit = async (rating: number, comment: string, anonymous: boolean) => {
    const review = await createReview({ productId, rating, comment, anonymous });
    if (review.status === 'PENDING') {
      setPendingReview(review);
    }
    onReviewSubmitted?.();
    // Mark as reviewed after successful submission
    setHasReviewed(true);
    setPage(0);
    setLoading(true);
    fetchReviews(productId, 0)
      .then(data => setReviews(data))
      .finally(() => setLoading(false));
  };

  if (reviews.length === 0) {
    return (
      <div className={styles.noReviews}>
        No reviews yet. {user ? (canReview ? 'Be the first to review this product!' : 'You must purchase this product to leave a review.') : 'Sign in and purchase to leave a review.'}
        {checkingPurchase || hasReviewed === null ? (
          <div>Checking purchase status...</div>
        ) : user && canReview && hasReviewed === false ? (
          <ReviewForm
            productId={productId}
            onSubmit={(rating, comment, anonymous) => handleReviewSubmit(rating, comment, anonymous)}
          />
        ) : user && hasReviewed === true ? (
          <div className={styles.alreadyReviewedMessage}>
            ✓ You've already reviewed this product
          </div>
        ) : null}
        {pendingReview && (
          <div className={styles.pendingReview}>
            <h4>Your review is pending moderation:</h4>
            <StarRating rating={pendingReview.rating} readonly size="small" />
            <p>{pendingReview.comment}</p>
            <span className={styles.pendingStatus}>Pending</span>
          </div>
        )}
      </div>
    );
  }

  return (
    <div className={styles.reviewList}>
      <h3 className={styles.heading}>Customer Reviews ({reviews.length})</h3>
      {checkingPurchase || hasReviewed === null ? (
        <div>Checking purchase status...</div>
      ) : user && canReview && hasReviewed === false ? (
        <ReviewForm
          productId={productId}
          onSubmit={(rating, comment, anonymous) => handleReviewSubmit(rating, comment, anonymous)}
        />
      ) : user && hasReviewed === true ? (
        <div className={styles.alreadyReviewedMessage}>
          ✓ You've already reviewed this product
        </div>
      ) : null}
      {pendingReview && (
        <div className={styles.pendingReview}>
          <h4>Your review is pending moderation:</h4>
          <StarRating rating={pendingReview.rating} readonly size="small" />
          <p>{pendingReview.comment}</p>
          <span className={styles.pendingStatus}>Pending</span>
        </div>
      )}
      {reviews.map(review => {
        const isUserOwnReview = user && user.id && review.userId === user.id;
        return (
          <div key={review.id} className={`${styles.reviewCard} ${isUserOwnReview ? styles.userOwnReview : ''}`}>
            <div className={styles.reviewHeader}>
              <div>
                <div className={styles.reviewerName}>
                  {!review.anonymous ? (
                    <Image
                      src={review.userProfilePicture || '/images/default-avatar.svg'}
                      alt={review.userName}
                      className={styles.avatar}
                      width={40}
                      height={40}
                      style={{ borderRadius: '50%' }}
                    />
                  ) : null}
                  <span>
                    {review.anonymous
                      ? 'Anonymous'
                      : maskName(review.userName)}
                  </span>
                  {review.verifiedPurchase && <span className={styles.verifiedBadge} title="Verified Purchase">✓ Verified</span>}
                  {isUserOwnReview && <span className={styles.userOwnReviewBadge} title="This is your review">Your Review</span>}
                </div>
                <StarRating rating={review.rating} readonly size="small" />
              </div>
              <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
                {review.productThumbnailUrl ? (
                  <Image src={review.productThumbnailUrl} alt={review.productName} className={styles.productThumb} width={40} height={40} />
                ) : null}
                <span className={styles.reviewDate} title={new Date(review.createdAt).toLocaleString()}>{formatDate(review.createdAt)}</span>
              </div>
            </div>

            {review.comment && <p className={styles.reviewComment}>{review.comment}</p>}

            {/* Admin moderation controls for pending reviews */}
            {isAdmin && review.status === 'PENDING' && (
              <div className={styles.adminModeration}>
                <button onClick={() => handleApprove(review.id)} className={styles.btnApprove}>Approve</button>
                <button onClick={() => handleReject(review.id)} className={styles.btnReject}>Reject</button>
              </div>
            )}

            <div className={styles.reviewFooter}>
              <span className={styles.helpfulText}>Was this helpful?</span>
              <button onClick={() => handleVote(review.id, true)} className={styles.voteBtn} disabled={!canVote}>
                👍 Helpful ({review.helpfulVotes})
              </button>
              <button onClick={() => handleVote(review.id, false)} className={styles.voteBtn} disabled={!canVote}>
                👎 Not Helpful ({review.unhelpfulVotes})
              </button>
              {!user && <span className={styles.voteHint}>Sign in to vote</span>}
              {user && !canVote && <span className={styles.voteHint}>You must not have purchased to vote</span>}
            </div>
          </div>
        );
      })}
      {hasMore && (
        <button onClick={() => setPage(p => p + 1)} className={styles.loadMore}>
          {loading ? 'Loading...' : 'Load More Reviews'}
        </button>
      )}
    </div>
  );
}
