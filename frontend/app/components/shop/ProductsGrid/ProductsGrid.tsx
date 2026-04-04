import { FetchProductDTO } from "../../../types/types";
import ProductCard from "../ProductCard/ProductCard";
import Link from "next/link";
import ProductListItem from "../ProductListItem/ProductListItem";
import styles from "./ProductsGrid.module.css";

export default function ProductsGrid({
  products,
  viewMode = 'grid',
  singleItemCentered = false,
}: {
  products: FetchProductDTO[];
  viewMode?: 'grid' | 'list';
  singleItemCentered?: boolean;
}) {
  if (!products.length) {
    return (
      <div className={styles.emptyState}>
        <svg
          className={styles.emptyIcon}
          fill="none"
          stroke="currentColor"
          viewBox="0 0 24 24"
        >
          <path
            strokeLinecap="round"
            strokeLinejoin="round"
            strokeWidth={1.5}
            d="M20 13V6a2 2 0 00-2-2H6a2 2 0 00-2 2v7m16 0v5a2 2 0 01-2 2H6a2 2 0 01-2-2v-5m16 0h-2.586a1 1 0 00-.707.293l-2.414 2.414a1 1 0 01-.707.293h-3.172a1 1 0 01-.707-.293l-2.414-2.414A1 1 0 006.586 13H4"
          />
        </svg>
        <h3 className={styles.emptyTitle}>No products found</h3>
        <p className={styles.emptyText}>
          Try adjusting your filters or search terms
        </p>
      </div>
    );
  }

  if (viewMode === 'list') {
    return (
      <div className={`${styles["products-list"]} ${styles.compact}`}>
        {products.map(product => (
          <ProductListItem key={product.id} product={product} />
        ))}
      </div>
    );
  }

  return (
    <div className={`${styles["products-grid"]} ${singleItemCentered ? styles.singleItemCentered : ''}`}>
      {products.map(product => (
        <ProductCard key={product.id} product={product} />
      ))}
    </div>
  );
}