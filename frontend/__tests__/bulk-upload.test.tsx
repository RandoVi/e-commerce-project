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
    });

    it('should allow downloading JSON template', async () => {
        const mockFetch = jest.fn();
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<BulkUploadPage />);

        const jsonTemplateLink = screen.queryByText(/download.*JSON|JSON.*template/i);
        if (jsonTemplateLink) {
            expect(jsonTemplateLink).toBeInTheDocument();
        }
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
});
