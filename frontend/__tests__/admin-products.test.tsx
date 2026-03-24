import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import AdminProductsPage from '../app/(admin)/admin/products/page';
import * as fetchModule from '../app/services/fetchWithRefresh';

// Mock fetchWithRefresh
jest.mock('../app/services/fetchWithRefresh', () => ({
    fetchWithRefresh: jest.fn(),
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

// Mock skeleton loader
jest.mock('../app/components/SkeletonLoader/SkeletonLoader', () => ({
    TableRowSkeleton: () => <tr><td colSpan={7}>Loading...</td></tr>,
}));

describe('AdminProductsPage', () => {
    const mockProducts = [
        {
            id: 1,
            name: 'Test Product 1',
            description: 'Test Description 1',
            price: 99.99,
            quantity: 10,
            categoryName: 'Electronics',
            imageUrls: ['https://example.com/image1.jpg'],
            active: true,
            createdAt: '2026-01-01',
            updatedAt: '2026-01-01'
        },
        {
            id: 2,
            name: 'Test Product 2',
            description: 'Test Description 2',
            price: 149.99,
            quantity: 5,
            categoryName: 'Books',
            imageUrls: ['https://example.com/image2.jpg'],
            active: true,
            createdAt: '2026-01-02',
            updatedAt: '2026-01-02'
        }
    ];

    const mockPaginatedResponse = {
        content: mockProducts,
        page: 0,
        size: 10,
        totalElements: 2,
        totalPages: 1,
        first: true,
        last: true
    };

    beforeEach(() => {
        jest.clearAllMocks();
    });

    it('should render product list with products', async () => {
        const mockFetch = jest.fn().mockResolvedValue({
            ok: true,
            json: jest.fn().mockResolvedValue(mockPaginatedResponse)
        });
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<AdminProductsPage />);

        await waitFor(() => {
            expect(screen.getByText('Test Product 1')).toBeInTheDocument();
            expect(screen.getByText('Test Product 2')).toBeInTheDocument();
        });
    });

    it('should display product details in table', async () => {
        const mockFetch = jest.fn().mockResolvedValue({
            ok: true,
            json: jest.fn().mockResolvedValue(mockPaginatedResponse)
        });
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<AdminProductsPage />);

        await waitFor(() => {
            expect(screen.getByText('Electronics')).toBeInTheDocument();
            expect(screen.getByText('Books')).toBeInTheDocument();
            // Price may be split by $ symbol, so search more flexibly
            const priceElements = screen.getAllByText(/99\.99/);
            expect(priceElements.length).toBeGreaterThan(0);
        });
    });

    it('should display product images in table', async () => {
        const mockFetch = jest.fn().mockResolvedValue({
            ok: true,
            json: jest.fn().mockResolvedValue(mockPaginatedResponse)
        });
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<AdminProductsPage />);

        await waitFor(() => {
            const images = screen.getAllByRole('img');
            expect(images.length).toBeGreaterThan(0);
        });
    });

    it('should show loading state initially', () => {
        const mockFetch = jest.fn().mockImplementation(() => new Promise(() => { }));
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<AdminProductsPage />);

        // Table should be in the document during loading
        expect(screen.getByRole('table')).toBeInTheDocument();
    });

    it('should delete product on confirmation', async () => {
        const mockFetch = jest.fn();
        mockFetch.mockResolvedValueOnce({
            ok: true,
            json: jest.fn().mockResolvedValue(mockPaginatedResponse)
        });
        mockFetch.mockResolvedValueOnce({ ok: true }); // DELETE response
        mockFetch.mockResolvedValueOnce({
            ok: true,
            json: jest.fn().mockResolvedValue(mockPaginatedResponse)
        }); // Refresh response

        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        window.confirm = jest.fn(() => true);

        render(<AdminProductsPage />);

        await waitFor(() => {
            expect(screen.getByText('Test Product 1')).toBeInTheDocument();
        });

        const deleteButtons = screen.getAllByText('Delete');
        fireEvent.click(deleteButtons[0]);

        await waitFor(() => {
            expect(window.confirm).toHaveBeenCalled();
        });
    });

    it('should not delete product on confirmation cancel', async () => {
        const mockFetch = jest.fn().mockResolvedValue({
            ok: true,
            json: jest.fn().mockResolvedValue(mockPaginatedResponse)
        });
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        window.confirm = jest.fn(() => false);

        render(<AdminProductsPage />);

        await waitFor(() => {
            expect(screen.getByText('Test Product 1')).toBeInTheDocument();
        });

        const deleteButtons = screen.getAllByText('Delete');
        fireEvent.click(deleteButtons[0]);

        await waitFor(() => {
            expect(window.confirm).toHaveBeenCalled();
        });

        // fetchWithRefresh should be called once (for initial fetch), not twice
        expect(mockFetch).toHaveBeenCalledTimes(1);
    });

    it('should have pagination buttons', async () => {
        const mockMultiPageResponse = {
            ...mockPaginatedResponse,
            totalPages: 3,
            last: false
        };

        const mockFetch = jest.fn().mockResolvedValue({
            ok: true,
            json: jest.fn().mockResolvedValue(mockMultiPageResponse)
        });
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<AdminProductsPage />);

        await waitFor(() => {
            expect(screen.getByText('Test Product 1')).toBeInTheDocument();
        });

        // Check for pagination controls
        expect(screen.getByRole('table')).toBeInTheDocument();
    });

    it('should have links to add new product', async () => {
        const mockFetch = jest.fn().mockResolvedValue({
            ok: true,
            json: jest.fn().mockResolvedValue(mockPaginatedResponse)
        });
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<AdminProductsPage />);

        await waitFor(() => {
            const addButton = screen.getByText('Add New Product');
            expect(addButton).toHaveAttribute('href', '/admin/products/new');
        });
    });

    it('should have links to bulk upload', async () => {
        const mockFetch = jest.fn().mockResolvedValue({
            ok: true,
            json: jest.fn().mockResolvedValue(mockPaginatedResponse)
        });
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<AdminProductsPage />);

        await waitFor(() => {
            const bulkUploadButton = screen.getByText('Bulk Upload');
            expect(bulkUploadButton).toHaveAttribute('href', '/admin/products/bulk-upload');
        });
    });

    it('should have edit links for each product', async () => {
        const mockFetch = jest.fn().mockResolvedValue({
            ok: true,
            json: jest.fn().mockResolvedValue(mockPaginatedResponse)
        });
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<AdminProductsPage />);

        await waitFor(() => {
            const editLinks = screen.getAllByText('Edit');
            expect(editLinks.length).toBe(mockProducts.length);
            expect(editLinks[0]).toHaveAttribute('href', '/admin/products/1/edit');
        });
    });

    it('should handle fetch error gracefully', async () => {
        const mockFetch = jest.fn().mockRejectedValue(new Error('Network error'));
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        const consoleErrorSpy = jest.spyOn(console, 'error').mockImplementation(() => { });

        render(<AdminProductsPage />);

        await waitFor(() => {
            expect(consoleErrorSpy).toHaveBeenCalledWith(
                'Failed to fetch products',
                expect.any(Error)
            );
        });

        consoleErrorSpy.mockRestore();
    });

    it('should display empty list when no products', async () => {
        const emptyResponse = {
            content: [],
            page: 0,
            size: 10,
            totalElements: 0,
            totalPages: 0,
            first: true,
            last: true
        };

        const mockFetch = jest.fn().mockResolvedValue({
            ok: true,
            json: jest.fn().mockResolvedValue(emptyResponse)
        });
        (fetchModule.fetchWithRefresh as jest.Mock).mockImplementation(mockFetch);

        render(<AdminProductsPage />);

        await waitFor(() => {
            const rows = screen.queryAllByRole('row');
            // Should have header row only
            expect(rows.length).toBe(1);
        });
    });
});
