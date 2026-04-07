"use client";
import styles from './page.module.css';

import { useEffect, useState, useCallback } from 'react';
import { fetchWithRefresh } from '../../../services/fetchWithRefresh';
import Link from 'next/link';
import { useSearchParams } from 'next/navigation';
import { TableRowSkeleton } from '../../../components/SkeletonLoader/SkeletonLoader';
import ProductImage from '../../../components/ProductImage/ProductImage';
import { getFirstImageUrl } from '../../../utilities/productImage';

import type { Product, PaginatedResponse } from '../../../types/adminProductTypes';

export default function AdminProductsPage() {
    const searchParams = useSearchParams();
    const initialCategoryFilter = searchParams.get('categoryId') || 'ALL';
    const initialSearch = searchParams.get('search') || '';
    const [products, setProducts] = useState<Product[]>([]);
    const [loading, setLoading] = useState(true);
    const [loadError, setLoadError] = useState<string | null>(null);
    const [detailProduct, setDetailProduct] = useState<Product | null>(null);
    const [searchTerm, setSearchTerm] = useState(initialSearch);
    const [debouncedSearchTerm, setDebouncedSearchTerm] = useState(initialSearch);
    const [categoryFilter, setCategoryFilter] = useState(initialCategoryFilter);
    const [stockFilter, setStockFilter] = useState<'ALL' | 'IN_STOCK' | 'LOW_STOCK' | 'OUT_OF_STOCK'>('ALL');
    const [sortBy, setSortBy] = useState<'default' | 'newest' | 'oldest' | 'name_asc' | 'name_desc' | 'price_asc' | 'price_desc' | 'stock_asc' | 'stock_desc'>('default');
    const [page, setPage] = useState(0);
    const [totalPages, setTotalPages] = useState(1);
    const [pageSize] = useState(10);

    const formatMoney = (value: number): string => {
        const numeric = typeof value === 'number' && Number.isFinite(value) ? value : 0;
        return numeric.toFixed(2);
    };

    const fetchProducts = useCallback(async () => {
        setLoading(true);
        setLoadError(null);
        try {
            const params = new URLSearchParams({
                page: String(page),
                size: String(pageSize),
            });

            const trimmedSearch = debouncedSearchTerm.trim();
            if (trimmedSearch) {
                params.set('search', trimmedSearch);
            }

            if (categoryFilter !== 'ALL') {
                params.set('categoryId', categoryFilter);
            }

            const res = await fetchWithRefresh(`/api/admin/products?${params.toString()}`);
            const rawBody = typeof res.text === 'function'
                ? await res.text()
                : JSON.stringify(await res.json());

            if (!res.ok) {
                throw new Error(rawBody || `Failed to fetch products (${res.status})`);
            }

            let data: PaginatedResponse<Product>;
            try {
                data = JSON.parse(rawBody) as PaginatedResponse<Product>;
            } catch {
                throw new Error(`Products API returned non-JSON data. Status: ${res.status}`);
            }

            setProducts(data.content || []);
            setTotalPages(data.totalPages || 1);
        } catch (error) {
            console.error('Failed to fetch products', error);
            setProducts([]);
            setTotalPages(1);
            setLoadError(error instanceof Error ? error.message : 'Failed to fetch products');
        } finally {
            setLoading(false);
        }
    }, [page, pageSize, debouncedSearchTerm, categoryFilter]);

    useEffect(() => {
        const timeoutId = window.setTimeout(() => {
            setDebouncedSearchTerm(searchTerm);
        }, 350);

        return () => window.clearTimeout(timeoutId);
    }, [searchTerm]);

    useEffect(() => {
        fetchProducts();
    }, [fetchProducts]);

    useEffect(() => {
        setPage(0);
    }, [debouncedSearchTerm, categoryFilter]);

    useEffect(() => {
        const queryCategoryId = searchParams.get('categoryId');
        const querySearch = searchParams.get('search');
        if (queryCategoryId) {
            setCategoryFilter(queryCategoryId);
        }
        if (querySearch !== null) {
            setSearchTerm(querySearch);
            setDebouncedSearchTerm(querySearch);
        }
    }, [searchParams]);

    const deleteProduct = async (id: number) => {
        if (!confirm('Delete this product permanently? This will also delete related images and reviews. Order history is preserved.')) return;
        try {
            const response = await fetchWithRefresh(`/api/admin/products/${id}`, { method: 'DELETE' });
            if (!response.ok) {
                const message = typeof response.text === 'function' ? await response.text() : 'Failed to delete product';
                throw new Error(message || 'Failed to delete product');
            }
            fetchProducts();
        } catch (error) {
            console.error('Failed to delete product', error);
        }
    };

    const categoryOptions = Array.from(
        new Map(
            products
                .filter(p => p.categoryId != null && p.categoryName)
                .map(p => [String(p.categoryId), p.categoryName] as const)
        ).entries()
    );

    const displayedProducts = products
        .filter(product => {
            const matchesStock =
                stockFilter === 'ALL' ||
                (stockFilter === 'IN_STOCK' && product.quantity > 10) ||
                (stockFilter === 'LOW_STOCK' && product.quantity > 0 && product.quantity <= 10) ||
                (stockFilter === 'OUT_OF_STOCK' && product.quantity <= 0);
            return matchesStock;
        })
        .sort((a, b) => {
            const priceA = typeof a.price === 'number' && Number.isFinite(a.price) ? a.price : 0;
            const priceB = typeof b.price === 'number' && Number.isFinite(b.price) ? b.price : 0;
            if (sortBy === 'default') return 0;
            if (sortBy === 'newest') return new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime();
            if (sortBy === 'oldest') return new Date(a.createdAt).getTime() - new Date(b.createdAt).getTime();
            if (sortBy === 'name_asc') return a.name.localeCompare(b.name);
            if (sortBy === 'name_desc') return b.name.localeCompare(a.name);
            if (sortBy === 'price_asc') return priceA - priceB;
            if (sortBy === 'price_desc') return priceB - priceA;
            if (sortBy === 'stock_asc') return a.quantity - b.quantity;
            if (sortBy === 'stock_desc') return b.quantity - a.quantity;
            return 0;
        });

    if (loading) {
        return (
            <div className={styles.container}>
                <div className={styles.pageHeader}>
                    <h1 className={styles.heading}>Products</h1>
                    <div className={styles.actionButtons}>
                        <Link href="/admin" className={styles.actionButton}>← Dashboard</Link>
                        <Link href="/admin/products/new" className={styles.actionButton}>Add New Product</Link>
                        <Link href="/admin/products/bulk-upload" className={styles.actionButton}>Bulk Upload</Link>
                    </div>
                </div>
                <div className={styles.tableWrapper}>
                    <table className={styles.productTable}>
                        <thead>
                            <tr>
                                <th>Image</th>
                                <th>ID</th>
                                <th>Name</th>
                                <th>Category</th>
                                <th>Price</th>
                                <th>Stock</th>
                                <th>Actions</th>
                            </tr>
                        </thead>
                        <tbody>
                            {[...Array(10)].map((_, i) => (
                                <TableRowSkeleton key={i} columns={7} />
                            ))}
                        </tbody>
                    </table>
                </div>
            </div>
        );
    }

    return (
        <div className={styles.container}>
            <div className={styles.pageHeader}>
                <h1 className={styles.heading}>Products</h1>
                <div className={styles.actionButtons}>
                    <Link href="/admin" className={styles.actionButton}>← Dashboard</Link>
                    <Link href="/admin/products/new" className={styles.actionButton}>Add New Product</Link>
                    <Link href="/admin/products/bulk-upload" className={styles.actionButton}>Bulk Upload</Link>
                </div>
            </div>

            <div className={styles.filterBar}>
                <input
                    type="text"
                    placeholder="Search by name, SKU, or category"
                    value={searchTerm}
                    onChange={e => setSearchTerm(e.target.value)}
                    className={styles.filterInput}
                />
                <select
                    className={styles.filterSelect}
                    value={categoryFilter}
                    onChange={e => setCategoryFilter(e.target.value)}
                >
                    <option value="ALL">All Categories</option>
                    {categoryOptions.map(([id, name]) => (
                        <option key={id} value={id}>Category: {name}</option>
                    ))}
                </select>
                <select
                    className={styles.filterSelect}
                    value={stockFilter}
                    onChange={e => setStockFilter(e.target.value as 'ALL' | 'IN_STOCK' | 'LOW_STOCK' | 'OUT_OF_STOCK')}
                >
                    <option value="ALL">All Stock Levels</option>
                    <option value="IN_STOCK">In Stock (&gt;10)</option>
                    <option value="LOW_STOCK">Low Stock (1-10)</option>
                    <option value="OUT_OF_STOCK">Out of Stock (0)</option>
                </select>
                <select
                    className={styles.filterSelect}
                    value={sortBy}
                    onChange={e => setSortBy(e.target.value as 'default' | 'newest' | 'oldest' | 'name_asc' | 'name_desc' | 'price_asc' | 'price_desc' | 'stock_asc' | 'stock_desc')}
                >
                    <option value="default">Sort: Default</option>
                    <option value="newest">Sort: Newest</option>
                    <option value="oldest">Sort: Oldest</option>
                    <option value="name_asc">Name A-Z</option>
                    <option value="name_desc">Name Z-A</option>
                    <option value="price_asc">Price Low-High</option>
                    <option value="price_desc">Price High-Low</option>
                    <option value="stock_asc">Stock Low-High</option>
                    <option value="stock_desc">Stock High-Low</option>
                </select>
            </div>

            {loadError && (
                <div className={styles.errorBanner} role="alert">
                    <strong>Products could not be loaded.</strong>
                    <span>{loadError}</span>
                </div>
            )}

            <div className={styles.tableWrapper}>
                <table className={styles.productTable}>
                    <thead>
                        <tr>
                            <th>Image</th>
                            <th>ID</th>
                            <th>Name</th>
                            <th>Category</th>
                            <th>Price</th>
                            <th>Stock</th>
                            <th>Actions</th>
                        </tr>
                    </thead>
                    <tbody>
                        {displayedProducts.map(product => (
                            <tr key={product.id} className={styles.tableRow}>
                                <td className={styles.tableCell}>
                                    {getFirstImageUrl(product.imageUrls) ? (
                                        <div className={styles.imageThumb}>
                                            <ProductImage
                                                src={getFirstImageUrl(product.imageUrls)}
                                                alt={product.name}
                                                width={50}
                                                height={50}
                                                style={{ objectFit: 'cover', borderRadius: '4px' }}
                                            />
                                        </div>
                                    ) : (
                                        <div className={styles.noImage}>No Image</div>
                                    )}
                                </td>
                                <td className={styles.tableCell}>{product.id}</td>
                                <td className={styles.tableCell}>{product.name}</td>
                                <td className={styles.tableCell}>{product.categoryName || 'N/A'}</td>
                                <td className={styles.tableCell}>${formatMoney(product.price)}</td>
                                <td className={styles.tableCell}>{product.quantity}</td>
                                <td className={styles.tableCell}>
                                    <div className={styles.actions}>
                                        <button onClick={() => setDetailProduct(product)} className={styles.actionButton}>View</button>
                                        <Link href={`/admin/products/${product.id}/edit`} className={styles.actionButton}>Edit</Link>
                                        <button onClick={() => deleteProduct(product.id)} className={styles.actionButton}>Delete</button>
                                    </div>
                                </td>
                            </tr>
                        ))}
                    </tbody>
                </table>
            </div>

            <div className={styles.pagination}>
                <button
                    className={styles.pageButton}
                    onClick={() => setPage(page - 1)}
                    disabled={page === 0}
                >
                    Previous
                </button>
                <span className={styles.pageInfo}>
                    Page {page + 1} of {totalPages}
                </span>
                <button
                    className={styles.pageButton}
                    onClick={() => setPage(page + 1)}
                    disabled={page + 1 >= totalPages}
                >
                    Next
                </button>
            </div>

            {/* Detail Modal */}
            {detailProduct && (
                <div className={styles.modalOverlay} onClick={() => setDetailProduct(null)}>
                    <div className={styles.modal} onClick={e => e.stopPropagation()}>
                        <div className={styles.modalHeader}>
                            <h2 className={styles.modalTitle}>{detailProduct.name}</h2>
                            <button className={styles.modalClose} onClick={() => setDetailProduct(null)}>✕</button>
                        </div>
                        <div className={styles.modalBody}>
                            <div className={styles.modalGrid}>
                                <div className={styles.modalInfo}>
                                    <p><strong>ID:</strong> {detailProduct.id}</p>
                                    <p><strong>SKU:</strong> {detailProduct.sku}</p>
                                    <p><strong>Category:</strong> {detailProduct.categoryName || 'N/A'}</p>
                                    <p><strong>Price:</strong> ${formatMoney(detailProduct.price)}</p>
                                    <p><strong>Stock Quantity:</strong> {detailProduct.quantity}</p>
                                    <p><strong>Created At:</strong> {new Date(detailProduct.createdAt).toLocaleDateString()}</p>
                                    <p><strong>Status:</strong> {detailProduct.active !== false ? 'Active' : 'Inactive'}</p>
                                    <div className={styles.modalDesc}>
                                        <strong>Description:</strong>
                                        <p>{detailProduct.description || 'No description provided.'}</p>
                                    </div>
                                </div>
                                <div className={styles.modalImages}>
                                    <strong>Images:</strong>
                                    {detailProduct.imageUrls && detailProduct.imageUrls.length > 0 ? (
                                        <div className={styles.imageGallery}>
                                            {detailProduct.imageUrls.map((url, idx) => (
                                                <ProductImage key={idx} src={url} alt={`Product Image ${idx}`} width={100} height={100} className={styles.galleryImg} />
                                            ))}
                                        </div>
                                    ) : (
                                        <p>No images available.</p>
                                    )}
                                </div>
                            </div>
                        </div>
                    </div>
                </div>
            )}
        </div>
    );
}
