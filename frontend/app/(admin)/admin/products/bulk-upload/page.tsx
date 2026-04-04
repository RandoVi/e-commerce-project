"use client";
import bulkUploadStyles from './page.module.css';
import { useState } from 'react';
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
    const [jsonData, setJsonData] = useState('');
    const [loading, setLoading] = useState(false);
    const [message, setMessage] = useState('');
    const [messageType, setMessageType] = useState<'success' | 'error' | ''>('');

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
                const formData = new FormData();
                formData.append('csvFile', file);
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
                const formData = new FormData();
                formData.append('products', JSON.stringify(jsonPayload));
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
                                Upload a CSV file to bulk create products. Required columns: name, description, price, quantity, sku, category_id, brand, lengthMm, widthMm, heightMm, weightGrams, image_filenames. Use the exact uploaded image filenames so the backend can persist the resolved image URLs.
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
                            </div>
                        </div>
                    )}

                    {/* JSON Upload Section */}
                    {uploadType === 'json' && (
                        <div className={bulkUploadStyles.formGroup}>
                            <h2 style={{ marginTop: 0 }}>JSON Bulk Upload</h2>
                            <p className={bulkUploadStyles.description}>
                                Paste or upload JSON data to bulk create products. Include lengthMm, widthMm, heightMm, and weightGrams for each product. When attaching image files, use imageFilenames with the exact uploaded filenames so the backend can persist the resolved image URLs. If you are uploading JSON without image files, use imageUrls instead.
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
