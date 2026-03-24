"use client";
import styles from './page.module.css';
import { fetchWithRefresh } from '../../services/fetchWithRefresh';

import { Suspense } from 'react';
import { useSearchParams } from 'next/navigation';
import { useState, useEffect } from 'react';
import Link from 'next/link';
import Image from 'next/image';
import { SearchResultsSkeleton } from '../../components/SkeletonLoader/SkeletonLoader';

interface Product {
  id: number;
  name: string;
  description: string;
  price: number;
  imageUrl: string;
  rating: number;
  reviewCount: number;
  brand: string;
  category: {
    id: number;
    name: string;
  };
}

function SearchResults() {
  const searchParams = useSearchParams();
  const query = searchParams.get('q') || '';

  const [products, setProducts] = useState<Product[]>([]);
  const [loading, setLoading] = useState(true);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);

  useEffect(() => {
    const fetchResults = async () => {
      setLoading(true);
      try {
        const res = await fetchWithRefresh(`/api/search?q=${encodeURIComponent(query)}&page=${page}`);
        if (res.ok) {
          const data = await res.json();
          setProducts(data.content);
          setTotalPages(data.totalPages);
        }
      } catch (error) {
        console.error('Search failed:', error);
      } finally {
        setLoading(false);
      }
    };

    fetchResults();
  }, [query, page]);

  if (loading) {
    return <SearchResultsSkeleton />;
  }

  return (
    <div className={styles.container}>
      <h1 className={styles.heading}>
        {products.length === 0
          ? `No results found for "{query}"`
          : `Search Results for "{query}"`}
      </h1>

      {products.length > 0 ? (
        <>
          <div className={styles.productGrid}>
            {products.map((product) => (
              <Link href={`/shop/product/${product.id}`} key={product.id} className={styles.productCard}>
                <div className={styles.imageWrapper}>
                  {product.imageUrl ? (
                    <Image
                      src={product.imageUrl}
                      alt={product.name}
                      fill
                      className={styles.productImage}
                    />
                  ) : (
                    <div className={styles.placeholderImage}>No Image</div>
                  )}
                </div>
                <div className={styles.productInfo}>
                  <span className={styles.brand}>{product.brand}</span>
                  <h3 className={styles.productName}>{product.name}</h3>
                  <div className={styles.rating}>
                    <span className={styles.stars}>{'★'.repeat(Math.round(product.rating))}</span>
                    <span className={styles.count}>({product.reviewCount})</span>
                  </div>
                  <div className={styles.price}>${product.price.toFixed(2)}</div>
                </div>
              </Link>
            ))}
          </div>

          {totalPages > 1 && (
            <div className={styles.pagination}>
              <button
                disabled={page === 0}
                onClick={() => setPage(p => p - 1)}
                className={styles.pageBtn}
              >
                Previous
              </button>
              <span className={styles.pageInfo}>Page {page + 1} of {totalPages}</span>
              <button
                disabled={page >= totalPages - 1}
                onClick={() => setPage(p => p + 1)}
                className={styles.pageBtn}
              >
                Next
              </button>
            </div>
          )}
        </>
      ) : (
        <div className={styles.noResults}>
          <p>Try checking your spelling or using different keywords.</p>
          <Link href="/shop" className={styles.browseBtn}>Browse All Products</Link>
        </div>
      )}
    </div>
  );
}

export default function SearchPage() {
  return (
    <Suspense fallback={<div>Loading search...</div>}>
      <SearchResults />
    </Suspense>
  );
}
