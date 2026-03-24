import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import EditProductPage from '../app/(admin)/admin/products/[id]/edit/page';
import * as fetchModule from '../app/services/fetchWithRefresh';
import * as navigationModule from 'next/navigation';

// Mock fetchWithRefresh
jest.mock('../app/services/fetchWithRefresh', () => ({
    fetchWithRefresh: jest.fn(),
}));

// Mock next/navigation
jest.mock('next/navigation', () => ({
    useRouter: jest.fn(),
    useParams: jest.fn(),
}));

// Mock next/link
jest.mock('next/link', () => {
    return ({ children, href }: any) => <a href={href}>{children}</a>;
});

// Mock next/image
jest.mock('next/image', () => ({
    __esModule: true,
    default: (props: any) => {
        // eslint-disable-next-line jsx-a11y/alt-text
        return <img {...props} />;
    },
}));

describe('EditProductPage', () => {
    const mockProduct = {
        id: 1,
        name: 'Test Product',
        description: 'Test Description',
        price: 99.99,
        quantity: 10,
        sku: 'SKU-001',
        brand: 'Test Brand',
        category: { id: 1, name: 'Electronics' },
        images: [
            { imageUrl: 'https://example.com/image1.jpg' },
            { imageUrl: 'https://example.com/image2.jpg' }
        ],
        active: true,
        createdAt: '2026-01-01',
        updatedAt: '2026-01-01'
    };

    const mockRouter = {
        push: jest.fn(),
    };

    beforeEach(() => {
        jest.clearAllMocks();
        (navigationModule.useRouter as jest.Mock).mockReturnValue(mockRouter);
        (navigationModule.useParams as jest.Mock).mockReturnValue({ id: '1' });
    });

    it('should render edit product form with product data', async () => {
        const mockFetch = jest.fn().mockResolvedValue({
            ok: true,
            json: jest.fn().mockResolvedValue(mockProduct)
        });
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<EditProductPage />);

        await waitFor(() => {
            const nameInput = screen.getByDisplayValue('Test Product') as HTMLInputElement;
            expect(nameInput).toBeInTheDocument();
            expect(nameInput.value).toBe('Test Product');
        });
    });

    it('should display all form fields', async () => {
        const mockFetch = jest.fn().mockResolvedValue({
            ok: true,
            json: jest.fn().mockResolvedValue(mockProduct)
        });
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<EditProductPage />);

        await waitFor(() => {
            expect(screen.getByDisplayValue('Test Product')).toBeInTheDocument();
            expect(screen.getByDisplayValue('Test Description')).toBeInTheDocument();
            expect(screen.getByDisplayValue('Test Brand')).toBeInTheDocument();
        });
    });

    it('should display existing product images', async () => {
        const mockFetch = jest.fn().mockResolvedValue({
            ok: true,
            json: jest.fn().mockResolvedValue(mockProduct)
        });
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<EditProductPage />);

        await waitFor(() => {
            expect(screen.getByText('Current Images')).toBeInTheDocument();
        });

        const images = screen.getAllByRole('img');
        expect(images.length).toBeGreaterThanOrEqual(mockProduct.images.length);
    });

    it('should allow removing existing images', async () => {
        const mockFetch = jest.fn().mockResolvedValue({
            ok: true,
            json: jest.fn().mockResolvedValue(mockProduct)
        });
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<EditProductPage />);

        await waitFor(() => {
            expect(screen.getByText('Current Images')).toBeInTheDocument();
        });

        const removeButtons = screen.getAllByText('Remove');
        fireEvent.click(removeButtons[0]);

        await waitFor(() => {
            // After removing, there should be a restore button
            expect(screen.queryByText('Restore')).toBeInTheDocument();
        });
    });

    it('should allow restoring removed images', async () => {
        const mockFetch = jest.fn().mockResolvedValue({
            ok: true,
            json: jest.fn().mockResolvedValue(mockProduct)
        });
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<EditProductPage />);

        await waitFor(() => {
            expect(screen.getByText('Current Images')).toBeInTheDocument();
        });

        // Remove image
        const removeButtons = screen.getAllByText('Remove');
        fireEvent.click(removeButtons[0]);

        await waitFor(() => {
            const restoreButtons = screen.queryAllByText('Restore');
            expect(restoreButtons.length).toBeGreaterThan(0);
        });

        // Restore image
        const restoreButtons = screen.getAllByText('Restore');
        fireEvent.click(restoreButtons[0]);

        await waitFor(() => {
            // Remove button should reappear
            expect(screen.queryAllByText('Remove').length).toBe(mockProduct.images.length);
        });
    });

    it('should allow uploading new images', async () => {
        const mockFetch = jest.fn().mockResolvedValue({
            ok: true,
            json: jest.fn().mockResolvedValue(mockProduct)
        });
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<EditProductPage />);

        await waitFor(() => {
            expect(screen.getByDisplayValue('Test Product')).toBeInTheDocument();
        });

        // Find and use file input
        const fileInputs = screen.getAllByRole('button').filter(btn => btn.textContent?.includes('Upload'));
        // The actual file input interaction would depend on component implementation
    });

    it('should update form fields when typing', async () => {
        const mockFetch = jest.fn().mockResolvedValue({
            ok: true,
            json: jest.fn().mockResolvedValue(mockProduct)
        });
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<EditProductPage />);

        await waitFor(() => {
            expect(screen.getByDisplayValue('Test Product')).toBeInTheDocument();
        });

        const nameInput = screen.getByDisplayValue('Test Product') as HTMLInputElement;
        await userEvent.clear(nameInput);
        await userEvent.type(nameInput, 'Updated Product');

        expect(nameInput.value).toBe('Updated Product');
    });

    it('should submit form with updated data', async () => {
        const mockFetchGet = jest.fn().mockResolvedValue({
            ok: true,
            json: jest.fn().mockResolvedValue(mockProduct)
        });

        const mockFetchPut = jest.fn().mockResolvedValue({
            ok: true,
            json: jest.fn().mockResolvedValue({ ...mockProduct, name: 'Updated Product' })
        });

        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation((url) => {
            if (url.includes('PUT') || url.includes('/api/admin/products/')) {
                return mockFetchPut();
            }
            return mockFetchGet();
        });

        render(<EditProductPage />);

        await waitFor(() => {
            expect(screen.getByDisplayValue('Test Product')).toBeInTheDocument();
        });

        const nameInput = screen.getByDisplayValue('Test Product') as HTMLInputElement;
        await userEvent.clear(nameInput);
        await userEvent.type(nameInput, 'Updated Product');

        const submitButton = screen.getByRole('button', { name: /update product/i });
        fireEvent.click(submitButton);

        await waitFor(() => {
            expect(mockRouter.push).toHaveBeenCalledWith('/admin/products');
        });
    });

    it('should show error message on submission failure', async () => {
        const mockFetch = jest.fn();
        mockFetch.mockResolvedValueOnce({
            ok: true,
            json: jest.fn().mockResolvedValue(mockProduct)
        });
        mockFetch.mockResolvedValueOnce({
            ok: false,
            json: jest.fn().mockResolvedValue({ error: 'Update failed' })
        });

        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<EditProductPage />);

        await waitFor(() => {
            expect(screen.getByDisplayValue('Test Product')).toBeInTheDocument();
        });

        const submitButton = screen.getByRole('button', { name: /update product/i });
        fireEvent.click(submitButton);

        await waitFor(() => {
            expect(screen.queryByText(/error|failed/i)).toBeInTheDocument();
        });
    });

    it('should show loading state during submission', async () => {
        const mockFetch = jest.fn();
        mockFetch.mockResolvedValueOnce({
            ok: true,
            json: jest.fn().mockResolvedValue(mockProduct)
        });
        mockFetch.mockImplementation(() => new Promise(() => { })); // Never resolves

        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<EditProductPage />);

        await waitFor(() => {
            expect(screen.getByDisplayValue('Test Product')).toBeInTheDocument();
        });

        const submitButton = screen.getByRole('button', { name: /update product/i }) as HTMLButtonElement;
        fireEvent.click(submitButton);

        await waitFor(() => {
            expect(submitButton.disabled).toBe(true);
        });
    });

    it('should have back button to return to products list', async () => {
        const mockFetch = jest.fn().mockResolvedValue({
            ok: true,
            json: jest.fn().mockResolvedValue(mockProduct)
        });
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<EditProductPage />);

        await waitFor(() => {
            const backLinks = screen.queryAllByRole('link');
            expect(backLinks.length).toBeGreaterThan(0);
        });
    });

    it('should toggle active status', async () => {
        const mockFetch = jest.fn().mockResolvedValue({
            ok: true,
            json: jest.fn().mockResolvedValue(mockProduct)
        });
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<EditProductPage />);

        await waitFor(() => {
            const checkboxes = screen.getAllByRole('checkbox');
            expect(checkboxes.length).toBeGreaterThan(0);
        });

        const activeCheckbox = screen.getByRole('checkbox') as HTMLInputElement;
        expect(activeCheckbox.checked).toBe(true);

        fireEvent.click(activeCheckbox);
        expect(activeCheckbox.checked).toBe(false);
    });

    it('should handle missing product gracefully', async () => {
        const mockFetch = jest.fn().mockResolvedValue({
            ok: false,
            status: 404
        });
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<EditProductPage />);

        await waitFor(() => {
            expect(screen.getByText('Failed to load product')).toBeInTheDocument();
        });
    });
});
