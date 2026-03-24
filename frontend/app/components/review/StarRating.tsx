"use client";
import styles from './StarRating.module.css';

import { useState } from 'react';

interface StarRatingProps {
    rating: number;
    onRatingChange?: (rating: number) => void;
    readonly?: boolean;
    size?: 'small' | 'medium' | 'large';
}

export default function StarRating({ rating, onRatingChange, readonly = false, size = 'medium' }: StarRatingProps) {
    const [hoverRating, setHoverRating] = useState(0);

    const sizeClasses = {
      small: styles.small,
      medium: styles.medium,
      large: styles.large
    };

    const handleClick = (value: number) => {
        if (!readonly && onRatingChange) {
            onRatingChange(value);
        }
    };

    const displayRating = hoverRating || rating;

    return (
        <div className={`${styles.starRating} ${sizeClasses[size]}`}>
            {[1, 2, 3, 4, 5].map((star) => (
                <span
                    key={star}
                    className={
                        `${styles.star} ${star <= displayRating ? styles.filled : styles.empty} ${!readonly ? styles.interactive : ''}`
                    }
                    onClick={() => handleClick(star)}
                    onMouseEnter={() => !readonly && setHoverRating(star)}
                    onMouseLeave={() => !readonly && setHoverRating(0)}
                >
                    ★
                </span>
            ))}
        </div>
    );
}
