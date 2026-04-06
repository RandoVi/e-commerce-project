"use client";
import bulkUploadStyles from './page.module.css';
import { useEffect, useMemo, useState } from 'react';
import { fetchWithRefresh } from '../../../../services/fetchWithRefresh';
import { useRouter } from 'next/navigation';
import Link from 'next/link';

const CSV_TEMPLATE = `name,description,price,quantity,sku,category_id,brand,lengthMm,widthMm,heightMm,weightGrams,image_filenames
Wireless Headphones,Premium wireless headphones,129.99,50,WBH-001,1,AudioPro,250,180,80,420,"headphones1.jpg,headphones2.jpg"
Mechanical Keyboard,Gaming keyboard,149.99,75,KBD-001,1,GamerGear,440,140,40,850,keyboard.jpg`;

const JSON_TEMPLATE = `{
    "products": [
        {
            "name": "Wireless Headphones",
            "description": "Premium wireless headphones",
            "price": 129.99,
            "quantity": 50,
            "sku": "WBH-001",
            "categoryId": 1,
            "brand": "AudioPro",
            "lengthMm": 250,
            "widthMm": 180,
            "heightMm": 80,
            "weightGrams": 420,
            "imageFilenames": ["headphones1.jpg", "headphones2.jpg"]
        },
        {
            "name": "Mechanical Keyboard",
            "description": "Gaming keyboard",
            "price": 149.99,
            "quantity": 75,
            "sku": "KBD-001",
            "categoryId": 1,
            "brand": "GamerGear",
            "lengthMm": 440,
            "widthMm": 140,
            "heightMm": 40,
            "weightGrams": 850,
            "imageFilenames": ["keyboard.jpg"]
        }
    ]
}`;

export default function BulkUploadPage() {
    const router = useRouter();
    const [uploadType, setUploadType] = useState<'csv' | 'json'>('csv');
    const [file, setFile] = useState<File | null>(null);
    const [imageFiles, setImageFiles] = useState<File[] | null>(null);
    const [imageMappingMode, setImageMappingMode] = useState<'filename' | 'order'>('filename');
    const [csvRowLabels, setCsvRowLabels] = useState<string[]>([]);
    const [orderImageCounts, setOrderImageCounts] = useState<number[]>([]);
    const [jsonData, setJsonData] = useState('');
    const [loading, setLoading] = useState(false);
    const [message, setMessage] = useState('');
    const [messageType, setMessageType] = useState<'success' | 'error' | ''>('');

    const orderMappingPreview = useMemo(() => {
        if (imageMappingMode !== 'order') {
            return {
                rows: [] as Array<{ row: number; productLabel: string; assignedImages: string[] }>,
                unassignedImages: [] as string[]
            };
        }

        const images = imageFiles ?? [];
        if (images.length === 0) {
            return {
                rows: [] as Array<{ row: number; productLabel: string; assignedImages: string[] }>,
                unassignedImages: [] as string[]
            };
        }

        let rowLabels: string[] = [];

        if (uploadType === 'json') {
            try {
                const payload = JSON.parse(jsonData);
                if (Array.isArray(payload?.products)) {
                    rowLabels = payload.products.map((product: { name?: string }, index: number) =>
                        product?.name?.trim() ? product.name.trim() : `Row ${index + 1}`
                    );
                }
            } catch {
                rowLabels = [];
            }
        } else {
            rowLabels = csvRowLabels;
        }

        const rowCount = Math.max(rowLabels.length, 0);
        const counts = orderImageCounts.length === rowCount
            ? orderImageCounts
            : new Array(rowCount).fill(0).map((_, index) => index < images.length ? 1 : 0);

        const previewRows: Array<{ row: number; productLabel: string; assignedImages: string[] }> = [];
        let imagePointer = 0;
        for (let index = 0; index < rowCount; index++) {
            const count = Math.max(0, Number.isFinite(counts[index]) ? counts[index] : 0);
            const assignedImages = images.slice(imagePointer, imagePointer + count).map(file => file.name);
            imagePointer += count;
            previewRows.push({
                row: index + 1,
                productLabel: rowLabels[index] || `Row ${index + 1}`,
                assignedImages
            });
        }

        const unassignedImages = images.slice(imagePointer).map(file => file.name);
        return { rows: previewRows, unassignedImages };
    }, [imageMappingMode, imageFiles, uploadType, jsonData, csvRowLabels, orderImageCounts]);

    useEffect(() => {
        if (imageMappingMode !== 'order') {
            setOrderImageCounts([]);
            return;
        }

        const images = imageFiles ?? [];
        const rowCount = uploadType === 'csv'
            ? csvRowLabels.length
            : (() => {
                try {
                    const payload = JSON.parse(jsonData);
                    return Array.isArray(payload?.products) ? payload.products.length : 0;
                } catch {
                    return 0;
                }
            })();

        if (rowCount <= 0) {
            setOrderImageCounts([]);
            return;
        }

        setOrderImageCounts(prev => {
            const resized = new Array(rowCount).fill(0).map((_, index) => prev[index] ?? 0);
            const hasAnyAssigned = resized.some(v => v > 0);
            if (!hasAnyAssigned) {
                for (let index = 0; index < Math.min(rowCount, images.length); index++) {
                    resized[index] = 1;
                }
            }
            return resized;
        });
    }, [imageMappingMode, imageFiles, uploadType, csvRowLabels, jsonData]);

    const updateRowImageCount = (rowIndex: number, value: number) => {
        setOrderImageCounts(prev => {
            const next = [...prev];
            const safeValue = Number.isFinite(value) ? Math.max(0, Math.floor(value)) : 0;
            next[rowIndex] = safeValue;
            return next;
        });
    };

    const readFileAsText = async (targetFile: File): Promise<string> => {
        if (typeof targetFile.text === 'function') {
            return targetFile.text();
        }

        return new Promise((resolve, reject) => {
            const reader = new FileReader();
            reader.onload = () => resolve(typeof reader.result === 'string' ? reader.result : '');
            reader.onerror = () => reject(reader.error ?? new Error('Unable to read file'));
            reader.readAsText(targetFile);
        });
    };

    const handleFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
        const selectedFile = e.target.files?.[0];
        if (selectedFile) {
            if (uploadType === 'csv') {
                if (selectedFile.type !== 'text/csv' && !selectedFile.name.endsWith('.csv')) {
                    setMessage('Please select a CSV file');
                    setMessageType('error');
                    setFile(null);
                    return;
                }

                void readFileAsText(selectedFile).then((content) => {
                    const lines = content
                        .split(/\r?\n/)
                        .map(line => line.trim())
                        .filter(line => line.length > 0);

                    if (lines.length <= 1) {
                        setCsvRowLabels([]);
                        return;
                    }

                    const labels = lines.slice(1).map((line, index) => {
                        if (line.startsWith('"')) {
                            const endQuoteIndex = line.indexOf('"', 1);
                            if (endQuoteIndex > 1) {
                                return line.slice(1, endQuoteIndex).trim() || `Row ${index + 1}`;
                            }
                        }

                        const firstColumn = line.split(',')[0]?.trim();
                        return firstColumn || `Row ${index + 1}`;
                    });

                    setCsvRowLabels(labels);
                }).catch(() => {
                    setCsvRowLabels([]);
                });
            } else {
                if (selectedFile.type !== 'application/json' && !selectedFile.name.endsWith('.json')) {
                    setMessage('Please select a JSON file');
                    setMessageType('error');
                    setFile(null);
                    return;
                }
            }
            setFile(selectedFile);
            setMessage('');
        }
    };

    const handleImageFilesChange = (e: React.ChangeEvent<HTMLInputElement>) => {
        const files = e.target.files ? Array.from(e.target.files) : null;
        if (files && files.length > 0) {
            // Basic client-side validation for image types
            const allowed = ['image/jpeg', 'image/png', 'image/gif', 'image/webp'];
            for (const f of files) {
                if (!allowed.includes(f.type)) {
                    setMessage('Only image files (jpg, png, gif, webp) are allowed');
                    setMessageType('error');
                    return;
                }
            }
            setImageFiles(files);
            setMessage('');
        } else {
            setImageFiles(null);
        }
    };

    const handleJsonChange = (e: React.ChangeEvent<HTMLTextAreaElement>) => {
        setJsonData(e.target.value);
    };

    const handleSubmit = async (e: React.FormEvent) => {
        e.preventDefault();

        if (uploadType === 'csv' && !file) {
            setMessage('Please select a CSV file');
            setMessageType('error');
            return;
        }

        if (uploadType === 'json' && !jsonData.trim()) {
            setMessage('Please enter JSON data');
            setMessageType('error');
            return;
        }

        setLoading(true);
        try {
            if (uploadType === 'csv') {
                await uploadCsv();
            } else {
                await uploadJson();
            }
        } finally {
            setLoading(false);
        }
    };

    const uploadCsv = async () => {
        if (!file) return;

        try {
            // If image files were selected, send multipart to csv-with-files endpoint
            if (imageFiles && imageFiles.length > 0) {
                if (imageMappingMode === 'order' && orderMappingPreview.unassignedImages.length > 0) {
                    setMessage('Some images are unassigned. Increase image counts per row or remove extra files.');
                    setMessageType('error');
                    return;
                }

                const formData = new FormData();
                formData.append('csvFile', file);
                formData.append('imageMappingMode', imageMappingMode);
                if (imageMappingMode === 'order') {
                    formData.append('orderImageCounts', JSON.stringify(orderImageCounts));
                }
                imageFiles.forEach(f => formData.append('images', f));

                const res = await fetchWithRefresh(`/api/admin/products/bulk-upload-csv-with-files`, {
                    method: 'POST',
                    body: formData
                });

                if (res.ok) {
                    const result = await res.json();
                    setMessage(`Success! ${result.successCount} products created, ${result.failureCount || 0} failed`);
                    setMessageType('success');
                    setFile(null);
                    setImageFiles(null);
                    setTimeout(() => router.push('/admin/products'), 2000);
                    return;
                } else {
                    const error = await res.text();
                    setMessage(`Upload failed: ${error}`);
                    setMessageType('error');
                    return;
                }
            }

            // No images - fall back to existing CSV endpoint
            const formData = new FormData();
            formData.append('file', file);

            const res = await fetchWithRefresh(`/api/admin/products/bulk-upload-csv`, {
                method: 'POST',
                body: formData
            });

            if (res.ok) {
                const result = await res.json();
                setMessage(`Success! ${result.successCount} products created, ${result.failureCount || 0} failed`);
                setMessageType('success');
                setFile(null);
                setTimeout(() => {
                    router.push('/admin/products');
                }, 2000);
            } else {
                const error = await res.text();
                setMessage(`Upload failed: ${error}`);
                setMessageType('error');
            }
        } catch (error) {
            console.error(error);
            setMessage('Error uploading CSV file');
            setMessageType('error');
        }
    };

    const uploadJson = async () => {
        try {
            const jsonPayload = JSON.parse(jsonData);

            // If images are attached, send multipart to json-with-files endpoint
            if (imageFiles && imageFiles.length > 0) {
                if (imageMappingMode === 'order' && orderMappingPreview.unassignedImages.length > 0) {
                    setMessage('Some images are unassigned. Increase image counts per row or remove extra files.');
                    setMessageType('error');
                    return;
                }

                const formData = new FormData();
                formData.append('products', JSON.stringify(jsonPayload));
                formData.append('imageMappingMode', imageMappingMode);
                if (imageMappingMode === 'order') {
                    formData.append('orderImageCounts', JSON.stringify(orderImageCounts));
                }
                imageFiles.forEach(f => formData.append('images', f));

                const res = await fetchWithRefresh(`/api/admin/products/bulk-upload-json-with-files`, {
                    method: 'POST',
                    body: formData
                });

                if (res.ok) {
                    const result = await res.json();
                    setMessage(`Success! ${result.successCount} products created, ${result.failureCount || 0} failed`);
                    setMessageType('success');
                    setJsonData('');
                    setImageFiles(null);
                    setTimeout(() => router.push('/admin/products'), 2000);
                    return;
                } else {
                    const error = await res.text();
                    setMessage(`Upload failed: ${error}`);
                    setMessageType('error');
                    return;
                }
            }

            // No images - existing JSON endpoint
            const res = await fetchWithRefresh(`/api/admin/products/bulk-upload-json`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(jsonPayload)
            });

            if (res.ok) {
                const result = await res.json();
                setMessage(`Success! ${result.successCount} products created, ${result.failureCount || 0} failed`);
                setMessageType('success');
                setJsonData('');
                setTimeout(() => {
                    router.push('/admin/products');
                }, 2000);
            } else {
                const error = await res.text();
                setMessage(`Upload failed: ${error}`);
                setMessageType('error');
            }
        } catch (error) {
            console.error(error);
            if (error instanceof SyntaxError) {
                setMessage('Invalid JSON format. Please check your data and try again.');
            } else {
                setMessage('Error uploading JSON data');
            }
            setMessageType('error');
        }
    };

    return (
        <div className={bulkUploadStyles.container}>
            <div className={bulkUploadStyles.pageHeader}>
                <h1 className={bulkUploadStyles.heading}>Bulk Upload Products</h1>
                <Link href="/admin/products" className={bulkUploadStyles.backButton}>← Back to Products</Link>
            </div>

            <div className={bulkUploadStyles.uploadForm}>
                <form onSubmit={handleSubmit} className={bulkUploadStyles.form}>
                    {/* Upload Type Selector */}
                    <div className={bulkUploadStyles.formGroup}>
                        <label className={bulkUploadStyles.label}>Upload Format</label>
                        <div className={bulkUploadStyles.radioGroup}>
                            <label className={bulkUploadStyles.radioLabel}>
                                <input
                                    type="radio"
                                    value="csv"
                                    checked={uploadType === 'csv'}
                                    onChange={(e) => {
                                        setUploadType('csv');
                                        setFile(null);
                                        setJsonData('');
                                        setImageFiles(null);
                                        setMessage('');
                                    }}
                                />
                                CSV File Upload
                            </label>
                            <label className={bulkUploadStyles.radioLabel}>
                                <input
                                    type="radio"
                                    value="json"
                                    checked={uploadType === 'json'}
                                    onChange={(e) => {
                                        setUploadType('json');
                                        setFile(null);
                                        setJsonData('');
                                        setImageFiles(null);
                                        setMessage('');
                                    }}
                                />
                                JSON Paste/Upload
                            </label>
                        </div>
                    </div>

                    {/* CSV Upload Section */}
                    {uploadType === 'csv' && (
                        <div className={bulkUploadStyles.formGroup}>
                            <h2 style={{ marginTop: 0 }}>CSV File Upload</h2>
                            <p className={bulkUploadStyles.description}>
                                Upload a CSV file to bulk create products. Required columns: name, description, price, quantity, sku, category_id, brand, lengthMm, widthMm, heightMm, weightGrams, image_filenames. Choose filename mapping (strict) or order mapping (first product uses first image).
                            </p>

                            <div className={bulkUploadStyles.csvTemplate}>
                                <h3>CSV Template</h3>
                                <pre className={bulkUploadStyles.templateCode}>
                                    {CSV_TEMPLATE}
                                </pre>
                                <button
                                    type="button"
                                    onClick={() => downloadCsvTemplate()}
                                    className={bulkUploadStyles.downloadButton}
                                >
                                    Download CSV Template
                                </button>
                            </div>

                            <div className={bulkUploadStyles.fileInput}>
                                <label className={bulkUploadStyles.label}>Select CSV File</label>
                                <input
                                    type="file"
                                    accept=".csv,text/csv"
                                    onChange={handleFileChange}
                                    className={bulkUploadStyles.input}
                                />
                                {file && (
                                    <p className={bulkUploadStyles.selectedFile}>Selected: {file.name}</p>
                                )}
                            </div>

                            <div style={{ marginTop: '1rem' }}>
                                <label className={bulkUploadStyles.label}>Attach Image Files (optional)</label>
                                <input
                                    type="file"
                                    accept="image/*"
                                    multiple
                                    onChange={handleImageFilesChange}
                                    className={bulkUploadStyles.input}
                                />
                                {imageFiles && imageFiles.length > 0 && (
                                    <p className={bulkUploadStyles.selectedFile}>{imageFiles.length} images selected</p>
                                )}
                                {imageFiles && imageFiles.length > 0 && (
                                    <div style={{ marginTop: '0.5rem' }}>
                                        <label className={bulkUploadStyles.label}>Image Mapping Mode</label>
                                        <div className={bulkUploadStyles.radioGroup}>
                                            <label className={bulkUploadStyles.radioLabel}>
                                                <input
                                                    type="radio"
                                                    value="filename"
                                                    checked={imageMappingMode === 'filename'}
                                                    onChange={() => setImageMappingMode('filename')}
                                                />
                                                Match by filename (recommended)
                                            </label>
                                            <label className={bulkUploadStyles.radioLabel}>
                                                <input
                                                    type="radio"
                                                    value="order"
                                                    checked={imageMappingMode === 'order'}
                                                    onChange={() => setImageMappingMode('order')}
                                                />
                                                Match by order (row 1 → image 1)
                                            </label>
                                        </div>
                                        {orderMappingPreview.rows.length > 0 && (
                                            <div style={{ marginTop: '0.75rem' }}>
                                                <label className={bulkUploadStyles.label}>Order Mapping Preview</label>
                                                <table className={bulkUploadStyles.productTable}>
                                                    <thead>
                                                        <tr>
                                                            <th>Row</th>
                                                            <th>Product</th>
                                                            <th>Image Count</th>
                                                            <th>Assigned Images</th>
                                                        </tr>
                                                    </thead>
                                                    <tbody>
                                                        {orderMappingPreview.rows.map((preview, index) => (
                                                            <tr key={`${preview.row}-${preview.productLabel}`}>
                                                                <td>{preview.row}</td>
                                                                <td>{preview.productLabel}</td>
                                                                <td>
                                                                    <input
                                                                        type="number"
                                                                        min={0}
                                                                        value={orderImageCounts[index] ?? 0}
                                                                        onChange={(event) => updateRowImageCount(index, Number(event.target.value))}
                                                                        className={bulkUploadStyles.input}
                                                                    />
                                                                </td>
                                                                <td>{preview.assignedImages.join(', ') || 'No images assigned'}</td>
                                                            </tr>
                                                        ))}
                                                    </tbody>
                                                </table>
                                                {orderMappingPreview.unassignedImages.length > 0 && (
                                                    <p className={bulkUploadStyles.description} style={{ marginTop: '0.5rem' }}>
                                                        Unassigned images: {orderMappingPreview.unassignedImages.join(', ')}
                                                    </p>
                                                )}
                                            </div>
                                        )}
                                    </div>
                                )}
                            </div>
                        </div>
                    )}

                    {/* JSON Upload Section */}
                    {uploadType === 'json' && (
                        <div className={bulkUploadStyles.formGroup}>
                            <h2 style={{ marginTop: 0 }}>JSON Bulk Upload</h2>
                            <p className={bulkUploadStyles.description}>
                                Paste or upload JSON data to bulk create products. Include lengthMm, widthMm, heightMm, and weightGrams for each product. With images attached, choose filename mapping (uses imageFilenames) or order mapping (first product uses first image).
                            </p>

                            <div className={bulkUploadStyles.jsonTemplate}>
                                <h3>JSON Format</h3>
                                <pre className={bulkUploadStyles.templateCode}>
                                    {JSON_TEMPLATE}
                                </pre>
                                <button
                                    type="button"
                                    onClick={() => downloadJsonTemplate()}
                                    className={bulkUploadStyles.downloadButton}
                                >
                                    Download JSON Template
                                </button>
                            </div>

                            <div className={bulkUploadStyles.jsonInput}>
                                <label className={bulkUploadStyles.label}>JSON Data</label>
                                <textarea
                                    value={jsonData}
                                    onChange={handleJsonChange}
                                    className={bulkUploadStyles.textarea}
                                    placeholder="Paste your JSON here or upload a JSON file..."
                                    rows={10}
                                />
                                <label className={bulkUploadStyles.label} style={{ marginTop: '1rem' }}>Or Upload JSON File</label>
                                <input
                                    type="file"
                                    accept=".json,application/json"
                                    onChange={(e) => {
                                        const file = e.target.files?.[0];
                                        if (file) {
                                            const reader = new FileReader();
                                            reader.onload = (event) => {
                                                setJsonData(event.target?.result as string);
                                            };
                                            reader.readAsText(file);
                                        }
                                    }}
                                    className={bulkUploadStyles.input}
                                />

                                <div style={{ marginTop: '1rem' }}>
                                    <label className={bulkUploadStyles.label}>Attach Image Files (optional)</label>
                                    <input
                                        type="file"
                                        accept="image/*"
                                        multiple
                                        onChange={handleImageFilesChange}
                                        className={bulkUploadStyles.input}
                                    />
                                    {imageFiles && imageFiles.length > 0 && (
                                        <p className={bulkUploadStyles.selectedFile}>{imageFiles.length} images selected</p>
                                    )}
                                    {imageFiles && imageFiles.length > 0 && (
                                        <div style={{ marginTop: '0.5rem' }}>
                                            <label className={bulkUploadStyles.label}>Image Mapping Mode</label>
                                            <div className={bulkUploadStyles.radioGroup}>
                                                <label className={bulkUploadStyles.radioLabel}>
                                                    <input
                                                        type="radio"
                                                        value="filename"
                                                        checked={imageMappingMode === 'filename'}
                                                        onChange={() => setImageMappingMode('filename')}
                                                    />
                                                    Match by filename (recommended)
                                                </label>
                                                <label className={bulkUploadStyles.radioLabel}>
                                                    <input
                                                        type="radio"
                                                        value="order"
                                                        checked={imageMappingMode === 'order'}
                                                        onChange={() => setImageMappingMode('order')}
                                                    />
                                                    Match by order (row 1 → image 1)
                                                </label>
                                            </div>
                                            {orderMappingPreview.rows.length > 0 && (
                                                <div style={{ marginTop: '0.75rem' }}>
                                                    <label className={bulkUploadStyles.label}>Order Mapping Preview</label>
                                                    <table className={bulkUploadStyles.productTable}>
                                                        <thead>
                                                            <tr>
                                                                <th>Row</th>
                                                                <th>Product</th>
                                                                <th>Image Count</th>
                                                                <th>Assigned Images</th>
                                                            </tr>
                                                        </thead>
                                                        <tbody>
                                                            {orderMappingPreview.rows.map((preview, index) => (
                                                                <tr key={`${preview.row}-${preview.productLabel}`}>
                                                                    <td>{preview.row}</td>
                                                                    <td>{preview.productLabel}</td>
                                                                    <td>
                                                                        <input
                                                                            type="number"
                                                                            min={0}
                                                                            value={orderImageCounts[index] ?? 0}
                                                                            onChange={(event) => updateRowImageCount(index, Number(event.target.value))}
                                                                            className={bulkUploadStyles.input}
                                                                        />
                                                                    </td>
                                                                    <td>{preview.assignedImages.join(', ') || 'No images assigned'}</td>
                                                                </tr>
                                                            ))}
                                                        </tbody>
                                                    </table>
                                                    {orderMappingPreview.unassignedImages.length > 0 && (
                                                        <p className={bulkUploadStyles.description} style={{ marginTop: '0.5rem' }}>
                                                            Unassigned images: {orderMappingPreview.unassignedImages.join(', ')}
                                                        </p>
                                                    )}
                                                </div>
                                            )}
                                        </div>
                                    )}
                                </div>
                            </div>
                        </div>
                    )}

                    {message && (
                        <div className={`${bulkUploadStyles.message} ${bulkUploadStyles[messageType]}`}>
                            {message}
                        </div>
                    )}

                    <div className={bulkUploadStyles.buttonGroup}>
                        <button
                            type="submit"
                            className={bulkUploadStyles.submitButton}
                            disabled={loading || (uploadType === 'csv' && !file) || (uploadType === 'json' && !jsonData.trim())}
                        >
                            {loading ? 'Uploading...' : 'Upload Products'}
                        </button>
                        <Link href="/admin/products" className={bulkUploadStyles.cancelButton}>Cancel</Link>
                    </div>
                </form>
            </div>
        </div>
    );
}

function downloadCsvTemplate() {
    const csv = CSV_TEMPLATE;

    const blob = new Blob([csv], { type: 'text/csv' });
    const url = window.URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = 'products_csv_template.csv';
    a.click();
    window.URL.revokeObjectURL(url);
}

function downloadJsonTemplate() {
    const blob = new Blob([JSON_TEMPLATE], { type: 'application/json' });
    const url = window.URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = 'products_json_template.json';
    a.click();
    window.URL.revokeObjectURL(url);
}
