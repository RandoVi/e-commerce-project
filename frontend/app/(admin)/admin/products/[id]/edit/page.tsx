'use client';

import styles from './page.module.css';
import { useEffect, useState, useCallback } from 'react';
import { fetchWithRefresh } from '../../../../../services/fetchWithRefresh';
import { useRouter, useParams } from 'next/navigation';
import Link from 'next/link';
import Image from 'next/image';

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
    const [loading, setLoading] = useState(true);
    const [submitting, setSubmitting] = useState(false);
    const [error, setError] = useState<string | null>(null);


    const fetchProduct = useCallback(async () => {
        if (!id) return;
        setLoading(true);
        try {
            const res = await fetchWithRefresh(`/api/products/${id}`);
            if (res.ok) {
                const data = await res.json();

                let categoryId: string = data.categoryId || data.category?.id || '';
                if (!categoryId && data.categoryName) {
                    try {
                        const categoriesRes = await fetchWithRefresh('/api/admin/categories');
                        if (categoriesRes.ok) {
                            const categories = await categoriesRes.json();
                            const matchedCategory = Array.isArray(categories)
                                ? categories.find((category: any) =>
                                    category?.name?.toLowerCase() === String(data.categoryName).toLowerCase() ||
                                    category?.slug?.toLowerCase() === String(data.categoryName).toLowerCase())
                                : null;
                            categoryId = matchedCategory?.id ? String(matchedCategory.id) : '';
                        }
                    } catch (categoryError) {
                        console.warn('Failed to resolve product category for edit form', categoryError);
                    }
                }

                setFormData({
                    name: data.name || '',
                    description: data.description || '',
                    price: data.price ?? '',
                    quantity: data.quantity ?? '',
                    categoryId,
                    brand: data.brand || data.brandName || data.brand?.name || '',
                    sku: data.sku || '',
                    lengthMm: data.dimensions?.lengthMm ?? '',
                    widthMm: data.dimensions?.widthMm ?? '',
                    heightMm: data.dimensions?.heightMm ?? '',
                    weightGrams: data.weight?.grams ?? '',
                    active: data.active !== false
                });
                setExistingImages(data.images?.map((img: any) => img.imageUrl) || []);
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

            if (newImages.length > 0 || removedImages.length > 0) {
                // Use FormData for multipart request if new images are provided
                const formDataToSend = new FormData();
                formDataToSend.append('name', formData.name);
                formDataToSend.append('description', formData.description);
                formDataToSend.append('price', formData.price);
                formDataToSend.append('quantity', formData.quantity);
                if (formData.categoryId) formDataToSend.append('categoryId', formData.categoryId);
                if (formData.brand) formDataToSend.append('brand', formData.brand);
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
                        brand: formData.brand,
                        categoryId: formData.categoryId ? parseInt(formData.categoryId) : null,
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
                        <label className={styles.label}>Category ID</label>
                        <input
                            name="categoryId"
                            type="number"
                            value={formData.categoryId}
                            onChange={handleChange}
                            className={styles.input}
                        />
                    </div>
                    <div className={styles.formGroup}>
                        <label className={styles.label}>Brand</label>
                        <input
                            name="brand"
                            value={formData.brand}
                            onChange={handleChange}
                            className={styles.input}
                        />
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
