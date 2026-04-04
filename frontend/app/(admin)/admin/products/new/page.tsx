"use client";
import styles from './page.module.css';

import { useEffect, useState } from 'react';
import { fetchWithRefresh } from '../../../../services/fetchWithRefresh';
import { useRouter } from 'next/navigation';
import Link from 'next/link';
import Image from 'next/image';

export default function NewProductPage() {
    const router = useRouter();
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
        weightGrams: ''
    });
    const [images, setImages] = useState<File[]>([]);
    const [previewUrls, setPreviewUrls] = useState<string[]>([]);
    const [error, setError] = useState<string | null>(null);
    const [submitting, setSubmitting] = useState(false);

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
        return () => {
            previewUrls.forEach((url) => URL.revokeObjectURL(url));
        };
    }, [previewUrls]);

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

            const hasImages = images.length > 0;
            let res: Response;

            if (hasImages) {
                const formDataToSend = new FormData();
                formDataToSend.append('name', formData.name);
                formDataToSend.append('description', formData.description);
                formDataToSend.append('price', formData.price);
                formDataToSend.append('quantity', formData.quantity);
                if (formData.categoryId) formDataToSend.append('categoryId', formData.categoryId);
                if (formData.brand) formDataToSend.append('brand', formData.brand);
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
                        brand: formData.brand || null,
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
                        <label className={styles.label}>Category ID</label>
                        <input name="categoryId" type="number" value={formData.categoryId} onChange={handleChange} className={styles.input} />
                    </div>
                    <div className={styles.formGroup}>
                        <label className={styles.label}>Brand</label>
                        <input name="brand" value={formData.brand} onChange={handleChange} className={styles.input} />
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
