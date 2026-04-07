'use client';

import styles from './page.module.css';
import { useEffect, useState, useCallback } from 'react';
import { fetchWithRefresh } from '../../../../../services/fetchWithRefresh';
import { useRouter, useParams } from 'next/navigation';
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

export default function EditProductPage() {
    const router = useRouter();
    const params = useParams();
    const id = params.id;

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
        weightGrams: '',
        active: true
    });
    const [existingImages, setExistingImages] = useState<string[]>([]);
    const [newImages, setNewImages] = useState<File[]>([]);
    const [newImagePreviews, setNewImagePreviews] = useState<string[]>([]);
    const [removedImages, setRemovedImages] = useState<string[]>([]);
    const [categories, setCategories] = useState<CategoryOption[]>([]);
    const [types, setTypes] = useState<TypeOption[]>([]);
    const [brands, setBrands] = useState<BrandOption[]>([]);
    const [loadingOptions, setLoadingOptions] = useState(true);
    const [loading, setLoading] = useState(true);
    const [submitting, setSubmitting] = useState(false);
    const [error, setError] = useState<string | null>(null);


    const fetchProduct = useCallback(async () => {
        if (!id) return;
        setLoading(true);
        try {
            const [adminRes, detailsRes] = await Promise.all([
                fetchWithRefresh(`/api/admin/products/${id}`),
                fetchWithRefresh(`/api/products/${id}`)
            ]);

            if (adminRes.ok && detailsRes.ok) {
                const adminData = await adminRes.json();
                const detailsData = await detailsRes.json();

                setFormData({
                    name: adminData.name || detailsData.name || '',
                    description: adminData.description || detailsData.description || '',
                    price: adminData.price ?? detailsData.price ?? '',
                    quantity: adminData.quantity ?? detailsData.quantity ?? '',
                    categoryId: adminData.categoryId
                        ? String(adminData.categoryId)
                        : (detailsData.category?.id ? String(detailsData.category.id) : ''),
                    typeIds: Array.isArray(adminData.typeIds)
                        ? adminData.typeIds.map((typeId: number) => String(typeId))
                        : [],
                    brand: adminData.brandId ? String(adminData.brandId) : '',
                    sku: adminData.sku || detailsData.sku || '',
                    lengthMm: detailsData.dimensions?.lengthMm ?? '',
                    widthMm: detailsData.dimensions?.widthMm ?? '',
                    heightMm: detailsData.dimensions?.heightMm ?? '',
                    weightGrams: detailsData.weight?.grams ?? '',
                    active: adminData.active !== false
                });
                setExistingImages(
                    Array.isArray(adminData.imageUrls)
                        ? adminData.imageUrls
                        : (detailsData.images?.map((img: any) => img.imageUrl) || [])
                );
            } else {
                setError('Failed to load product');
            }
        } catch (err) {
            console.error('Failed to fetch product', err);
            setError('Error loading product');
        } finally {
            setLoading(false);
        }
    }, [id]);

    useEffect(() => {
        if (id) fetchProduct();
    }, [id, fetchProduct]);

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
    }, []);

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

    const handleChange = (e: React.ChangeEvent<HTMLInputElement | HTMLTextAreaElement | HTMLSelectElement>) => {
        const { name, value, type } = e.target;
        const val = type === 'checkbox' ? (e.target as HTMLInputElement).checked : value;
        setFormData({ ...formData, [name]: val });
    };

    const handleNewImageChange = (e: React.ChangeEvent<HTMLInputElement>) => {
        const files = Array.from(e.target.files || []);
        newImagePreviews.forEach((url) => URL.revokeObjectURL(url));
        setNewImages(files);

        // Create preview URLs
        const urls = files.map(file => URL.createObjectURL(file));
        setNewImagePreviews(urls);
    };

    const removeNewImage = (index: number) => {
        URL.revokeObjectURL(newImagePreviews[index]);
        const newImagesList = newImages.filter((_, i) => i !== index);
        const newPreviewList = newImagePreviews.filter((_, i) => i !== index);
        setNewImages(newImagesList);
        setNewImagePreviews(newPreviewList);
    };

    useEffect(() => {
        return () => {
            newImagePreviews.forEach((url) => URL.revokeObjectURL(url));
        };
    }, [newImagePreviews]);

    const removeExistingImage = (imageUrl: string) => {
        setExistingImages(existingImages.filter(img => img !== imageUrl));
        setRemovedImages([...removedImages, imageUrl]);
    };

    const restoreRemovedImage = (imageUrl: string) => {
        setExistingImages([...existingImages, imageUrl]);
        setRemovedImages(removedImages.filter(img => img !== imageUrl));
    };

    const handleSubmit = async (e: React.FormEvent) => {
        e.preventDefault();
        setSubmitting(true);
        setError(null);

        try {
            const price = Number(formData.price);
            const quantity = Number(formData.quantity);
            const parsedLength = formData.lengthMm ? Number(formData.lengthMm) : null;
            const parsedWidth = formData.widthMm ? Number(formData.widthMm) : null;
            const parsedHeight = formData.heightMm ? Number(formData.heightMm) : null;
            const parsedWeight = formData.weightGrams ? Number(formData.weightGrams) : null;

            if (!Number.isFinite(price) || price <= 0 || !Number.isInteger(quantity) || quantity < 0) {
                setError('Please provide valid price and quantity values.');
                setSubmitting(false);
                return;
            }

            if ((parsedLength !== null && (!Number.isInteger(parsedLength) || parsedLength <= 0)) ||
                (parsedWidth !== null && (!Number.isInteger(parsedWidth) || parsedWidth <= 0)) ||
                (parsedHeight !== null && (!Number.isInteger(parsedHeight) || parsedHeight <= 0)) ||
                (parsedWeight !== null && (!Number.isInteger(parsedWeight) || parsedWeight <= 0))) {
                setError('Dimensions and weight must be positive integers.');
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

            const selectedBrandName = brands.find((brand) => String(brand.id) === formData.brand)?.name || null;

            if (newImages.length > 0 || removedImages.length > 0) {
                // Use FormData for multipart request if new images are provided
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
                formDataToSend.append('active', formData.active.toString());
                if (formData.lengthMm) formDataToSend.append('lengthMm', formData.lengthMm);
                if (formData.widthMm) formDataToSend.append('widthMm', formData.widthMm);
                if (formData.heightMm) formDataToSend.append('heightMm', formData.heightMm);
                if (formData.weightGrams) formDataToSend.append('weightGrams', formData.weightGrams);

                // Add existing images that weren't removed
                const imagesToKeep = existingImages.filter(img => !removedImages.includes(img));
                imagesToKeep.forEach(imgUrl => {
                    formDataToSend.append('existingImageUrls', imgUrl);
                });

                // Add new images
                newImages.forEach(image => {
                    formDataToSend.append('newImages', image);
                });

                const res = await fetchWithRefresh(`/api/admin/products/${id}/with-images`, {
                    method: 'PUT',
                    body: formDataToSend
                });

                if (!res.ok) {
                    const error = await res.text();
                    setError('Failed to update product: ' + error);
                    return;
                }
            } else {
                // No image changes, use JSON request
                const res = await fetchWithRefresh(`/api/admin/products/${id}`, {
                    method: 'PUT',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({
                        name: formData.name,
                        description: formData.description,
                        price,
                        quantity,
                        sku: formData.sku,
                        brand: selectedBrandName,
                        categoryId: formData.categoryId ? parseInt(formData.categoryId) : null,
                        typeIds: formData.typeIds.map((typeId) => Number(typeId)),
                        imageUrls: existingImages,
                        active: formData.active,
                        lengthMm: parsedLength,
                        widthMm: parsedWidth,
                        heightMm: parsedHeight,
                        weightGrams: parsedWeight
                    })
                });

                if (!res.ok) {
                    const error = await res.text();
                    setError('Failed to update product: ' + error);
                    return;
                }
            }

            router.push('/admin/products');
        } catch (err) {
            console.error(err);
            setError('Error updating product');
        } finally {
            setSubmitting(false);
        }
    };

    if (loading) return <div className={styles.container}><p>Loading...</p></div>;

    return (
        <div className={styles.container}>
            <div className={styles.header}>
                <h1 className={styles.heading}>Edit Product</h1>
                <Link href="/admin/products" className={styles.backButton}>← Back to Products</Link>
            </div>

            {error && <div className={styles.error}>{error}</div>}

            <form onSubmit={handleSubmit} className={styles.form}>
                <div className={styles.formGroup}>
                    <label className={styles.label}>Name *</label>
                    <input
                        name="name"
                        value={formData.name}
                        onChange={handleChange}
                        required
                        className={styles.input}
                    />
                </div>

                <div className={styles.formGroup}>
                    <label className={styles.label}>Description</label>
                    <textarea
                        name="description"
                        value={formData.description}
                        onChange={handleChange}
                        rows={4}
                        className={styles.input}
                    />
                </div>

                <div className={styles.formRow}>
                    <div className={styles.formGroup}>
                        <label className={styles.label}>Price *</label>
                        <input
                            name="price"
                            type="number"
                            step="0.01"
                            value={formData.price}
                            onChange={handleChange}
                            required
                            className={styles.input}
                        />
                    </div>
                    <div className={styles.formGroup}>
                        <label className={styles.label}>Stock Quantity *</label>
                        <input
                            name="quantity"
                            type="number"
                            value={formData.quantity}
                            onChange={handleChange}
                            required
                            className={styles.input}
                        />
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
                        <input
                            name="lengthMm"
                            type="number"
                            min="1"
                            value={formData.lengthMm}
                            onChange={handleChange}
                            className={styles.input}
                        />
                    </div>
                    <div className={styles.formGroup}>
                        <label className={styles.label}>Width (mm) *</label>
                        <input
                            name="widthMm"
                            type="number"
                            min="1"
                            value={formData.widthMm}
                            onChange={handleChange}
                            className={styles.input}
                        />
                    </div>
                    <div className={styles.formGroup}>
                        <label className={styles.label}>Height (mm) *</label>
                        <input
                            name="heightMm"
                            type="number"
                            min="1"
                            value={formData.heightMm}
                            onChange={handleChange}
                            className={styles.input}
                        />
                    </div>
                    <div className={styles.formGroup}>
                        <label className={styles.label}>Weight (g) *</label>
                        <input
                            name="weightGrams"
                            type="number"
                            min="1"
                            value={formData.weightGrams}
                            onChange={handleChange}
                            className={styles.input}
                        />
                    </div>
                </div>

                <div className={styles.formRow}>
                    <div className={styles.formGroup}>
                        <label className={styles.label}>SKU *</label>
                        <input
                            name="sku"
                            value={formData.sku}
                            onChange={handleChange}
                            required
                            className={styles.input}
                        />
                    </div>
                    <div className={styles.formGroup}>
                        <label className={styles.label}>
                            <input
                                type="checkbox"
                                name="active"
                                checked={formData.active}
                                onChange={handleChange}
                            />
                            Active
                        </label>
                    </div>
                </div>

                {/* Existing Images */}
                {existingImages.length > 0 && (
                    <div className={styles.formGroup}>
                        <h3>Current Images</h3>
                        <div className={styles.imageGrid}>
                            {existingImages.map((url, index) => (
                                <div key={index} className={styles.imageItem}>
                                    <Image
                                        src={url}
                                        alt={`Product ${index}`}
                                        width={100}
                                        height={100}
                                        style={{ objectFit: 'cover' }}
                                    />
                                    <button
                                        type="button"
                                        onClick={() => removeExistingImage(url)}
                                        className={styles.removeButton}
                                    >
                                        Remove
                                    </button>
                                </div>
                            ))}
                        </div>
                    </div>
                )}

                {/* Removed Images Recovery */}
                {removedImages.length > 0 && (
                    <div className={styles.formGroup}>
                        <h3>Removed Images (Click to restore)</h3>
                        <div className={styles.imageGrid}>
                            {removedImages.map((url, index) => (
                                <div key={index} className={styles.imageItemRemoved}>
                                    <Image
                                        src={url}
                                        alt={`Removed ${index}`}
                                        width={100}
                                        height={100}
                                        style={{ objectFit: 'cover', opacity: 0.5 }}
                                    />
                                    <button
                                        type="button"
                                        onClick={() => restoreRemovedImage(url)}
                                        className={styles.restoreButton}
                                    >
                                        Restore
                                    </button>
                                </div>
                            ))}
                        </div>
                    </div>
                )}

                {/* New Images Upload */}
                <div className={styles.formGroup}>
                    <label className={styles.label}>Add New Product Images</label>
                    <input
                        type="file"
                        multiple
                        accept="image/*"
                        onChange={handleNewImageChange}
                        className={styles.input}
                    />
                    <p className={styles.helperText}>Accepted formats: JPG, PNG, GIF, WebP (Max 5MB per file)</p>
                </div>

                {newImagePreviews.length > 0 && (
                    <div className={styles.formGroup}>
                        <h3>New Images Preview</h3>
                        <div className={styles.imageGrid}>
                            {newImagePreviews.map((url, index) => (
                                <div key={index} className={styles.imageItem}>
                                    <Image src={url} alt={`Preview ${index}`} width={100} height={100} className={styles.previewImage} />
                                    <button
                                        type="button"
                                        onClick={() => removeNewImage(index)}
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
                    <button
                        type="submit"
                        disabled={submitting}
                        className={styles.submitButton}
                    >
                        {submitting ? 'Updating...' : 'Update Product'}
                    </button>
                    <Link href="/admin/products" className={styles.cancelButton}>
                        Cancel
                    </Link>
                </div>
            </form>
        </div>
    );
}
