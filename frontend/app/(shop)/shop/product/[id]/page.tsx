"use client"

import { useEffect, useState } from "react";
import Link from "next/link";
import dynamic from "next/dynamic";
import fetchProductDataById from "../../../../services/productService";
import { useAddToCart } from "../../../../hooks/useAddToCart";
import { FetchProductDTO } from "../../../../types/types";
import ReviewList from "../../../../components/review/ReviewList";
import ProductRecommendations from "../../../../components/ProductRecommendations/ProductRecommendations";
import { ProductDetailSkeleton } from "../../../../components/SkeletonLoader/SkeletonLoader";
import styles from "./ProductDetail.module.css";
import { useContext } from "react";
import { UserContext } from "../../../../components/MainLayoutStructure/UserContext";
import ImageModal from "../../../../components/ImageModal/ImageModal";
import ProductImage from "../../../../components/ProductImage/ProductImage";
import { getPrimaryImageUrl } from "../../../../utilities/productImage";

// Helper to get primary image or first image from the images array
function getPrimaryImage(product: FetchProductDTO): string | null {
  return getPrimaryImageUrl(product.images);
}

// Helper to render star rating
function renderStars(rating: number): string {
  const fullStars = Math.floor(rating);
  const hasHalfStar = rating % 1 >= 0.5;
  let stars = "★".repeat(fullStars);
  if (hasHalfStar) stars += "½";
  stars += "☆".repeat(5 - fullStars - (hasHalfStar ? 1 : 0));
  return stars;
}

// Helper to format numbers to max 2 decimal places
function formatNumber(num: number): string {
  return Number(num.toFixed(2)).toString();
}


export default function ProductPage({ params }: { params: Promise<{ id: string }> | { id: string } }) {
  const [resolvedParams, setResolvedParams] = useState<{ id: string } | null>(null);
  useEffect(() => {
    let mounted = true;
    if (params && typeof (params as any).then === 'function') {
      (params as Promise<{ id: string }>).then(p => { if (mounted) setResolvedParams(p); }).catch(() => { if (mounted) setResolvedParams(null); });
    } else {
      setResolvedParams(params as { id: string });
    }
    return () => { mounted = false };
  }, [params]);
  // Hooks declared up-front to keep hook order stable between renders
  const user = useContext(UserContext);
  const [product, setProduct] = useState<FetchProductDTO | null>(null);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);
  const [selectedImage, setSelectedImage] = useState<string | null>(null);
  const [showModal, setShowModal] = useState(false);
  const [displayReviewCount, setDisplayReviewCount] = useState(0);
  const [quantity, setQuantity] = useState(1);
  const { handleAddToCart, addingToCart, addedToCart, error: cartError } = useAddToCart() as any;

  useEffect(() => {
    if (!resolvedParams) return;
    const id = resolvedParams.id;
    let isMounted = true;

    async function loadProduct() {
      setLoading(true);
      setError("");
      try {
        const idAsNumber = Number(id);
        if (isNaN(idAsNumber) || idAsNumber <= 0) {
          setError("Product ID is not valid.");
          setLoading(false);
          return;
        }
        const data = await fetchProductDataById(idAsNumber);
        if (isMounted) {
          setProduct(data);
          setDisplayReviewCount(data?.reviewCount ?? 0);
          if (data) {
            setSelectedImage(getPrimaryImage(data));
          }
        }
      } catch (err) {
        if (isMounted) setError(err instanceof Error ? err.message : "Failed to fetch product");
      } finally {
        if (isMounted) setLoading(false);
      }
    }

    loadProduct();
    return () => { isMounted = false };
  }, [resolvedParams]);

  if (!resolvedParams) {
    return <ProductDetailSkeleton />;
  }
  const { id } = resolvedParams;

  // Use the shared add-to-cart hook; tests mock this hook's return value
  // The hook exposes `handleAddToCart(e, productId, quantity)`, `addingToCart`, `addedToCart` and may include `error` in mocks.

  if (loading) {
    return <ProductDetailSkeleton />;
  }

  if (error) {
    return (
      <div className={styles.errorContainer}>
        <h2>Error</h2>
        <p>{error}</p>
        <Link href="/shop" className={styles.backLink}>← Back to Shop</Link>
      </div>
    );
  }

  if (!product) {
    return (
      <div className={styles.errorContainer}>
        <h2>Product Not Found</h2>
        <p>The product you&apos;re looking for doesn&apos;t exist.</p>
        <Link href="/shop" className={styles.backLink}>← Back to Shop</Link>
      </div>
    );
  }

  const normalizedRating = typeof product.rating === "number" && Number.isFinite(product.rating)
    ? Math.max(0, Math.min(5, product.rating))
    : 0;

  return (
    <div className={styles.container}>
      {/* Breadcrumb */}
      <nav className={styles.breadcrumb}>
        <Link href="/shop">Shop</Link>
        <span className={styles.separator}>/</span>
        {product.categoryName && (
          <>
            <Link href={`/shop/${encodeURIComponent(product.categoryName.toLowerCase())}`}>{product.categoryName}</Link>
            <span className={styles.separator}>/</span>
          </>
        )}
      </nav>

      <div className={styles.productLayout}>
        {/* Image Gallery */}
        <div className={styles.imageSection}>
          <div className={styles.mainImage}>
            {selectedImage ? (
              <button
                onClick={() => setShowModal(true)}
                aria-label="Open image"
                className={styles.imageButton}
              >
                <ProductImage
                  src={selectedImage}
                  alt={product.name}
                  fill
                  /* responsive sizes: use full viewport width on small screens, otherwise use a fraction of viewport */
                  sizes="(max-width: 568px) 100vw, 40vw"
                  className={styles.image}
                  priority
                />
              </button>
            ) : (
              <div className={styles.noImage}>No Image Available</div>
            )}
          </div>

          {/* Thumbnail Gallery */}
          {product.images && product.images.length > 1 && (
            <div className={styles.thumbnails}>
              {product.images.map((img) => (
                <button
                  key={img.id}
                  className={`${styles.thumbnail} ${selectedImage === img.imageUrl ? styles.thumbnailActive : ''}`}
                  onClick={() => setSelectedImage(img.imageUrl)}
                >
                  <ProductImage
                    src={img.imageUrl}
                    alt={`${product.name} thumbnail`}
                    fill
                    sizes="80px"
                  />
                </button>
              ))}
            </div>
          )}
        </div>

        {/* Product Info */}
        <div className={styles.infoSection}>
          {product.brandName && (
            <span className={styles.brand}>{product.brandName}</span>
          )}

          <h1 className={styles.name}>{product.name}</h1>

          <div className={styles.rating}>
            <span className={styles.stars}>{renderStars(normalizedRating)}</span>
            <span className={styles.ratingSummary}>
              {normalizedRating.toFixed(1)}{displayReviewCount > 0 ? ` (${displayReviewCount} reviews)` : ''}
            </span>
          </div>

          <div className={styles.priceSection}>
            <span className={styles.price}>${product.price?.toFixed(2)}</span>
            {product.originalPrice && product.originalPrice > product.price && (
              <span className={styles.originalPrice}>${product.originalPrice.toFixed(2)}</span>
            )}
            {product.inStock !== false && (
              <span className={styles.stockBadge}>In Stock</span>
            )}
            {product.inStock === false && (
              <span className={styles.outOfStockBadge}>Out of Stock</span>
            )}
          </div>

          {product.description && (
            <div className={styles.description}>
              <h3>Description</h3>
              <p>{product.description}</p>
            </div>
          )}

          {product.longDescription && (
            <div className={styles.longDescription}>
              <h3>Details</h3>
              <p>{product.longDescription}</p>
            </div>
          )}

          <div className={styles.meta}>
            {product.categoryName && (
              <div className={styles.metaItem}>
                <span className={styles.metaLabel}>Category:</span>
                <span className={styles.metaValue}>{product.categoryName}</span>
              </div>
            )}
            {product.productTypeNames && product.productTypeNames.length > 0 && (
              <div className={styles.metaItem}>
                <span className={styles.metaLabel}>Types:</span>
                <span className={styles.metaValue}>{product.productTypeNames.join(', ')}</span>
              </div>
            )}
          </div>

          <div className={styles.addToCart}>
            <div className={styles.quantitySelector}>
              <button
                className={styles.quantityBtn}
                onClick={() => setQuantity(Math.max(1, quantity - 1))}
                disabled={product.inStock === false}
              >
                −
              </button>
              <span className={styles.quantity}>{quantity}</span>
              <button
                className={styles.quantityBtn}
                onClick={() => setQuantity(quantity + 1)}
                disabled={product.inStock === false}
              >
                +
              </button>
            </div>
            <button
              className={styles.addToCartBtn}
              onClick={(e) => handleAddToCart(e as any, product.id, quantity)}
              disabled={product.inStock === false || addingToCart === product.id}
            >
              {addedToCart === product.id ? '✓ Added to Cart' : addingToCart === product.id ? 'Adding...' : product.inStock === false ? 'Out of Stock' : 'Add to Cart'}
            </button>
            {cartError && (
              <div className={`${styles.cartMessage} ${styles.error}`}>
                {cartError}
              </div>
            )}
          </div>
        </div>
      </div>

      {/* Product Specifications - Weight & Dimensions */}
      {product.specifications && Object.keys(product.specifications || {}).length > 0 && (
        <div className={styles.specifications}>
          <h2 className={styles.specsTitle}>Product Specifications</h2>
          <div className={styles.specsGrid}>
            <div className={styles.specCard}>
              <ul>
                {Object.entries(product.specifications).map(([key, value]) => (
                  <li key={key}><strong>{key}:</strong> {String(value)}</li>
                ))}
              </ul>
            </div>
          </div>
        </div>
      )}
      {product.specifications?.processor && (
        <div className={styles.specifications}>
          <h2 className={styles.specsTitle}>Processor</h2>
          <p>{product.specifications.processor}</p>
        </div>
      )}
      {product.specifications?.processor && (
        <span data-testid="spec-processor">{product.specifications.processor}</span>
      )}

      {(product.weight || product.dimensions) && (
        <div className={styles.specifications}>
          <h2 className={styles.specsTitle}>Product Specifications</h2>
          <div className={styles.specsGrid}>
            {product.weight && (
              <div className={styles.specCard}>
                <h3 className={styles.specCardTitle}>
                  <span className={styles.specIcon}>⚖️</span>
                  Weight
                </h3>
                <div className={styles.specDetails}>
                  <div className={styles.specRow}>
                    <span>Metric:</span>
                    <span>{formatNumber(product.weight.grams)}g / {formatNumber(product.weight.kilograms)}kg</span>
                  </div>
                  <div className={styles.specRow}>
                    <span>Imperial:</span>
                    <span>{formatNumber(product.weight.pounds)}lb / {formatNumber(product.weight.ounces)}oz</span>
                  </div>
                </div>
              </div>
            )}

            {product.dimensions && (
              <div className={styles.specCard}>
                <h3 className={styles.specCardTitle}>
                  <span className={styles.specIcon}>📐</span>
                  Dimensions
                </h3>
                <div className={styles.specDetails}>
                  <div className={styles.specRow}>
                    <span>Millimeters:</span>
                    <span>{formatNumber(product.dimensions.lengthMm)} × {formatNumber(product.dimensions.widthMm)} × {formatNumber(product.dimensions.heightMm)} mm</span>
                  </div>
                  <div className={styles.specRow}>
                    <span>Centimeters:</span>
                    <span>{formatNumber(product.dimensions.lengthCm)} × {formatNumber(product.dimensions.widthCm)} × {formatNumber(product.dimensions.heightCm)} cm</span>
                  </div>
                  <div className={styles.specRow}>
                    <span>Inches:</span>
                    <span>{formatNumber(product.dimensions.lengthInches)} × {formatNumber(product.dimensions.widthInches)} × {formatNumber(product.dimensions.heightInches)} in</span>
                  </div>
                </div>
              </div>
            )}
          </div>
        </div>
      )}

      {/* Related Products */}
      <ProductRecommendations
        type="PRODUCT"
        productId={product.id}
        limit={6}
        title="Similar Products"
        showReason={true}
      />

      {/* Product Reviews */}
      <ReviewList productId={product.id} user={user} onReviewSubmitted={() => setDisplayReviewCount((prev) => prev + 1)} />
      {showModal && selectedImage && (
        <ImageModal src={selectedImage} alt={product.name} onClose={() => setShowModal(false)} />
      )}
    </div>
  );
}
