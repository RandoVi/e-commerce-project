"use client";

import styles from "./SkeletonLoader.module.css";

// Generic skeleton pulse component
export function SkeletonPulse({
    width = "100%",
    height = "1rem",
    borderRadius = "0.5rem",
    className = ""
}: {
    width?: string;
    height?: string;
    borderRadius?: string;
    className?: string;
}) {
    return (
        <div
            className={`${styles.skeleton} ${className}`}
            style={{ width, height, borderRadius }}
        />
    );
}

// Product card skeleton
export function ProductCardSkeleton() {
    return (
        <div className={styles.productCardSkeleton}>
            <div className={styles.imageArea}></div>
            <div className={styles.contentArea}>
                <SkeletonPulse height="0.75rem" width="60%" className={styles.line} />
                <SkeletonPulse height="1.1rem" width="100%" className={styles.line} />
                <SkeletonPulse height="1.1rem" width="85%" className={styles.line} />
                <div className={styles.ratingArea}>
                    <SkeletonPulse height="1rem" width="100px" />
                    <SkeletonPulse height="0.875rem" width="50px" />
                </div>
                <SkeletonPulse height="0.875rem" width="100%" className={styles.line} />
                <div className={styles.priceArea}>
                    <SkeletonPulse height="1.375rem" width="100px" />
                    <SkeletonPulse height="2.5rem" width="120px" borderRadius="0.375rem" />
                </div>
            </div>
        </div>
    );
}

// Category card skeleton
export function CategoryCardSkeleton() {
    return (
        <div className={styles.categoryCardSkeleton}>
            <div className={styles.categoryImage}></div>
            <div className={styles.categoryInfo}>
                <SkeletonPulse height="1.5rem" width="80%" />
            </div>
        </div>
    );
}

// Table row skeleton
export function TableRowSkeleton({ columns = 5 }: { columns?: number }) {
    return (
        <tr className={styles.tableRowSkeleton}>
            {[...Array(columns)].map((_, i) => (
                <td key={i}>
                    <SkeletonPulse height="1rem" width="80%" />
                </td>
            ))}
        </tr>
    );
}

// Form field skeleton
export function FormFieldSkeleton() {
    return (
        <div className={styles.formFieldSkeleton}>
            <SkeletonPulse height="0.875rem" width="30%" className={styles.labelSkeleton} />
            <SkeletonPulse height="2.5rem" width="100%" borderRadius="0.375rem" />
        </div>
    );
}

// Account page skeleton
export function AccountPageSkeleton() {
    return (
        <div className={styles.accountPageSkeleton}>
            <SkeletonPulse height="2rem" width="200px" className={styles.heading} />

            {/* Account Info Section */}
            <div className={styles.section}>
                <SkeletonPulse height="1.5rem" width="150px" className={styles.sectionTitle} />
                <FormFieldSkeleton />
                <FormFieldSkeleton />
            </div>

            {/* Shipping Address Section */}
            <div className={styles.section}>
                <SkeletonPulse height="1.5rem" width="150px" className={styles.sectionTitle} />
                <FormFieldSkeleton />
                <FormFieldSkeleton />
                <FormFieldSkeleton />
            </div>

            {/* Two-Factor Section */}
            <div className={styles.section}>
                <SkeletonPulse height="1.5rem" width="150px" className={styles.sectionTitle} />
                <SkeletonPulse height="2.5rem" width="150px" borderRadius="0.375rem" />
            </div>
        </div>
    );
}

// Orders list skeleton
export function OrdersListSkeleton({ number = 3 }: { number?: number }) {
    return (
        <div className={styles.ordersListSkeleton}>
            {[...Array(number)].map((_, i) => (
                <div key={i} className={styles.orderCard}>
                    <SkeletonPulse height="1rem" width="150px" className={styles.line} />
                    <SkeletonPulse height="0.875rem" width="100px" className={styles.line} />
                    <SkeletonPulse height="0.875rem" width="80px" />
                </div>
            ))}
        </div>
    );
}

// Cart skeleton
export function CartSkeleton() {
    return (
        <div className={styles.cartSkeleton}>
            <div className={styles.cartItems}>
                {[...Array(3)].map((_, i) => (
                    <div key={i} className={styles.cartItem}>
                        <div className={styles.cartImage}></div>
                        <div className={styles.cartInfo}>
                            <SkeletonPulse height="1rem" width="100%" className={styles.line} />
                            <SkeletonPulse height="0.875rem" width="80%" className={styles.line} />
                            <SkeletonPulse height="0.875rem" width="60px" />
                        </div>
                    </div>
                ))}
            </div>
            <div className={styles.cartSummary}>
                <SkeletonPulse height="1.5rem" width="100%" className={styles.line} />
                <SkeletonPulse height="1.5rem" width="100%" className={styles.line} />
                <SkeletonPulse height="2.5rem" width="100%" borderRadius="0.375rem" />
            </div>
        </div>
    );
}

// Shop page skeleton (products grid + filters)
export function ShopPageSkeleton() {
    return (
        <div className={styles.shopPageSkeleton}>
            <div className={styles.sidebar}>
                <SkeletonPulse height="1.5rem" width="100px" className={styles.sectionTitle} />
                {[...Array(4)].map((_, i) => (
                    <div key={i} className={styles.filterGroup}>
                        <SkeletonPulse height="1rem" width="80px" className={styles.line} />
                        <SkeletonPulse height="0.875rem" width="100%" className={styles.line} />
                        <SkeletonPulse height="0.875rem" width="90%" className={styles.line} />
                    </div>
                ))}
            </div>
            <div className={styles.mainContent}>
                <SkeletonPulse height="1.5rem" width="150px" className={styles.heading} />
                <div className={styles.productsGrid}>
                    {[...Array(12)].map((_, i) => (
                        <ProductCardSkeleton key={i} />
                    ))}
                </div>
            </div>
        </div>
    );
}

// Product detail skeleton
export function ProductDetailSkeleton() {
    return (
        <div className={styles.productDetailSkeleton}>
            <div className={styles.imageSection}>
                <div className={styles.mainImage}></div>
                <div className={styles.thumbnails}>
                    {[...Array(3)].map((_, i) => (
                        <div key={i} className={styles.thumbnail}></div>
                    ))}
                </div>
            </div>
            <div className={styles.infoSection}>
                <SkeletonPulse height="0.875rem" width="100px" className={styles.line} />
                <SkeletonPulse height="2rem" width="100%" className={styles.line} />
                <SkeletonPulse height="1rem" width="120px" className={styles.line} />
                <SkeletonPulse height="1rem" width="100%" className={styles.line} />
                <SkeletonPulse height="1rem" width="90%" className={styles.line} />
                <SkeletonPulse height="1rem" width="80%" className={styles.line} />
                <div className={styles.actionArea}>
                    <SkeletonPulse height="2.5rem" width="100px" borderRadius="0.375rem" />
                    <SkeletonPulse height="2.5rem" width="150px" borderRadius="0.375rem" />
                </div>
            </div>
        </div>
    );
}

// Search results skeleton
export function SearchResultsSkeleton() {
    return (
        <div className={styles.searchResultsSkeleton}>
            <SkeletonPulse height="2rem" width="300px" className={styles.heading} />
            <div className={styles.productsGrid}>
                {[...Array(8)].map((_, i) => (
                    <ProductCardSkeleton key={i} />
                ))}
            </div>
        </div>
    );
}

// Checkout skeleton
export function CheckoutSkeleton() {
    return (
        <div className={styles.checkoutSkeleton}>
            <div className={styles.checkoutForm}>
                <SkeletonPulse height="1.5rem" width="150px" className={styles.sectionTitle} />
                <FormFieldSkeleton />
                <FormFieldSkeleton />

                <SkeletonPulse height="1.5rem" width="150px" className={styles.sectionTitle} />
                <FormFieldSkeleton />
                <FormFieldSkeleton />
            </div>
            <div className={styles.checkoutSummary}>
                <SkeletonPulse height="1.5rem" width="100px" className={styles.sectionTitle} />
                {[...Array(3)].map((_, i) => (
                    <SkeletonPulse key={i} height="0.875rem" width="100%" className={styles.line} />
                ))}
                <SkeletonPulse height="2.5rem" width="100%" borderRadius="0.375rem" className={styles.line} />
            </div>
        </div>
    );
}
