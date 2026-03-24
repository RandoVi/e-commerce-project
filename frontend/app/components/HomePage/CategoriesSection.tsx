"use client";

import { useState, useEffect } from "react";
import Link from "next/link";
import Image from "next/image";
import styles from "./CategoriesSection.module.css";
import { ProductCategoryDTO } from "../../types/types";
import { fetchCategories } from "../../services/productService";

// Category images mapping - you can customize these
const categoryImages: { [key: string]: string } = {
    "Camping & Hiking": "/api/files/372-400x400.jpg",
    "Climbing": "/api/files/510-400x400.jpg",
    "Cycling": "/api/files/521-400x400.jpg",
    "Running": "/api/files/599-400x400.jpg",
    "Swimming": "/api/files/641-400x400.jpg",
    "Skiing": "/api/files/645-400x400.jpg",
    "Surfing": "/api/files/701-400x400.jpg",
    "Fishing": "/api/files/803-400x400.jpg",
};

export default function CategoriesSection() {
    const [categories, setCategories] = useState<ProductCategoryDTO[]>([]);
    const [isLoading, setIsLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);

    useEffect(() => {
        const loadCategories = async () => {
            try {
                setIsLoading(true);
                const data = await fetchCategories();
                setCategories(data || []);
            } catch (err) {
                setError("Failed to load categories");
                console.error(err);
            } finally {
                setIsLoading(false);
            }
        };

        loadCategories();
    }, []);

    if (isLoading) {
        return (
            <section className={styles.section}>
                <div className={styles.container}>
                    <h2>Shop by Category</h2>
                    <div className={styles.categoriesGrid}>
                        {[...Array(6)].map((_, i) => (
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
                    <h2>Shop by Category</h2>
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
                        <h2>Shop by Category</h2>
                        <p>Browse our collection by sport and activity</p>
                    </div>
                </div>

                <div className={styles.categoriesGrid}>
                    {categories.map((category) => {

                        // Prefer backend-served image by slug, fallback to mapping
                        const imageUrl = category.slug
                            ? `/api/files/${category.slug}-400x400.jpg`
                            : (categoryImages[category.name]);

                        return (
                            <Link
                                key={category.id}
                                href={`/shop?categoryId=${category.id}`}
                                className={styles.categoryCard}
                            >
                                <div className={styles.imageContainer}>
                                    <Image
                                        src={imageUrl}
                                        alt={category.name}
                                        fill
                                        sizes="(max-width: 640px) 50vw, (max-width: 1024px) 33vw, 25vw"
                                        className={styles.categoryImage}
                                    />
                                    <div className={styles.overlay}></div>
                                </div>
                                <div className={styles.categoryInfo}>
                                    <h3>{category.name}</h3>
                                    <span className={styles.cta}>Shop Now →</span>
                                </div>
                            </Link>
                        );
                    })}
                </div>
            </div>
        </section>
    );
}
