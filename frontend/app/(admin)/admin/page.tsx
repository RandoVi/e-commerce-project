"use client";
import styles from './admin.module.css';
import Link from 'next/link';
export default function AdminDashboardPage() {
    return (
        <div className={styles.container}>
            <div className={styles.header}>
                <h1>Admin Dashboard</h1>
                <p>Manage orders, users, reviews, products, categories, and brands.</p>
            </div>

            <section className={styles.quickActions}>
                <h2>Quick Actions</h2>
                <div className={styles.actionButtons}>
                    <Link href="/admin/orders" className={styles.actionBtn}>Manage Orders</Link>
                    <Link href="/admin/users" className={styles.actionBtn}>Manage Users</Link>
                    <Link href="/admin/reviews" className={styles.actionBtn}>Moderate Reviews</Link>
                    <Link href="/admin/products" className={styles.actionBtn}>Manage Products</Link>
                    <Link href="/admin/categories" className={styles.actionBtn}>Manage Categories</Link>
                    <Link href="/admin/brands" className={styles.actionBtn}>Manage Brands</Link>
                </div>
            </section>

            <section className={styles.dashboardGrid}>
                <article className={styles.card}>
                    <h2>Orders</h2>
                    <p>View, create, update, and fulfill customer orders.</p>
                    <Link href="/admin/orders" className={styles.viewAllLink}>Go to Orders</Link>
                </article>

                <article className={styles.card}>
                    <h2>Users</h2>
                    <p>Enable/disable users, manage roles, and review admin promotions.</p>
                    <Link href="/admin/users" className={styles.viewAllLink}>Go to Users</Link>
                </article>

                <article className={styles.card}>
                    <h2>Reviews</h2>
                    <p>Approve, reject, and remove reviews pending moderation.</p>
                    <Link href="/admin/reviews" className={styles.viewAllLink}>Go to Reviews</Link>
                </article>

                <article className={styles.card}>
                    <h2>Products</h2>
                    <p>Create, edit, delete, and bulk-upload catalog products.</p>
                    <Link href="/admin/products" className={styles.viewAllLink}>Go to Products</Link>
                </article>

                <article className={styles.card}>
                    <h2>Categories</h2>
                    <p>Maintain product categories used by the storefront catalog.</p>
                    <Link href="/admin/categories" className={styles.viewAllLink}>Go to Categories</Link>
                </article>

                <article className={styles.card}>
                    <h2>Brands</h2>
                    <p>Manage product brands used throughout the catalog and admin product forms.</p>
                    <Link href="/admin/brands" className={styles.viewAllLink}>Go to Brands</Link>
                </article>

            </section>
        </div>
    );
}
