"use client";
import { useEffect, useState } from 'react';
import styles from './page.module.css';
import { fetchWithRefresh } from '../../../services/fetchWithRefresh';
import Link from 'next/link';
import { TableRowSkeleton } from '../../../components/SkeletonLoader/SkeletonLoader';

interface Category {
    id: number;
    name: string;
    slug: string;
    createdAt: string;
}

export default function AdminCategoriesPage() {
    const [categories, setCategories] = useState<Category[]>([]);
    const [loading, setLoading] = useState(true);
    const [searchTerm, setSearchTerm] = useState('');
    const [sortBy, setSortBy] = useState<'newest' | 'oldest' | 'name_asc' | 'name_desc'>('name_asc');
    const [isMenuOpen, setIsMenuOpen] = useState(false); // Modal state
    const [editingCat, setEditingCat] = useState<Category | null>(null);
    const [formName, setFormName] = useState('');
    const [formSlug, setFormSlug] = useState('');
    const [formSaving, setFormSaving] = useState(false);

    useEffect(() => {
        fetchCategories();
    }, []);

    const fetchCategories = async () => {
        setLoading(true);
        try {
            const res = await fetchWithRefresh(`/api/admin/categories`);
            if (res.ok) {
                const data = await res.json();
                // Data comes back as array
                setCategories(data);
            }
        } catch (error) {
            console.error('Failed to fetch categories', error);
        } finally {
            setLoading(false);
        }
    };

    const deleteCategory = async (id: number) => {
        if (!confirm('Are you sure you want to delete this category? Products in this category might be affected.')) return;
        try {
            const res = await fetchWithRefresh(`/api/admin/categories/${id}`, { method: 'DELETE' });
            if (res.ok) {
                fetchCategories();
            } else {
                alert('Failed to delete category');
            }
        } catch (error) {
            console.error('Failed to delete category', error);
        }
    };

    const openModal = (cat?: Category) => {
        if (cat) {
            setEditingCat(cat);
            setFormName(cat.name);
            setFormSlug(cat.slug);
        } else {
            setEditingCat(null);
            setFormName('');
            setFormSlug('');
        }
        setIsMenuOpen(true);
    };

    const closeModal = () => {
        setIsMenuOpen(false);
        setEditingCat(null);
    };

    const autoGenerateSlug = (name: string) => {
        return name.toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/(^-|-$)+/g, '');
    };

    const handleSave = async () => {
        if (!formName.trim()) return alert("Category Name is required.");

        // Auto-generate slug if omitted
        const finalSlug = formSlug.trim() || autoGenerateSlug(formName);

        setFormSaving(true);
        try {
            if (editingCat) {
                // Update
                const res = await fetchWithRefresh(`/api/admin/categories/${editingCat.id}`, {
                    method: 'PATCH',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ name: formName, slug: finalSlug })
                });
                if (!res.ok) throw new Error("Update failed");
            } else {
                // Create
                const res = await fetchWithRefresh(`/api/admin/categories`, {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ name: formName, slug: finalSlug })
                });
                if (!res.ok) throw new Error("Create failed");
            }
            fetchCategories();
            closeModal();
        } catch (error) {
            console.error(error);
            alert("Failed to save category. Check console for details.");
        } finally {
            setFormSaving(false);
        }
    };

    const displayedCategories = categories
        .filter(category => {
            const query = searchTerm.trim().toLowerCase();
            if (!query) return true;
            return category.name.toLowerCase().includes(query) || category.slug.toLowerCase().includes(query);
        })
        .sort((a, b) => {
            if (sortBy === 'newest') return new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime();
            if (sortBy === 'oldest') return new Date(a.createdAt).getTime() - new Date(b.createdAt).getTime();
            if (sortBy === 'name_asc') return a.name.localeCompare(b.name);
            if (sortBy === 'name_desc') return b.name.localeCompare(a.name);
            return 0;
        });

    if (loading) {
        return (
            <div className={styles.container}>
                <div className={styles.pageHeader}>
                    <h1 className={styles.heading}>Categories</h1>
                    <button className={styles.actionButton} onClick={() => openModal()}>Add New Category</button>
                </div>
                <div className={styles.tableWrapper}>
                    <table className={styles.categoryTable}>
                        <thead>
                            <tr>
                                <th>ID</th>
                                <th>Name</th>
                                <th>Slug</th>
                                <th>Created At</th>
                                <th>Actions</th>
                            </tr>
                        </thead>
                        <tbody>
                            {[...Array(5)].map((_, i) => (
                                <TableRowSkeleton key={i} columns={5} />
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
                <div className={styles.headerContent}>
                    <div className={styles.breadcrumb}>
                        <Link href="/admin" className={styles.breadcrumbLink}>
                            Admin
                        </Link>
                        &nbsp;/&nbsp;
                        <span className={styles.breadcrumbCurrent}>Categories</span>
                    </div>
                    <h1 className={styles.heading}>Categories</h1>
                </div>
                <div className={styles.headerActions}>
                    <Link href="/admin" className={styles.backButton}>← Back to Dashboard</Link>
                    <button className={styles.actionButton} onClick={() => openModal()}>Add New Category</button>
                </div>
            </div>

            <div className={styles.controls}>
                <input
                    type="text"
                    className={styles.filterInput}
                    placeholder="Search by category name or slug"
                    value={searchTerm}
                    onChange={e => setSearchTerm(e.target.value)}
                />
                <select className={styles.filterSelect} value={sortBy} onChange={e => setSortBy(e.target.value as 'newest' | 'oldest' | 'name_asc' | 'name_desc')}>
                    <option value="name_asc">Sort: Name A-Z</option>
                    <option value="name_desc">Sort: Name Z-A</option>
                    <option value="newest">Sort: Newest</option>
                    <option value="oldest">Sort: Oldest</option>
                </select>
            </div>

            <div className={styles.tableWrapper}>
                <table className={styles.categoryTable}>
                    <thead>
                        <tr>
                            <th>ID</th>
                            <th>Name</th>
                            <th>Slug</th>
                            <th>Created At</th>
                            <th>Actions</th>
                        </tr>
                    </thead>
                    <tbody>
                        {categories.length === 0 ? (
                            <tr>
                                <td colSpan={5} style={{ textAlign: "center", padding: "2rem" }}>No categories found.</td>
                            </tr>
                        ) : displayedCategories.length === 0 ? (
                            <tr>
                                <td colSpan={5} className={styles.noResults}>No categories match the selected filters.</td>
                            </tr>
                        ) : displayedCategories.map(cat => (
                            <tr key={cat.id} className={styles.tableRow}>
                                <td className={styles.tableCell}>{cat.id}</td>
                                <td className={styles.tableCell}><strong>{cat.name}</strong></td>
                                <td className={styles.tableCell}>{cat.slug}</td>
                                <td className={styles.tableCell}>{new Date(cat.createdAt).toLocaleDateString()}</td>
                                <td className={styles.tableCell}>
                                    <div className={styles.actions}>
                                        <Link href={`/admin/categories/${cat.id}/products`} className={styles.actionButton}>View Products</Link>
                                        <button onClick={() => openModal(cat)} className={styles.actionButton}>Edit</button>
                                        <button onClick={() => deleteCategory(cat.id)} className={styles.actionButton}>Delete</button>
                                    </div>
                                </td>
                            </tr>
                        ))}
                    </tbody>
                </table>
            </div>

            {/* Modal */}
            {isMenuOpen && (
                <div className={styles.modalOverlay} onClick={closeModal}>
                    <div className={styles.modal} onClick={e => e.stopPropagation()}>
                        <div className={styles.modalHeader}>
                            <h2 className={styles.modalTitle}>{editingCat ? "Edit Category" : "Add New Category"}</h2>
                            <button className={styles.modalClose} onClick={closeModal}>✕</button>
                        </div>
                        <div className={styles.modalBody}>
                            <div className={styles.formGroup}>
                                <label>Category Name *</label>
                                <input
                                    type="text"
                                    className={styles.formInput}
                                    value={formName}
                                    onChange={e => setFormName(e.target.value)}
                                    placeholder="e.g. Living Room Furniture"
                                />
                            </div>
                            <div className={styles.formGroup}>
                                <label>Slug (optional)</label>
                                <input
                                    type="text"
                                    className={styles.formInput}
                                    value={formSlug}
                                    onChange={e => setFormSlug(e.target.value)}
                                    placeholder="Leave blank to auto-generate"
                                />
                            </div>
                        </div>
                        <div className={styles.modalFooter}>
                            <button className={styles.cancelBtn} onClick={closeModal}>Cancel</button>
                            <button className={styles.saveBtn} onClick={handleSave} disabled={formSaving}>
                                {formSaving ? "Saving..." : "Save"}
                            </button>
                        </div>
                    </div>
                </div>
            )}
        </div>
    );
}
