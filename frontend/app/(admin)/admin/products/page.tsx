"use client";
import styles from './page.module.css';

import { useEffect, useState, useCallback } from 'react';
import { fetchWithRefresh } from '../../../services/fetchWithRefresh';
import Link from 'next/link';
import Image from 'next/image';
import { TableRowSkeleton } from '../../../components/SkeletonLoader/SkeletonLoader';

import type { Product, PaginatedResponse } from '../../../types/adminProductTypes';

export default function AdminProductsPage() {
    const [products, setProducts] = useState<Product[]>([]);
    const [loading, setLoading] = useState(true);
    const [detailProduct, setDetailProduct] = useState<Product | null>(null);
    const [page, setPage] = useState(0);
    const [totalPages, setTotalPages] = useState(1);
    const [pageSize] = useState(10);

     
    const fetchProducts = useCallback(async (pageNum: number) => {
        setLoading(true);
        try {
            const res = await fetchWithRefresh(`/api/admin/products?page=${pageNum}&size=${pageSize}`);
            const data: PaginatedResponse<Product> = await res.json();
            setProducts(data.content || []);
            setTotalPages(data.totalPages || 1);
        } catch (error) {
            console.error('Failed to fetch products', error);
        } finally {
            setLoading(false);
        }
    }, [pageSize]);

    useEffect(() => {
        fetchProducts(page);
    }, [page, fetchProducts]);

    const deleteProduct = async (id: number) => {
        if (!confirm('Are you sure you want to delete this product?')) return;
        try {
            await fetchWithRefresh(`/api/admin/products/${id}`, { method: 'DELETE' });
            fetchProducts(page);
        } catch (error) {
            console.error('Failed to delete product', error);
        }
    };

    if (loading) {
        return (
            <div className={styles.container}>
                <div className={styles.pageHeader}>
                    <h1 className={styles.heading}>Products</h1>
                    <div className={styles.actionButtons}>
                        <Link href="/admin/products/new" className={styles.actionButton}>Add New Product</Link>
                        <Link href="/admin/products/bulk-upload" className={styles.actionButton}>Bulk Upload</Link>
                    </div>
                </div>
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
        );
    }

    return (
        <div className={styles.container}>
            <div className={styles.pageHeader}>
                <h1 className={styles.heading}>Products</h1>
                <div className={styles.actionButtons}>
                    <Link href="/admin/products/new" className={styles.actionButton}>Add New Product</Link>
                    <Link href="/admin/products/bulk-upload" className={styles.actionButton}>Bulk Upload</Link>
                </div>
            </div>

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
                    {products.map(product => (
                        <tr key={product.id} className={styles.tableRow}>
                            <td className={styles.tableCell}>
                                {product.imageUrls && product.imageUrls.length > 0 ? (
                                    <div className={styles.imageThumb}>
                                        <Image
                                            src={product.imageUrls[0]}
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
                            <td className={styles.tableCell}>${product.price.toFixed(2)}</td>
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
                                    <p><strong>Price:</strong> ${detailProduct.price.toFixed(2)}</p>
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
                                                <Image key={idx} src={url} alt={`Product Image ${idx}`} width={100} height={100} className={styles.galleryImg} />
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
