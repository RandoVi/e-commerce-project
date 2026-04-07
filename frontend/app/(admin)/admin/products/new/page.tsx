"use client";
import styles from './page.module.css';

import { useEffect, useState } from 'react';
import { fetchWithRefresh } from '../../../../services/fetchWithRefresh';
import { useRouter } from 'next/navigation';
import Link from 'next/link';
import Image from 'next/image';

interface CategoryOption {
    id: number;
    name: string;
}

interface TypeOption {
    id: number;
    name: string;
}

interface BrandOption {
    id: number;
    name: string;
}

export default function NewProductPage() {
    const router = useRouter();
    const [formData, setFormData] = useState({
        name: '',
        description: '',
        price: '',
        quantity: '',
        categoryId: '',
        typeIds: [] as string[],
        brand: '',
        sku: '',
        lengthMm: '',
        widthMm: '',
        heightMm: '',
        weightGrams: ''
    });
    const [categories, setCategories] = useState<CategoryOption[]>([]);
    const [types, setTypes] = useState<TypeOption[]>([]);
    const [brands, setBrands] = useState<BrandOption[]>([]);
    const [loadingOptions, setLoadingOptions] = useState(true);
    const [images, setImages] = useState<File[]>([]);
    const [previewUrls, setPreviewUrls] = useState<string[]>([]);
    const [error, setError] = useState<string | null>(null);
    const [submitting, setSubmitting] = useState(false);
    const [typesExpanded, setTypesExpanded] = useState(false);

    const handleChange = (e: React.ChangeEvent<HTMLInputElement | HTMLTextAreaElement | HTMLSelectElement>) => {
        setFormData({ ...formData, [e.target.name]: e.target.value });
    };

    const handleImageChange = (e: React.ChangeEvent<HTMLInputElement>) => {
        const files = Array.from(e.target.files || []);
        previewUrls.forEach((url) => URL.revokeObjectURL(url));
        setImages(files);

        // Create preview URLs
        const urls = files.map(file => URL.createObjectURL(file));
        setPreviewUrls(urls);
    };

    const removeImage = (index: number) => {
        URL.revokeObjectURL(previewUrls[index]);
        const newImages = images.filter((_, i) => i !== index);
        const newPreviewUrls = previewUrls.filter((_, i) => i !== index);
        setImages(newImages);
        setPreviewUrls(newPreviewUrls);
    };

    useEffect(() => {
        const fetchOptions = async () => {
            setLoadingOptions(true);
            try {
                const [categoriesRes, typesRes, brandsRes] = await Promise.all([
                    fetchWithRefresh('/api/admin/categories', { method: 'GET' }),
                    fetchWithRefresh('/api/product-types', { method: 'GET' }),
                    fetchWithRefresh('/api/brands', { method: 'GET' })
                ]);

                if (!categoriesRes || !('ok' in categoriesRes) || !categoriesRes.ok ||
                    !typesRes || !('ok' in typesRes) || !typesRes.ok ||
                    !brandsRes || !('ok' in brandsRes) || !brandsRes.ok) {
                    return;
                }

                const categoriesData = await categoriesRes.json();
                const typesData = await typesRes.json();
                const brandsData = await brandsRes.json();

                setCategories(Array.isArray(categoriesData) ? categoriesData : []);
                setTypes(Array.isArray(typesData) ? typesData : []);
                setBrands(Array.isArray(brandsData) ? brandsData : []);
            } catch (optionsError) {
                console.error(optionsError);
            } finally {
                setLoadingOptions(false);
            }
        };

        fetchOptions();

        return () => {
            previewUrls.forEach((url) => URL.revokeObjectURL(url));
        };
    }, [previewUrls]);

    const toggleType = (typeId: string) => {
        setFormData((prev) => {
            const isSelected = prev.typeIds.includes(typeId);
            return {
                ...prev,
                typeIds: isSelected
                    ? prev.typeIds.filter((id) => id !== typeId)
                    : [...prev.typeIds, typeId]
            };
        });
    };

    const handleSubmit = async (e: React.FormEvent) => {
        e.preventDefault();
        setSubmitting(true);
        setError(null);

        try {
            const price = Number(formData.price);
            const quantity = Number(formData.quantity);
            const lengthMm = Number(formData.lengthMm);
            const widthMm = Number(formData.widthMm);
            const heightMm = Number(formData.heightMm);
            const weightGrams = Number(formData.weightGrams);

            if (!Number.isFinite(price) || price <= 0 ||
                !Number.isInteger(quantity) || quantity < 0 ||
                !Number.isInteger(lengthMm) || lengthMm <= 0 ||
                !Number.isInteger(widthMm) || widthMm <= 0 ||
                !Number.isInteger(heightMm) || heightMm <= 0 ||
                !Number.isInteger(weightGrams) || weightGrams <= 0) {
                setError('Please provide valid numeric values for price, quantity, dimensions, and weight.');
                setSubmitting(false);
                return;
            }

            if (categories.length > 0 && !formData.categoryId) {
                setError('Please select a category.');
                setSubmitting(false);
                return;
            }

            if (types.length > 0 && formData.typeIds.length === 0) {
                setError('Please select at least one product type.');
                setSubmitting(false);
                return;
            }

            const hasImages = images.length > 0;
            let res: Response;
            const selectedBrandName = brands.find((brand) => String(brand.id) === formData.brand)?.name || null;

            if (hasImages) {
                const formDataToSend = new FormData();
                formDataToSend.append('name', formData.name);
                formDataToSend.append('description', formData.description);
                formDataToSend.append('price', formData.price);
                formDataToSend.append('quantity', formData.quantity);
                if (formData.categoryId) {
                    formDataToSend.append('categoryId', formData.categoryId);
                }
                formData.typeIds.forEach((typeId) => formDataToSend.append('typeIds', typeId));
                if (selectedBrandName) formDataToSend.append('brand', selectedBrandName);
                formDataToSend.append('sku', formData.sku);
                if (formData.lengthMm) formDataToSend.append('lengthMm', formData.lengthMm);
                if (formData.widthMm) formDataToSend.append('widthMm', formData.widthMm);
                if (formData.heightMm) formDataToSend.append('heightMm', formData.heightMm);
                if (formData.weightGrams) formDataToSend.append('weightGrams', formData.weightGrams);

                images.forEach(image => {
                    formDataToSend.append('images', image);
                });

                res = await fetchWithRefresh(`/api/admin/products/with-images`, {
                    method: 'POST',
                    body: formDataToSend
                });
            } else {
                res = await fetchWithRefresh(`/api/admin/products`, {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({
                        name: formData.name,
                        description: formData.description,
                        price,
                        quantity,
                        sku: formData.sku,
                        categoryId: formData.categoryId ? Number(formData.categoryId) : null,
                        typeIds: formData.typeIds.map((typeId) => Number(typeId)),
                        brand: selectedBrandName,
                        imageUrls: [],
                        lengthMm,
                        widthMm,
                        heightMm,
                        weightGrams
                    })
                });
            }

            if (res.ok) {
                router.push('/admin/products');
            } else {
                const error = await res.text();
                setError('Failed to create product: ' + error);
            }
        } catch (err) {
            console.error(err);
            setError('Error creating product');
        } finally {
            setSubmitting(false);
        }
    };

    return (
        <div className={styles.container}>
            <div className={styles.header}>
                <h1 className={styles.heading}>Add New Product</h1>
                <Link href="/admin/products" className={styles.backButton}>← Back to Products</Link>
            </div>

            {error && <div className={styles.error}>{error}</div>}

            <form onSubmit={handleSubmit} className={styles.form}>
                <div className={styles.formGroup}>
                    <label className={styles.label}>Name *</label>
                    <input name="name" value={formData.name} onChange={handleChange} required className={styles.input} />
                </div>

                <div className={styles.formGroup}>
                    <label className={styles.label}>Description</label>
                    <textarea name="description" value={formData.description} onChange={handleChange} rows={4} className={styles.input} />
                </div>

                <div className={styles.formRow}>
                    <div className={styles.formGroup}>
                        <label className={styles.label}>Price *</label>
                        <input name="price" type="number" step="0.01" value={formData.price} onChange={handleChange} required className={styles.input} />
                    </div>
                    <div className={styles.formGroup}>
                        <label className={styles.label}>Stock Quantity *</label>
                        <input name="quantity" type="number" value={formData.quantity} onChange={handleChange} required className={styles.input} />
                    </div>
                </div>

                <div className={styles.formRow}>
                    <div className={styles.formGroup}>
                        <label className={styles.label}>Category *</label>
                        <select
                            name="categoryId"
                            value={formData.categoryId}
                            onChange={handleChange}
                            className={styles.input}
                            required
                            disabled={loadingOptions}
                        >
                            <option value="">Select a category</option>
                            {categories.map((category) => (
                                <option key={category.id} value={String(category.id)}>{category.name}</option>
                            ))}
                        </select>
                    </div>
                    <div className={styles.formGroup}>
                        <label className={styles.label}>Brand</label>
                        <select
                            name="brand"
                            value={formData.brand}
                            onChange={handleChange}
                            className={styles.input}
                            disabled={loadingOptions}
                        >
                            <option value="">Select a brand (optional)</option>
                            {brands.map((brand) => (
                                <option key={brand.id} value={String(brand.id)}>{brand.name}</option>
                            ))}
                        </select>
                    </div>
                </div>

                <div className={styles.formGroup}>
                    <label className={styles.label}>Product Types *</label>
                    <div className={styles.toggleSection}>
                        <button
                            type="button"
                            className={styles.toggleButton}
                            onClick={() => setTypesExpanded((prev) => !prev)}
                            disabled={loadingOptions}
                        >
                            {typesExpanded ? 'Hide product types' : 'Choose product types'}
                            <span className={styles.toggleMeta}>{formData.typeIds.length} selected</span>
                        </button>

                        {typesExpanded && (
                            <div className={styles.toggleList}>
                                {types.length === 0 ? (
                                    <p className={styles.helperText}>No product types available.</p>
                                ) : (
                                    <div className={styles.typeGrid}>
                                        {types.map((type) => (
                                            <label key={type.id} className={styles.checkboxRow}>
                                                <input
                                                    type="checkbox"
                                                    checked={formData.typeIds.includes(String(type.id))}
                                                    onChange={() => toggleType(String(type.id))}
                                                    disabled={loadingOptions}
                                                />
                                                <span>{type.name}</span>
                                            </label>
                                        ))}
                                    </div>
                                )}
                            </div>
                        )}
                    </div>
                    <div className={styles.selectedTypes}>
                        {formData.typeIds.length === 0 ? (
                            <span className={styles.helperText}>No product types selected yet.</span>
                        ) : (
                            types
                                .filter((type) => formData.typeIds.includes(String(type.id)))
                                .map((type) => (
                                    <span key={type.id} className={styles.selectedTypeTag}>{type.name}</span>
                                ))
                        )}
                    </div>
                </div>


                <div className={styles.formRow}>
                    <div className={styles.formGroup}>
                        <label className={styles.label}>Length (mm) *</label>
                        <input name="lengthMm" type="number" value={formData.lengthMm} onChange={handleChange} required min="1" className={styles.input} />
                    </div>
                    <div className={styles.formGroup}>
                        <label className={styles.label}>Width (mm) *</label>
                        <input name="widthMm" type="number" value={formData.widthMm} onChange={handleChange} required min="1" className={styles.input} />
                    </div>
                    <div className={styles.formGroup}>
                        <label className={styles.label}>Height (mm) *</label>
                        <input name="heightMm" type="number" value={formData.heightMm} onChange={handleChange} required min="1" className={styles.input} />
                    </div>
                    <div className={styles.formGroup}>
                        <label className={styles.label}>Weight (g) *</label>
                        <input name="weightGrams" type="number" value={formData.weightGrams} onChange={handleChange} required min="1" className={styles.input} />
                    </div>
                </div>

                <div className={styles.formGroup}>
                    <label className={styles.label}>SKU *</label>
                    <input name="sku" value={formData.sku} onChange={handleChange} required className={styles.input} />
                </div>

                <div className={styles.formGroup}>
                    <label className={styles.label}>Product Images (Optional)</label>
                    <input
                        type="file"
                        multiple
                        accept="image/*"
                        onChange={handleImageChange}
                        className={styles.input}
                    />
                    <p className={styles.helperText}>Accepted formats: JPG, PNG, GIF, WebP (Max 5MB per file)</p>
                </div>

                {previewUrls.length > 0 && (
                    <div className={styles.imagePreview}>
                        <h3>Preview Images</h3>
                        <div className={styles.previewGrid}>
                            {previewUrls.map((url, index) => (
                                <div key={index} className={styles.previewItem}>
                                    <Image src={url} alt={`Preview ${index}`} width={100} height={100} className={styles.previewImage} />
                                    <button
                                        type="button"
                                        onClick={() => removeImage(index)}
                                        className={styles.removeButton}
                                    >
                                        Remove
                                    </button>
                                </div>
                            ))}
                        </div>
                    </div>
                )}

                <div className={styles.buttonGroup}>
                    <button type="submit" disabled={submitting} className={styles.submitButton}>
                        {submitting ? 'Creating...' : 'Create Product'}
                    </button>
                    <Link href="/admin/products" className={styles.cancelButton}>Cancel</Link>
                </div>
            </form>
        </div>
    );
}
