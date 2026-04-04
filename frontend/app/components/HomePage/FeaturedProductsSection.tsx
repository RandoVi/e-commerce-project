"use client";

import { useState, useEffect } from "react";
import Link from "next/link";
import styles from "./FeaturedProductsSection.module.css";
import { FetchProductDTO } from "../../types/types";
import { fetchProducts } from "../../services/productService";
import { useAddToCart } from "../../hooks/useAddToCart";
import ProductImage from "../ProductImage/ProductImage";
import { getPrimaryImageUrl } from "../../utilities/productImage";

export default function FeaturedProductsSection() {
    const [products, setProducts] = useState<FetchProductDTO[]>([]);
    const [isLoading, setIsLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const { handleAddToCart, addingToCart, addedToCart } = useAddToCart();

    useEffect(() => {
        const loadFeaturedProducts = async () => {
            try {
                setIsLoading(true);
                const data = await fetchProducts({
                    pageSize: "8",
                    sort: "newest"
                });
                setProducts(data.content || []);
            } catch (err) {
                setError("Failed to load featured products");
                console.error(err);
            } finally {
                setIsLoading(false);
            }
        };

        loadFeaturedProducts();
    }, []);

    if (isLoading) {
        return (
            <section className={styles.section}>
                <div className={styles.container}>
                    <h2>Featured Products</h2>
                    <div className={styles.loadingGrid}>
                        {[...Array(8)].map((_, i) => (
                            <div key={i} className={styles.skeletonCard}></div>
                        ))}
                    </div>
                </div>
            </section>
        );
    }

    if (error) {
        return (
            <section className={styles.section}>
                <div className={styles.container}>
                    <h2>Featured Products</h2>
                    <p className={styles.error}>{error}</p>
                </div>
            </section>
        );
    }

    return (
        <section className={styles.section}>
            <div className={styles.container}>
                <div className={styles.header}>
                    <div>
                        <h2>Featured Products</h2>
                        <p>Discover our current favorites and customer picks</p>
                    </div>
                    <Link href="/shop" className={styles.viewAll}>
                        View All →
                    </Link>
                </div>

                <div className={styles.productGrid}>
                    {products.map((product) => {
                        const imageUrl = getPrimaryImageUrl(product.images);

                        return (
                            <div
                                key={product.id}
                                className={styles.productCard}
                            >
                                <Link
                                    href={`/shop/${product.id}`}
                                    className={styles.imageAndInfoWrapper}
                                >
                                    <div className={styles.imageWrapper}>
                                        {imageUrl ? (
                                            <ProductImage
                                                src={imageUrl}
                                                alt={product.name}
                                                fill
                                                sizes="(max-width: 640px) 100vw, (max-width: 1024px) 50vw, 25vw"
                                                className={styles.productImage}
                                            />
                                        ) : (
                                            <div className={styles.noImage}>No Image</div>
                                        )}
                                        {product.inStock === false && (
                                            <div className={styles.outOfStock}>Out of Stock</div>
                                        )}
                                    </div>

                                    <div className={styles.productInfo}>
                                        <div className={styles.categoryBrand}>
                                            <span className={styles.brand}>{product.brandName}</span>
                                        </div>

                                        <h3 className={styles.productName}>{product.name}</h3>

                                        <div className={styles.rating}>
                                            {product.rating && (
                                                <>
                                                    <span className={styles.stars}>
                                                        {[...Array(5)].map((_, i) => (
                                                            <span
                                                                key={i}
                                                                className={i < Math.round(product.rating || 0) ? styles.filledStar : styles.emptyStar}
                                                            >
                                                                ★
                                                            </span>
                                                        ))}
                                                    </span>
                                                    <span className={styles.reviewCount}>
                                                        ({product.reviewCount || 0})
                                                    </span>
                                                </>
                                            )}
                                        </div>

                                        <p className={styles.description}>
                                            {product.description && product.description.length > 60
                                                ? product.description.substring(0, 60) + "..."
                                                : product.description}
                                        </p>

                                        <div className={styles.footer}>
                                            <span className={styles.price}>${product.price.toFixed(2)}</span>
                                        </div>
                                    </div>
                                </Link>

                                <button
                                    className={`${styles.addToCart} ${addedToCart === product.id ? styles.addedToCart : ''}`}
                                    onClick={(e) => handleAddToCart(e, product.id, 1)}
                                    disabled={addingToCart === product.id || product.inStock === false}
                                >
                                    {addedToCart === product.id ? '✓ Added!' : addingToCart === product.id ? 'Adding...' : 'Add to Cart'}
                                </button>
                            </div>
                        );
                    })}
                </div>
            </div>
        </section>
    );
}
