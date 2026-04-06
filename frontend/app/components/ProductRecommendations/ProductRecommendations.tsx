import React, { useEffect, useState } from 'react';
import Link from 'next/link';
import { useRecommendations, RecommendedProduct } from '../../hooks/useRecommendations';
import { useAddToCart } from '../../hooks/useAddToCart';
import styles from './ProductRecommendations.module.css';
import ProductImage from '../ProductImage/ProductImage';

/**
 * ProductRecommendations Props
 */
interface ProductRecommendationsProps {
    type: 'CART' | 'PRODUCT' | 'HISTORY' | 'TRENDING';
    productId?: number;
    userId?: number;
    cartProductIds?: number[];
    limit?: number;
    title?: string;
    showReason?: boolean;
    onProductClick?: (productId: number) => void;
}

/**
 * ProductRecommendations
 * 
 * Displays product recommendations based on:
 * - PRODUCT: Similar products (for product detail pages)
 * - CART: Complementary products (for shopping cart)
 * - HISTORY: Based on purchase history (for logged-in users)
 * - TRENDING: Popular products (fallback/homepage)
 * 
 * Features:
 * - Responsive grid layout
 * - Product cards with image, rating, price
 * - "Recommendation reason" badge
 * - Loading skeleton
 * - Error handling
 * - Links to product pages
 * 
 * @returns React component
 */
export const ProductRecommendations: React.FC<ProductRecommendationsProps> = ({
    type,
    productId,
    userId,
    cartProductIds,
    limit = 5,
    title,
    showReason = true,
    onProductClick,
}) => {
    const {
        recommendations,
        loading,
        error,
        getProductRecommendations,
        getCartRecommendations,
        getUserHistoryRecommendations,
        getTrendingRecommendations,
    } = useRecommendations();

    const [isLoading, setIsLoading] = useState(true);
    const { handleAddToCart, addingToCart, addedToCart } = useAddToCart();

    useEffect(() => {
        setIsLoading(true);

        const fetchRecommendations = async () => {
            try {
                switch (type) {
                    case 'PRODUCT':
                        if (productId) {
                            await getProductRecommendations(productId, limit);
                        }
                        break;
                    case 'CART':
                        if (cartProductIds && cartProductIds.length > 0) {
                            await getCartRecommendations(cartProductIds, limit);
                        } else {
                            await getTrendingRecommendations(limit);
                        }
                        break;
                    case 'HISTORY':
                        if (userId) {
                            await getUserHistoryRecommendations(userId, limit);
                        } else {
                            await getTrendingRecommendations(limit);
                        }
                        break;
                    case 'TRENDING':
                    default:
                        await getTrendingRecommendations(limit);
                        break;
                }
            } catch (err) {
                console.error('Error fetching recommendations:', err);
            } finally {
                setIsLoading(false);
            }
        };

        fetchRecommendations();
    }, [type, productId, userId, cartProductIds, limit, getProductRecommendations, getCartRecommendations, getUserHistoryRecommendations, getTrendingRecommendations]);

    // Default title based on type
    const displayTitle = title || {
        PRODUCT: 'Customers Also Viewed',
        CART: 'Frequently Bought Together',
        HISTORY: 'Based on Your Purchases',
        TRENDING: 'Trending Now',
    }[type];

    // Loading state
    if (isLoading) {
        return (
            <div className={styles.container}>
                <h3 className={styles.title}>{displayTitle}</h3>
                <div className={styles.grid}>
                    {Array.from({ length: 5 }).map((_, i) => (
                        <div key={i} className={styles.skeletonCard}>
                            <div className={styles.skeletonImage} />
                            <div className={styles.skeletonText} />
                            <div className={styles.skeletonText} />
                            <div className={styles.skeletonText} style={{ width: '60%' }} />
                        </div>
                    ))}
                </div>
            </div>
        );
    }

    // Error state
    if (error) {
        return (
            <div className={styles.container}>
                <h3 className={styles.title}>{displayTitle}</h3>
                <div className={styles.errorMessage}>
                    <p>Unable to load recommendations. Please try again later.</p>
                </div>
            </div>
        );
    }

    // Empty state
    if (!recommendations || recommendations.length === 0) {
        return null;
    }

    return (
        <div className={styles.container}>
            <h3 className={styles.title}>{displayTitle}</h3>

            <div className={styles.grid}>
                {recommendations.map((product: RecommendedProduct) => (
                    <div key={product.id} className={styles.cardWrapper}>
                        <Link
                            href={`/shop/product/${product.id}`}
                            onClick={() => onProductClick?.(product.id)}
                            className={styles.cardLink}
                        >
                            <div className={styles.card}>
                                {/* Product Image */}
                                <div className={styles.imageContainer}>
                                    <ProductImage
                                        src={product.imageUrl}
                                        alt={product.name}
                                        className={styles.image}
                                        width={220}
                                        height={220}
                                        style={{ objectFit: 'cover' }}
                                    />

                                    {/* Recommendation Badge */}
                                    {showReason && product.reason && (
                                        <div className={styles.reasonBadge}>{product.reason}</div>
                                    )}
                                </div>

                                {/* Product Info */}
                                <div className={styles.info}>
                                    <h4 className={styles.productName}>{product.name}</h4>

                                    {/* Rating */}
                                    {product.rating != null && (
                                        <div className={styles.ratingContainer}>
                                            <div className={styles.stars}>
                                                {renderStars(product.rating)}
                                            </div>
                                            <span className={styles.ratingValue}>
                                                {typeof product.rating === 'number' ? product.rating.toFixed(1) : ''}
                                            </span>
                                            {product.reviewCount && product.reviewCount > 0 && (
                                                <span className={styles.reviewCount}>
                                                    ({product.reviewCount})
                                                </span>
                                            )}
                                        </div>
                                    )}

                                    {/* Price */}
                                    <div className={styles.priceContainer}>
                                        <span className={styles.price}>${product.price.toFixed(2)}</span>
                                    </div>

                                    {/* Brand (optional) */}
                                    {product.brand && (
                                        <p className={styles.brand}>{product.brand}</p>
                                    )}
                                </div>

                                {/* View Details */}
                                <div className={styles.actionHint}>View Details</div>
                            </div>
                        </Link>

                        {/* Add to Cart Button - Outside Link */}
                        <button
                            className={`${styles.addToCartBtn} ${addedToCart === product.id ? styles.addedSuccess : ''}`}
                            onClick={(e) => handleAddToCart(e, product.id)}
                            disabled={addingToCart === product.id}
                            type="button"
                        >
                            {addingToCart === product.id ? (
                                <>
                                    <span className={styles.spinner}></span>
                                    Adding...
                                </>
                            ) : addedToCart === product.id ? (
                                '✓ Added to Cart'
                            ) : (
                                'Add to Cart'
                            )}
                        </button>
                    </div>
                ))}
            </div>
        </div>
    );
};

/**
 * Helper function to render star rating
 */
function renderStars(rating: number): string {
    const fullStars = Math.floor(rating);
    const hasHalfStar = rating % 1 !== 0;
    let stars = '★'.repeat(fullStars);
    if (hasHalfStar) {
        stars += '⯨';
    }
    stars += '☆'.repeat(5 - Math.ceil(rating));
    return stars;
}

export default ProductRecommendations;
