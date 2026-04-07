
"use client";
import styles from './admin.module.css';
import { useEffect, useState } from 'react';
import Link from 'next/link';
import { getPendingReviews, approveReview, rejectReview, deleteReview, AdminReview } from '../../../services/adminService';

export default function AdminReviewsPage() {
    const [reviews, setReviews] = useState<AdminReview[]>([]);
    const [loading, setLoading] = useState(true);
    const [searchTerm, setSearchTerm] = useState('');
    const [ratingFilter, setRatingFilter] = useState<'ALL' | '5' | '4' | '3' | '2' | '1'>('ALL');
    const [verifiedFilter, setVerifiedFilter] = useState<'ALL' | 'VERIFIED' | 'UNVERIFIED'>('ALL');
    const [sortBy, setSortBy] = useState<'newest' | 'oldest' | 'rating_desc' | 'rating_asc' | 'product_asc'>('newest');

    useEffect(() => {
        fetchReviews();
    }, []);

    const fetchReviews = async () => {
        try {
            const data = await getPendingReviews();
            setReviews(data.content || []);
        } catch (error) {
            console.error('Failed to fetch reviews', error);
        } finally {
            setLoading(false);
        }
    };

    const handleApproveReview = async (id: number) => {
        try {
            await approveReview(id);
            fetchReviews();
        } catch (error) {
            alert('Failed to approve review');
        }
    };

    const handleRejectReview = async (id: number) => {
        const reason = prompt('Reason for rejection:');
        if (!reason) return;
        try {
            await rejectReview(id, reason);
            fetchReviews();
        } catch (error) {
            alert('Failed to reject review');
        }
    };

    const handleDeleteReview = async (id: number) => {
        if (!confirm('Are you sure you want to delete this review?')) return;
        try {
            await deleteReview(id);
            fetchReviews();
        } catch (error) {
            alert('Failed to delete review');
        }
    };

    const displayedReviews = reviews
        .filter(review => {
            const query = searchTerm.trim().toLowerCase();
            const matchesSearch = !query
                || review.productName.toLowerCase().includes(query)
                || review.userName.toLowerCase().includes(query)
                || review.comment.toLowerCase().includes(query);
            const matchesRating = ratingFilter === 'ALL' || review.rating === Number(ratingFilter);
            const matchesVerified =
                verifiedFilter === 'ALL'
                || (verifiedFilter === 'VERIFIED' && review.verifiedPurchase)
                || (verifiedFilter === 'UNVERIFIED' && !review.verifiedPurchase);
            return matchesSearch && matchesRating && matchesVerified;
        })
        .sort((a, b) => {
            if (sortBy === 'newest') return new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime();
            if (sortBy === 'oldest') return new Date(a.createdAt).getTime() - new Date(b.createdAt).getTime();
            if (sortBy === 'rating_desc') return b.rating - a.rating;
            if (sortBy === 'rating_asc') return a.rating - b.rating;
            if (sortBy === 'product_asc') return a.productName.localeCompare(b.productName);
            return 0;
        });

    if (loading) return <div className={styles.loading}>Loading...</div>;

    return (
        <div className={styles.adminContainer}>
            <div className={styles.headerWithBack}>
                <h1 className={styles.heading}>Review Moderation Queue</h1>
                <Link href="/admin" className={styles.backButton}>← Back to Dashboard</Link>
            </div>
            <div className={styles.controls}>
                <input
                    type="text"
                    className={styles.filterInput}
                    placeholder="Search product, user, or comment"
                    value={searchTerm}
                    onChange={e => setSearchTerm(e.target.value)}
                />
                <select className={styles.filterSelect} value={ratingFilter} onChange={e => setRatingFilter(e.target.value as 'ALL' | '5' | '4' | '3' | '2' | '1')}>
                    <option value="ALL">All Ratings</option>
                    <option value="5">5 Stars</option>
                    <option value="4">4 Stars</option>
                    <option value="3">3 Stars</option>
                    <option value="2">2 Stars</option>
                    <option value="1">1 Star</option>
                </select>
                <select className={styles.filterSelect} value={verifiedFilter} onChange={e => setVerifiedFilter(e.target.value as 'ALL' | 'VERIFIED' | 'UNVERIFIED')}>
                    <option value="ALL">All Purchases</option>
                    <option value="VERIFIED">Verified Purchase</option>
                    <option value="UNVERIFIED">Unverified Purchase</option>
                </select>
                <select className={styles.filterSelect} value={sortBy} onChange={e => setSortBy(e.target.value as 'newest' | 'oldest' | 'rating_desc' | 'rating_asc' | 'product_asc')}>
                    <option value="newest">Sort: Newest</option>
                    <option value="oldest">Sort: Oldest</option>
                    <option value="rating_desc">Rating High-Low</option>
                    <option value="rating_asc">Rating Low-High</option>
                    <option value="product_asc">Product A-Z</option>
                </select>
            </div>
            {reviews.length === 0 ? (
                <p>No pending or reported reviews to moderate.</p>
            ) : displayedReviews.length === 0 ? (
                <p className={styles.noResults}>No reviews match the selected filters.</p>
            ) : (
                <div className={styles.reviewsGrid}>
                    {displayedReviews.map(review => (
                        <div key={review.id} className={styles.reviewCard}>
                            <div className={styles.reviewHeader}>
                                <span className={styles.productName}>{review.productName}</span>
                                <span className={styles.rating}>{'★'.repeat(review.rating)}</span>
                            </div>
                            <div className={styles.userInfo}>By: {review.userName}</div>
                            {(review.reportCount ?? 0) > 0 && (
                                <div className={styles.reportBadge}>Reported {review.reportCount} time{review.reportCount > 1 ? 's' : ''}</div>
                            )}
                            <p className={styles.comment}>{review.comment}</p>
                            <div className={styles.actions}>
                                <button onClick={() => handleApproveReview(review.id)} className={styles.btnApprove}>Approve</button>
                                <button onClick={() => handleRejectReview(review.id)} className={styles.btnReject}>Reject</button>
                                <button onClick={() => handleDeleteReview(review.id)} className={styles.btnDelete}>Delete</button>
                            </div>
                        </div>
                    ))}
                </div>
            )}
        </div>
    );
}
