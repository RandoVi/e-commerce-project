
import { FetchProductDTO } from "../../../types/types";
import Link from "next/link";
import { useAddToCart } from "../../../hooks/useAddToCart";
import styles from "./ProductListItem.module.css";
import ProductImage from "../../ProductImage/ProductImage";
import { getPrimaryImageUrl } from "../../../utilities/productImage";

function getPrimaryImage(product: FetchProductDTO): string | null {
  return getPrimaryImageUrl(product.images);
}

import React from "react";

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


type Props = { product: FetchProductDTO };

export default function ProductListItem({ product }: Props) {
  const imageUrl = getPrimaryImage(product);
  const { handleAddToCart, addingToCart, addedToCart } = useAddToCart();
  const isAdding = addingToCart === product.id;
  const isAdded = addedToCart === product.id;

  return (
    <Link href={`/shop/product/${product.id}`} className={styles.row} tabIndex={0}>
      <div className={styles.thumb}>
        {imageUrl ? (
          <ProductImage
            src={imageUrl}
            alt={product.name}
            width={48}
            height={48}
            className={styles.image}
            loading="lazy"
          />
        ) : (
          <div className={styles.placeholder}><span>No Image</span></div>
        )}
        {product.inStock === false && (
          <div className={styles.outOfStockBadge}>Out of Stock</div>
        )}
      </div>
      <div className={styles.details}>
        <div className={styles.topLine}>
          <span className={styles.name}>{product.name}</span>
        </div>
        <div className={styles.metaLine}>
          {product.brandName && <span className={styles.brand}>{product.brandName}</span>}
          {product.categoryName && <span className={styles.category}>{product.categoryName}</span>}
          {product.productTypeNames && product.productTypeNames.length > 0 && (
            <span className={styles.types}>{product.productTypeNames.slice(0, 2).join(", ")}{product.productTypeNames.length > 2 && "..."}</span>
          )}
          {product.rating != null && (
            <span className={styles.rating}>
              {renderStars(product.rating)}
              <span className={styles.ratingValue}>{typeof product.rating === "number" ? product.rating.toFixed(1) : ""}</span>
              {product.reviewCount !== undefined && product.reviewCount > 0 && (
                <span className={styles.reviewCount}>({product.reviewCount})</span>
              )}
            </span>
          )}
        </div>
      </div>
      <div className={styles.actions} onClick={e => e.stopPropagation()} onFocus={e => e.stopPropagation()}>
        {product.price !== undefined && (
          <span className={styles.price}>${product.price.toFixed(2)}</span>
        )}
        <button
          className={styles.addToCartBtn + (isAdded ? ' ' + styles.added : '')}
          disabled={product.inStock === false || isAdding}
          tabIndex={0}
          onClick={e => handleAddToCart(e, product.id, 1)}
        >
          {product.inStock === false
            ? "Out of Stock"
            : isAdding
              ? "Adding..."
              : isAdded
                ? "✓ Added!"
                : "Add to cart"}
        </button>
      </div>
    </Link>
  );
}
