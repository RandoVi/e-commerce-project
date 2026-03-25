"use client";

import { useState } from "react";
import Link from "next/link";
import Image from "next/image";
import { FetchProductDTO, ProductImageDTO } from "../../../types/types";
import { addToCart } from "../../../services/cartService";
import styles from "./ProductCard.module.css";

// Helper to get primary image or first image from the images array
function getPrimaryImage(product: FetchProductDTO): string | null {
  if (!product.images || product.images.length === 0) return null;
  const primary = product.images.find((img: ProductImageDTO) => img.isPrimary);
  return primary ? primary.imageUrl : product.images[0].imageUrl;
}

// Helper to render star rating
// Helper to render star rating visually like ProductListItem
function renderStars(rating: number | undefined) {
  if (rating === undefined || rating === null) return null;
  const fullStars = Math.floor(rating);
  const hasHalfStar = rating % 1 >= 0.5;
  const totalStars = 5;
  const stars = [];
  for (let i = 0; i < fullStars; i++) {
    stars.push(<span key={"star-full-" + i} aria-label="Full star" className={styles.starFull}>★</span>);
  }
  if (hasHalfStar) {
    stars.push(
      <span key="star-half" aria-label="Half star" className={styles.starHalf}>
        <span className={styles.starHalfIcon}>★</span>
        <span className={styles.starHalfIconOverlay}></span>
      </span>
    );
  }
  for (let i = fullStars + (hasHalfStar ? 1 : 0); i < totalStars; i++) {
    stars.push(<span key={"star-empty-" + i} aria-label="Empty star" className={styles.starEmpty}>★</span>);
  }
  return <span className={styles.starsRow}>{stars}</span>;
}

export default function ProductCard({ product }: { product: FetchProductDTO }) {
  const imageUrl = getPrimaryImage(product);
  const [adding, setAdding] = useState(false);
  const [added, setAdded] = useState(false);

  const handleQuickAdd = async (e: React.MouseEvent) => {
    e.preventDefault();
    e.stopPropagation();

    if (product.inStock === false || adding) return;

    setAdding(true);
    try {
      await addToCart(product.id, 1);
      setAdded(true);
      setTimeout(() => setAdded(false), 2000);
    } catch (err) {
      console.error("Failed to add to cart:", err);
    } finally {
      setAdding(false);
    }
  };

  return (
    <Link href={`/shop/product/${product.id}`} className={styles.card}>
      {/* Product Image */}
      <div className={styles.imageContainer}>
        {imageUrl ? (
          <Image
            src={imageUrl}
            alt={product.name}
            className={styles.image}
            fill
            sizes="(max-width: 768px) 100vw, (max-width: 1200px) 50vw, 33vw"
            loading="lazy"
          />
        ) : (
          <div className={styles.placeholder}>
            <span>No Image</span>
          </div>
        )}

        {/* Stock Badge */}
        {product.inStock === false && (
          <div className={styles.outOfStockBadge}>Out of Stock</div>
        )}

      </div>

      {/* Product Info */}
      <div className={styles.info}>
        {/* Brand */}
        {product.brandName && (
          <span className={styles.brand}>{product.brandName}</span>
        )}

        {/* Name */}
        <h3 className={styles.name}>{product.name}</h3>

        {/* Rating & Reviews */}
        {product.rating !== undefined && product.rating !== null && (
          <div className={styles.rating}>
            {renderStars(product.rating)}
            <span className={styles.ratingValue}>{product.rating.toFixed(1)}</span>
            {product.reviewCount !== undefined && product.reviewCount > 0 && (
              <span className={styles.reviewCount}>(
                {product.reviewCount} {product.reviewCount === 1 ? 'review' : 'reviews'}
                )</span>
            )}
          </div>
        )}

        {/* Category & Types */}
        <div className={styles.meta}>
          {product.categoryName && (
            <span className={styles.category}>{product.categoryName}</span>
          )}
          {product.productTypeNames && product.productTypeNames.length > 0 && (
            <span className={styles.types}>
              {product.productTypeNames.slice(0, 2).join(", ")}
              {product.productTypeNames.length > 2 && "..."}
            </span>
          )}
        </div>

        {/* Price */}
        {product.price !== undefined && (
          <div className={styles.priceContainer}>
            <span className={styles.price}>
              ${product.price.toFixed(2)}
            </span>
            {product.inStock && (
              <span className={styles.inStock}>In Stock</span>
            )}
          </div>
        )}
      </div>
      {/* Quick Actions Overlay */}
      <div className={styles.overlay}>
        <button
          className={`${styles.quickAdd} ${added ? styles.added : ''}`}
          onClick={handleQuickAdd}
          disabled={product.inStock === false || adding}
        >
          {adding ? "Adding..." : added ? "✓ Added!" : product.inStock === false ? "Out of Stock" : "Add to cart"}
        </button>
      </div>
    </Link>
  );
}