
"use client";
import styles from './admin.module.css';
import { useEffect, useState } from 'react';
import Link from 'next/link';
import { getPendingReviews, approveReview, rejectReview, deleteReview, AdminReview } from '../../../services/adminService';

export default function AdminReviewsPage() {
    const [reviews, setReviews] = useState<AdminReview[]>([]);
    const [loading, setLoading] = useState(true);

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

    if (loading) return <div className={styles.loading}>Loading...</div>;

    return (
        <div className={styles.adminContainer}>
            <div className={styles.headerWithBack}>
                <h1 className={styles.heading}>Review Moderation</h1>
                <Link href="/admin" className={styles.backButton}>← Back to Dashboard</Link>
            </div>
            {reviews.length === 0 ? (
                <p>No pending reviews to moderate.</p>
            ) : (
                <div className={styles.reviewsGrid}>
                    {reviews.map(review => (
                        <div key={review.id} className={styles.reviewCard}>
                            <div className={styles.reviewHeader}>
                                <span className={styles.productName}>{review.productName}</span>
                                <span className={styles.rating}>{'★'.repeat(review.rating)}</span>
                            </div>
                            <div className={styles.userInfo}>By: {review.userName}</div>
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
