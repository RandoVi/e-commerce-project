"use client";

import Link from 'next/link';
import { useEffect, useMemo, useState } from 'react';
import { useParams } from 'next/navigation';
import styles from './page.module.css';
import { fetchWithRefresh } from '../../../../../services/fetchWithRefresh';

interface Category {
    id: number;
    name: string;
    slug: string;
}

interface CategoryProduct {
    id: number;
    name: string;
    sku: string;
    quantity: number;
    price: number;
}

interface PaginatedResponse<T> {
    content: T[];
    totalPages: number;
    totalElements: number;
    number: number;
    size: number;
}

export default function CategoryProductsPage() {
    const params = useParams<{ id: string }>();
    const categoryId = Number(params.id);

    const [categoryName, setCategoryName] = useState<string>('');
    const [products, setProducts] = useState<CategoryProduct[]>([]);
    const [searchTerm, setSearchTerm] = useState('');
    const [debouncedSearchTerm, setDebouncedSearchTerm] = useState('');
    const [page, setPage] = useState(0);
    const [pageSize, setPageSize] = useState(10);
    const [totalPages, setTotalPages] = useState(1);
    const [totalElements, setTotalElements] = useState(0);
    const [loading, setLoading] = useState(true);

    useEffect(() => {
        const fetchData = async () => {
            setLoading(true);
            try {
                const productParams = new URLSearchParams({
                    categoryId: String(categoryId),
                    page: String(page),
                    size: String(pageSize)
                });

                const trimmedSearch = debouncedSearchTerm.trim();
                if (trimmedSearch) {
                    productParams.set('search', trimmedSearch);
                }

                const [productsRes, categoriesRes] = await Promise.all([
                    fetchWithRefresh(`/api/admin/products?${productParams.toString()}`),
                    fetchWithRefresh('/api/admin/categories')
                ]);

                if (!productsRes.ok || !categoriesRes.ok) {
                    throw new Error('Failed to fetch category products');
                }

                const productsData = await productsRes.json();
                const categoriesData = await categoriesRes.json();

                const paginatedProducts = productsData as PaginatedResponse<CategoryProduct>;
                setProducts(Array.isArray(paginatedProducts.content) ? paginatedProducts.content : []);
                setTotalPages(Math.max(1, paginatedProducts.totalPages || 1));
                setTotalElements(paginatedProducts.totalElements || 0);
                const categories = Array.isArray(categoriesData) ? categoriesData as Category[] : [];
                const category = categories.find((item) => item.id === categoryId);
                setCategoryName(category?.name ?? `Category #${categoryId}`);
            } catch (error) {
                console.error(error);
                setProducts([]);
                setTotalPages(1);
                setTotalElements(0);
                setCategoryName(`Category #${categoryId}`);
            } finally {
                setLoading(false);
            }
        };

        if (Number.isFinite(categoryId) && categoryId > 0) {
            fetchData();
        } else {
            setLoading(false);
        }
    }, [categoryId, page, pageSize, debouncedSearchTerm]);

    useEffect(() => {
        const timeoutId = window.setTimeout(() => {
            setDebouncedSearchTerm(searchTerm);
        }, 350);

        return () => window.clearTimeout(timeoutId);
    }, [searchTerm]);

    useEffect(() => {
        setPage(0);
    }, [debouncedSearchTerm, pageSize]);

    const totalStock = useMemo(() => products.reduce((sum, product) => sum + (product.quantity || 0), 0), [products]);

    return (
        <div className={styles.container}>
            <div className={styles.pageHeader}>
                <div>
                    <div className={styles.breadcrumb}>
                        <Link href="/admin" className={styles.breadcrumbLink}>Admin</Link>
                        <span>/</span>
                        <Link href="/admin/categories" className={styles.breadcrumbLink}>Categories</Link>
                        <span>/</span>
                        <span className={styles.breadcrumbCurrent}>Products</span>
                    </div>
                    <h1 className={styles.heading}>Products in {categoryName}</h1>
                </div>
                <div className={styles.headerActions}>
                    <Link href="/admin/categories" className={styles.actionButton}>← Back to Categories</Link>
                    <Link href={`/admin/products?categoryId=${categoryId}`} className={styles.actionButton}>Open in Products</Link>
                </div>
            </div>

            <div className={styles.summary}>
                <span>{totalElements} products</span>
                <span>{totalStock} total units in stock</span>
            </div>

            <div className={styles.controls}>
                <input
                    type="text"
                    value={searchTerm}
                    onChange={(event) => setSearchTerm(event.target.value)}
                    className={styles.filterInput}
                    placeholder="Browse by name or SKU"
                />
                <select
                    value={String(pageSize)}
                    onChange={(event) => setPageSize(Number(event.target.value))}
                    className={styles.filterSelect}
                >
                    <option value="10">10 / page</option>
                    <option value="20">20 / page</option>
                    <option value="50">50 / page</option>
                </select>
            </div>

            <div className={styles.tableWrapper}>
                <table className={styles.productTable}>
                    <thead>
                        <tr>
                            <th>ID</th>
                            <th>Name</th>
                            <th>SKU</th>
                            <th>Stock</th>
                            <th>Price</th>
                            <th>Actions</th>
                        </tr>
                    </thead>
                    <tbody>
                        {loading ? (
                            <tr>
                                <td colSpan={6} className={styles.message}>Loading products...</td>
                            </tr>
                        ) : products.length === 0 ? (
                            <tr>
                                <td colSpan={6} className={styles.message}>No products found in this category.</td>
                            </tr>
                        ) : (
                            products.map((product) => (
                                <tr key={product.id} className={styles.tableRow}>
                                    <td>{product.id}</td>
                                    <td>{product.name}</td>
                                    <td>{product.sku}</td>
                                    <td>{product.quantity}</td>
                                    <td>${Number(product.price || 0).toFixed(2)}</td>
                                    <td>
                                        <Link href={`/admin/products/${product.id}/edit`} className={styles.inlineAction}>Edit</Link>
                                    </td>
                                </tr>
                            ))
                        )}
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
                <span className={styles.pageInfo}>Page {page + 1} of {totalPages}</span>
                <button
                    className={styles.pageButton}
                    onClick={() => setPage(page + 1)}
                    disabled={page + 1 >= totalPages}
                >
                    Next
                </button>
            </div>
        </div>
    );
}
