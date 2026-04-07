"use client";
import styles from './ReviewForm.module.css';

import { useState } from 'react';
import StarRating from './StarRating';

interface ReviewFormProps {
    productId: number;
    onSubmit: (rating: number, comment: string, anonymous: boolean) => Promise<void>;
}

export default function ReviewForm({ productId, onSubmit }: ReviewFormProps) {
    const [rating, setRating] = useState(0);
    const [comment, setComment] = useState('');
    const [anonymous, setAnonymous] = useState(false);
    const [isSubmitting, setIsSubmitting] = useState(false);
    const [error, setError] = useState('');

    const containsClearlyMaliciousText = (value: string) => {
        const normalized = value.toLowerCase();
        const suspiciousPatterns = [
            '<script',
            'javascript:',
            'onerror=',
            'onload=',
            'drop table',
            'union select',
            '../',
            'http://',
            'https://'
        ];
        return suspiciousPatterns.some((pattern) => normalized.includes(pattern));
    };

    const handleSubmit = async (e: React.FormEvent) => {
        e.preventDefault();
        setError('');

        if (rating === 0) {
            setError('Please select a rating');
            return;
        }

        if (containsClearlyMaliciousText(comment)) {
            setError('Review contains disallowed content. Please revise your text.');
            return;
        }

        setIsSubmitting(true);
        try {
            await onSubmit(rating, comment, anonymous);
            setRating(0);
            setComment('');
            setAnonymous(false);
        } catch (err: any) {
            setError(err.message || 'Failed to submit review');
        } finally {
            setIsSubmitting(false);
        }
    };

    return (
        <form onSubmit={handleSubmit} className={styles.reviewForm}>
            <h3 className={styles.heading}>Write a Review</h3>
            <label className={styles.anonymousCheckbox}>
                <input
                    type="checkbox"
                    checked={anonymous}
                    onChange={e => setAnonymous(e.target.checked)}
                />
                Submit as anonymous
            </label>

            <div className={styles.ratingSection}>
                <label className={styles.label}>Your Rating *</label>
                <StarRating rating={rating} onRatingChange={setRating} size="large" />
            </div>

            <div className={styles.commentSection}>
                <label htmlFor="comment" className={styles.label}>Your Review (Optional)</label>
                <textarea
                    id="comment"
                    value={comment}
                    onChange={(e) => setComment(e.target.value)}
                    placeholder="Share your thoughts about this product..."
                    maxLength={1000}
                    rows={5}
                    className={styles.textarea}
                />
                <span className={styles.charCount}>{comment.length}/1000</span>
            </div>

            {error && <div className={styles.errorMessage}>{error}</div>}

            <button type="submit" disabled={isSubmitting} className={styles.submitBtn}>
                {isSubmitting ? 'Submitting...' : 'Submit Review'}
            </button>
        </form>
    );
}
