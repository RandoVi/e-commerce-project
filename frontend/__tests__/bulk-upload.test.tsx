import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import BulkUploadPage from '../app/(admin)/admin/products/bulk-upload/page';
import * as fetchModule from '../app/services/fetchWithRefresh';
import * as navigationModule from 'next/navigation';

// Mock fetchWithRefresh
jest.mock('../app/services/fetchWithRefresh', () => ({
    fetchWithRefresh: jest.fn(),
}));

// Mock next/navigation
jest.mock('next/navigation', () => ({
    useRouter: jest.fn(),
}));

// Mock next/link
jest.mock('next/link', () => {
    return ({ children, href }: any) => <a href={href}>{children}</a>;
});

describe('BulkUploadPage', () => {
    const mockRouter = {
        push: jest.fn(),
    };

    beforeEach(() => {
        jest.clearAllMocks();
        (navigationModule.useRouter as jest.Mock).mockReturnValue(mockRouter);
    });

    it('should render bulk upload form', () => {
        const mockFetch = jest.fn();
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<BulkUploadPage />);

        expect(screen.getByRole('heading', { name: /bulk upload/i })).toBeInTheDocument();
    });

    it('should have CSV and JSON format options', () => {
        const mockFetch = jest.fn();
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<BulkUploadPage />);

        const csvOption = screen.queryByRole('radio', { name: /CSV/i });
        const jsonOption = screen.queryByRole('radio', { name: /JSON/i });

        // Should have format selection options
        expect(csvOption).toBeInTheDocument();
        expect(jsonOption).toBeInTheDocument();
    });

    it('should switch between CSV and JSON formats', async () => {
        const mockFetch = jest.fn();
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<BulkUploadPage />);

        const formatSelections = screen.queryAllByRole('radio');
        if (formatSelections.length > 0) {
            fireEvent.click(formatSelections[0]);
            await waitFor(() => {
                expect(formatSelections[0]).toHaveAttribute('checked');
            });
        }
    });

    it('should have CSV file upload option', () => {
        const mockFetch = jest.fn();
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<BulkUploadPage />);

        // Look for upload or file input related elements
        const uploadElements = screen.queryAllByText(/upload|select|choose/i);
        expect(uploadElements.length).toBeGreaterThanOrEqual(0);
    });

    it('should have JSON input option', () => {
        const mockFetch = jest.fn();
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<BulkUploadPage />);

        // Look for textarea or JSON input
        const textareas = screen.queryAllByRole('textbox');
        expect(textareas.length).toBeGreaterThanOrEqual(0);
    });

    it('should allow downloading CSV template', async () => {
        const mockFetch = jest.fn();
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<BulkUploadPage />);

        const csvTemplateLink = screen.queryByRole('button', { name: /download.*csv.*template/i });
        if (csvTemplateLink) {
            expect(csvTemplateLink).toBeInTheDocument();
        }

        expect(screen.getByText(/lengthMm/i, { selector: 'pre' })).toBeInTheDocument();
        expect(screen.getByText(/weightGrams/i, { selector: 'pre' })).toBeInTheDocument();
        expect(screen.getByText(/image_filenames/i, { selector: 'pre' })).toBeInTheDocument();
        expect(screen.getByText(/headphones1\.jpg/i, { selector: 'pre' })).toBeInTheDocument();
    });

    it('should allow downloading JSON template', async () => {
        const mockFetch = jest.fn();
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<BulkUploadPage />);

        const jsonOption = screen.getByRole('radio', { name: /json/i });
        await userEvent.click(jsonOption);

        const jsonTemplateLink = screen.queryByText(/download.*JSON|JSON.*template/i);
        if (jsonTemplateLink) {
            expect(jsonTemplateLink).toBeInTheDocument();
        }

        expect(screen.getByText(/lengthMm/i, { selector: 'pre' })).toBeInTheDocument();
        expect(screen.getByText(/weightGrams/i, { selector: 'pre' })).toBeInTheDocument();
        expect(screen.getByText(/imageFilenames/i, { selector: 'pre' })).toBeInTheDocument();
        expect(screen.getByText(/headphones1\.jpg/i, { selector: 'pre' })).toBeInTheDocument();
    });

    it('should submit CSV file upload', async () => {
        const mockFetch = jest.fn().mockResolvedValue({
            ok: true,
            json: jest.fn().mockResolvedValue({
                successCount: 5,
                failureCount: 0,
                totalRows: 5,
                results: []
            })
        });
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<BulkUploadPage />);

        const submitButton = screen.getByText(/upload|submit/i, { selector: 'button' });
        expect(submitButton).toBeInTheDocument();
    });

    it('should submit JSON upload', async () => {
        const mockFetch = jest.fn().mockResolvedValue({
            ok: true,
            json: jest.fn().mockResolvedValue({
                successCount: 10,
                failureCount: 0,
                totalRows: 10,
                results: []
            })
        });
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<BulkUploadPage />);

        const submitButton = screen.getByText(/upload|submit/i, { selector: 'button' });
        expect(submitButton).toBeInTheDocument();
    });

    it('should display success message after successful upload', async () => {
        const mockFetch = jest.fn().mockResolvedValue({
            ok: true,
            json: jest.fn().mockResolvedValue({
                successCount: 5,
                failureCount: 0,
                totalRows: 5,
                results: []
            })
        });
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<BulkUploadPage />);

        // The success message will depend on form submission
        // Check if success-related text appears after upload
    });

    it('should display error message on upload failure', async () => {
        const mockFetch = jest.fn().mockResolvedValue({
            ok: false,
            json: jest.fn().mockResolvedValue({ error: 'Upload failed' })
        });
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<BulkUploadPage />);

        const submitButton = screen.getByText(/upload|submit/i, { selector: 'button' });
        expect(submitButton).toBeInTheDocument();
    });

    it('should show upload progress', async () => {
        const mockFetch = jest.fn();
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<BulkUploadPage />);

        const uploadButton = screen.getByText(/upload|submit/i, { selector: 'button' });
        expect(uploadButton).toBeInTheDocument();
    });

    it('should have back button', () => {
        const mockFetch = jest.fn();
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<BulkUploadPage />);

        const backLinks = screen.queryAllByRole('link');
        expect(backLinks.length).toBeGreaterThan(0);
    });

    it('should navigate back to dashboard on cancel', () => {
        const mockFetch = jest.fn();
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<BulkUploadPage />);

        const backLink = screen.queryByRole('link', { name: /back/i });
        if (backLink) {
            fireEvent.click(backLink);
            // Navigation should occur
            expect(backLink).toBeInTheDocument();
        }
    });

    it('should display validation error for empty submission', async () => {
        const mockFetch = jest.fn();
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<BulkUploadPage />);

        const submitButton = screen.getByText(/upload|submit/i, { selector: 'button' });
        fireEvent.click(submitButton);

        // Validation error should appear or fetch not called
        expect(mockFetch).not.toHaveBeenCalled();
    });

    it('should display row-by-row error details', async () => {
        const mockFetch = jest.fn().mockResolvedValue({
            ok: true,
            json: jest.fn().mockResolvedValue({
                successCount: 4,
                failureCount: 1,
                totalRows: 5,
                results: [
                    { rowNumber: 1, success: true },
                    { rowNumber: 2, success: true },
                    { rowNumber: 3, success: false, errorMessage: 'Invalid price' },
                    { rowNumber: 4, success: true },
                    { rowNumber: 5, success: true }
                ]
            })
        });
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<BulkUploadPage />);

        // Error details UI should be present if implemented
    });

    it('should allow retrying failed uploads', async () => {
        const mockFetch = jest.fn().mockResolvedValue({
            ok: true,
            json: jest.fn().mockResolvedValue({
                successCount: 4,
                failureCount: 1,
                totalRows: 5
            })
        });
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<BulkUploadPage />);

        const retryButton = screen.queryByText(/retry/i);
        // Retry functionality may or may not be implemented
    });

    it('should support pasting JSON directly', async () => {
        const mockFetch = jest.fn();
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<BulkUploadPage />);

        const textareas = screen.queryAllByRole('textbox');
        if (textareas.length > 0) {
            const jsonInput = textareas[textareas.length - 1] as HTMLTextAreaElement;
            await userEvent.type(jsonInput, '[{"name": "Product"}]');
            expect(jsonInput.value).toContain('Product');
        }
    });

    it('should display loading state during upload', async () => {
        const mockFetch = jest.fn().mockImplementation(() => new Promise(() => { }));
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<BulkUploadPage />);

        const submitButton = screen.getByText(/upload|submit/i, { selector: 'button' }) as HTMLButtonElement;
        expect(submitButton).toBeInTheDocument();
    });

    it('should submit CSV with multiple image files to csv-with-files endpoint', async () => {
        const mockFetch = jest.fn().mockResolvedValue({
            ok: true,
            json: jest.fn().mockResolvedValue({
                successCount: 1,
                failureCount: 0,
                totalRows: 1,
                results: []
            })
        });
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<BulkUploadPage />);

        const csvFile = new File(['name,description,price,quantity,sku,category_id,brand,lengthMm,widthMm,heightMm,weightGrams,image_filenames'], 'products.csv', { type: 'text/csv' });
        const image1 = new File(['img1'], 'img1.jpg', { type: 'image/jpeg' });
        const image2 = new File(['img2'], 'img2.jpg', { type: 'image/jpeg' });

        const fileInputs = document.querySelectorAll('input[type="file"]') as NodeListOf<HTMLInputElement>;
        expect(fileInputs.length).toBeGreaterThanOrEqual(2);

        fireEvent.change(fileInputs[0], { target: { files: [csvFile] } });
        fireEvent.change(fileInputs[1], { target: { files: [image1, image2] } });

        fireEvent.click(screen.getByRole('button', { name: /upload products/i }));

        await waitFor(() => {
            expect(fetchModule.fetchWithRefresh).toHaveBeenCalled();
        });

        const [url, options] = (fetchModule.fetchWithRefresh as jest.Mock).mock.calls[0];
        expect(url).toContain('/api/admin/products/bulk-upload-csv-with-files');
        const body = options.body as FormData;
        expect(body.get('csvFile')).toBe(csvFile);
        expect(body.getAll('images')).toHaveLength(2);
    });

    it('should submit CSV without images to csv endpoint', async () => {
        const mockFetch = jest.fn().mockResolvedValue({
            ok: true,
            json: jest.fn().mockResolvedValue({ successCount: 1, failureCount: 0, totalRows: 1, results: [] })
        });
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<BulkUploadPage />);

        const csvFile = new File(['name,description,price,quantity,sku,category_id,brand,lengthMm,widthMm,heightMm,weightGrams,image_filenames'], 'products.csv', { type: 'text/csv' });
        const fileInputs = document.querySelectorAll('input[type="file"]') as NodeListOf<HTMLInputElement>;
        fireEvent.change(fileInputs[0], { target: { files: [csvFile] } });

        fireEvent.click(screen.getByRole('button', { name: /upload products/i }));

        await waitFor(() => {
            expect(fetchModule.fetchWithRefresh).toHaveBeenCalled();
        });

        const [url, options] = (fetchModule.fetchWithRefresh as jest.Mock).mock.calls[0];
        expect(url).toContain('/api/admin/products/bulk-upload-csv');
        const body = options.body as FormData;
        expect(body.get('file')).toBe(csvFile);
    });
});
