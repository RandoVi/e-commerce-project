"use client";
import { useEffect, useState } from 'react';
import styles from './page.module.css';
import Link from 'next/link';
import { fetchWithRefresh } from '../../../services/fetchWithRefresh';
import { TableRowSkeleton } from '../../../components/SkeletonLoader/SkeletonLoader';

interface Brand {
    id: number;
    name: string;
    createdAt: string;
}

export default function AdminBrandsPage() {
    const [brands, setBrands] = useState<Brand[]>([]);
    const [loading, setLoading] = useState(true);
    const [searchTerm, setSearchTerm] = useState('');
    const [sortBy, setSortBy] = useState<'newest' | 'oldest' | 'name_asc' | 'name_desc'>('name_asc');
    const [isMenuOpen, setIsMenuOpen] = useState(false);
    const [editingBrand, setEditingBrand] = useState<Brand | null>(null);
    const [formName, setFormName] = useState('');
    const [formSaving, setFormSaving] = useState(false);

    useEffect(() => {
        fetchBrands();
    }, []);

    const fetchBrands = async () => {
        setLoading(true);
        try {
            const res = await fetchWithRefresh(`/api/brands`);
            if (res.ok) {
                const data = await res.json();
                setBrands(Array.isArray(data) ? data : []);
            }
        } catch (error) {
            console.error('Failed to fetch brands', error);
        } finally {
            setLoading(false);
        }
    };

    const deleteBrand = async (id: number) => {
        if (!confirm('Are you sure you want to delete this brand? Products mapped to this brand may be affected.')) return;
        try {
            const res = await fetchWithRefresh(`/api/brands/${id}`, { method: 'DELETE' });
            if (res.ok) {
                fetchBrands();
            } else {
                alert('Failed to delete brand');
            }
        } catch (error) {
            console.error('Failed to delete brand', error);
        }
    };

    const openModal = (brand?: Brand) => {
        if (brand) {
            setEditingBrand(brand);
            setFormName(brand.name);
        } else {
            setEditingBrand(null);
            setFormName('');
        }
        setIsMenuOpen(true);
    };

    const closeModal = () => {
        setIsMenuOpen(false);
        setEditingBrand(null);
    };

    const handleSave = async () => {
        if (!formName.trim()) return alert('Brand name is required.');

        setFormSaving(true);
        try {
            if (editingBrand) {
                const res = await fetchWithRefresh(`/api/brands/${editingBrand.id}`, {
                    method: 'PATCH',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ name: formName })
                });
                if (!res.ok) throw new Error('Update failed');
            } else {
                const res = await fetchWithRefresh(`/api/brands`, {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ name: formName })
                });
                if (!res.ok) throw new Error('Create failed');
            }
            fetchBrands();
            closeModal();
        } catch (error) {
            console.error(error);
            alert('Failed to save brand. Check console for details.');
        } finally {
            setFormSaving(false);
        }
    };

    const displayedBrands = brands
        .filter((brand) => {
            const query = searchTerm.trim().toLowerCase();
            if (!query) return true;
            return brand.name.toLowerCase().includes(query);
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
                    <h1 className={styles.heading}>Brands</h1>
                    <button className={styles.actionButton} onClick={() => openModal()}>Add New Brand</button>
                </div>
                <div className={styles.tableWrapper}>
                    <table className={styles.categoryTable}>
                        <thead>
                            <tr>
                                <th>ID</th>
                                <th>Name</th>
                                <th>Created At</th>
                                <th>Actions</th>
                            </tr>
                        </thead>
                        <tbody>
                            {[...Array(5)].map((_, i) => (
                                <TableRowSkeleton key={i} columns={4} />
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
                        <span className={styles.breadcrumbCurrent}>Brands</span>
                    </div>
                    <h1 className={styles.heading}>Brands</h1>
                </div>
                <div className={styles.headerActions}>
                    <Link href="/admin" className={styles.backButton}>← Back to Dashboard</Link>
                    <button className={styles.actionButton} onClick={() => openModal()}>Add New Brand</button>
                </div>
            </div>

            <div className={styles.controls}>
                <input
                    type="text"
                    className={styles.filterInput}
                    placeholder="Search by brand name"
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
                            <th>Created At</th>
                            <th>Actions</th>
                        </tr>
                    </thead>
                    <tbody>
                        {brands.length === 0 ? (
                            <tr>
                                <td colSpan={4} style={{ textAlign: "center", padding: "2rem" }}>No brands found.</td>
                            </tr>
                        ) : displayedBrands.length === 0 ? (
                            <tr>
                                <td colSpan={4} className={styles.noResults}>No brands match the selected filters.</td>
                            </tr>
                        ) : displayedBrands.map(brand => (
                            <tr key={brand.id} className={styles.tableRow}>
                                <td className={styles.tableCell}>{brand.id}</td>
                                <td className={styles.tableCell}><strong>{brand.name}</strong></td>
                                <td className={styles.tableCell}>{new Date(brand.createdAt).toLocaleDateString()}</td>
                                <td className={styles.tableCell}>
                                    <div className={styles.actions}>
                                        <Link href={`/admin/products?search=${encodeURIComponent(brand.name)}`} className={styles.actionButton}>View Products</Link>
                                        <button onClick={() => openModal(brand)} className={styles.actionButton}>Edit</button>
                                        <button onClick={() => deleteBrand(brand.id)} className={styles.actionButton}>Delete</button>
                                    </div>
                                </td>
                            </tr>
                        ))}
                    </tbody>
                </table>
            </div>

            {isMenuOpen && (
                <div className={styles.modalOverlay} onClick={closeModal}>
                    <div className={styles.modal} onClick={e => e.stopPropagation()}>
                        <div className={styles.modalHeader}>
                            <h2 className={styles.modalTitle}>{editingBrand ? 'Edit Brand' : 'Add New Brand'}</h2>
                            <button className={styles.modalClose} onClick={closeModal}>✕</button>
                        </div>
                        <div className={styles.modalBody}>
                            <div className={styles.formGroup}>
                                <label>Brand Name *</label>
                                <input
                                    type="text"
                                    className={styles.formInput}
                                    value={formName}
                                    onChange={e => setFormName(e.target.value)}
                                    placeholder="e.g. The North Face"
                                />
                            </div>
                        </div>
                        <div className={styles.modalFooter}>
                            <button className={styles.cancelBtn} onClick={closeModal}>Cancel</button>
                            <button className={styles.saveBtn} onClick={handleSave} disabled={formSaving}>
                                {formSaving ? 'Saving...' : 'Save'}
                            </button>
                        </div>
                    </div>
                </div>
            )}
        </div>
    );
}
