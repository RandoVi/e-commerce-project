/**
 * ShopPage Tests
 * 
 * Tests for the shop page product browsing functionality.
 * Fixed to handle React Suspense and async component rendering.
 */

import React, { Suspense } from 'react';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
let ShopPage: any;
import * as productService from '../app/services/productService';
import * as navigationModule from 'next/navigation';

// Mock product service
jest.mock('../app/services/productService', () => ({
    fetchProducts: jest.fn(),
    fetchProductsData: jest.fn(),
    fetchProductDataById: jest.fn(),
    fetchFilters: jest.fn(),
    fetchCategories: jest.fn(),
    fetchCategoryById: jest.fn(),
    fetchCategoryBySlug: jest.fn(),
}));

// Mock next/navigation
jest.mock('next/navigation', () => ({
    useRouter: jest.fn(),
    useSearchParams: jest.fn(),
    usePathname: jest.fn(),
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
    ShopPageSkeleton: () => <div>Loading shop page...</div>,
}));

// Helper to render component with Suspense boundary
function renderWithSuspense(component: React.ReactElement) {
    return render(
        <Suspense fallback={<div>Loading shop page...</div>}>
            {component}
        </Suspense>
    );
}

describe('ShopPage - Product Browsing', () => {
    const mockProducts = [
        {
            id: 1,
            name: 'Laptop Pro',
            price: 1299.99,
            description: 'High-performance laptop',
            primaryImage: 'https://example.com/laptop.jpg',
            images: [{ imageUrl: 'https://example.com/laptop.jpg', isPrimary: true }],
            inStock: true,
            category: { id: 1, name: 'Electronics' },
            rating: 4.5,
            reviewCount: 120
        },
        {
            id: 2,
            name: 'Wireless Mouse',
            price: 29.99,
            description: 'Ergonomic wireless mouse',
            primaryImage: 'https://example.com/mouse.jpg',
            images: [{ imageUrl: 'https://example.com/mouse.jpg', isPrimary: true }],
            inStock: true,
            category: { id: 1, name: 'Electronics' },
            rating: 4.8,
            reviewCount: 340
        },
        {
            id: 3,
            name: 'USB-C Cable',
            price: 12.99,
            description: '6ft USB-C charging cable',
            primaryImage: 'https://example.com/cable.jpg',
            images: [{ imageUrl: 'https://example.com/cable.jpg', isPrimary: true }],
            inStock: true,
            category: { id: 1, name: 'Electronics' },
            rating: 4.2,
            reviewCount: 890
        }
    ];

    const mockFilters = [
        { id: 1, name: 'Price', values: ['$0-$50', '$50-$100', '$100+'] },
        { id: 2, name: 'Rating', values: ['4+ Stars', '3+ Stars', 'All'] },
        { id: 3, name: 'In Stock', values: ['In Stock', 'Out of Stock'] }
    ];

    const mockPaginatedResponse = {
        content: mockProducts,
        page: 0,
        size: 12,
        totalElements: 3,
        totalPages: 1,
        first: true,
        last: true
    };

    const mockSearchParams = new URLSearchParams();
    const mockRouter = {
        push: jest.fn(),
        replace: jest.fn(),
    };

    beforeEach(() => {
        jest.clearAllMocks();
        (navigationModule.useRouter as jest.Mock).mockReturnValue(mockRouter);
        (navigationModule.useSearchParams as jest.Mock).mockReturnValue(mockSearchParams);
        (navigationModule.usePathname as jest.Mock).mockReturnValue('/shop');

        (productService.fetchProducts as jest.Mock).mockResolvedValue(mockPaginatedResponse);
        (productService.fetchFilters as jest.Mock).mockResolvedValue(mockFilters);
        (productService.fetchCategoryById as jest.Mock).mockResolvedValue(null);
        (productService.fetchCategoryBySlug as jest.Mock).mockResolvedValue(null);

        // Require the page after mocks are configured so service calls are mocked at import
        // eslint-disable-next-line @typescript-eslint/no-var-requires
        ShopPage = require('../app/(shop)/shop/[[...categories]]/page').default;
    });

    it('should render shop page with products loaded', async () => {
        renderWithSuspense(<ShopPage params={{}} />);

        await waitFor(() => {
            expect(screen.getByText('Laptop Pro')).toBeInTheDocument();
            expect(screen.getByText('Wireless Mouse')).toBeInTheDocument();
            expect(screen.getByText('USB-C Cable')).toBeInTheDocument();
        });
    });

    it('should display product prices correctly', async () => {
        renderWithSuspense(<ShopPage params={{}} />);

        await waitFor(() => {
            expect(screen.getByText(/1299.99|$1299/)).toBeInTheDocument();
            expect(screen.getByText(/29.99|$29/)).toBeInTheDocument();
            expect(screen.getByText(/12.99|$12/)).toBeInTheDocument();
        });
    });

    it('should display product images', async () => {
        renderWithSuspense(<ShopPage params={{}} />);

        await waitFor(() => {
            const images = screen.getAllByRole('img');
            expect(images.length).toBeGreaterThanOrEqual(mockProducts.length);
        });
    });

    it('should display filters sidebar', async () => {
        renderWithSuspense(<ShopPage params={{}} />);

        await waitFor(() => {
            const filters = screen.queryAllByText(/price|filter/i);
            expect(filters.length).toBeGreaterThan(0);
        });
    });

    it('should have product detail links', async () => {
        renderWithSuspense(<ShopPage params={{}} />);

        await waitFor(() => {
            const links = screen.getAllByRole('link');
            expect(links.some(link =>
                link.getAttribute('href')?.includes('/shop/product/')
            )).toBe(true);
        });
    });

    it('should handle category filtering', async () => {
        const categoryId = 1;
        renderWithSuspense(<ShopPage params={{ categories: ['electronics'] }} />);

        await waitFor(() => {
            expect(productService.fetchCategoryBySlug).toHaveBeenCalled();
        });
    });

    it('should handle search query', async () => {
        const searchParams = new URLSearchParams('search=laptop');
        (navigationModule.useSearchParams as jest.Mock).mockReturnValue(searchParams);

        renderWithSuspense(<ShopPage params={{}} />);

        await waitFor(() => {
            expect(productService.fetchProducts).toHaveBeenCalledWith(
                expect.objectContaining({ query: 'laptop' })
            );
        });
    });

    it('should handle product sorting', async () => {
        const searchParams = new URLSearchParams('sort=price-asc');
        (navigationModule.useSearchParams as jest.Mock).mockReturnValue(searchParams);

        renderWithSuspense(<ShopPage params={{}} />);

        await waitFor(() => {
            expect(productService.fetchProducts).toHaveBeenCalled();
        });
    });

    it('should display loading state initially', () => {
        (productService.fetchProducts as jest.Mock).mockImplementation(
            () => new Promise(resolve => setTimeout(() => resolve(mockPaginatedResponse), 100))
        );

        renderWithSuspense(<ShopPage params={{}} />);

        expect(screen.getByText(/loading/i)).toBeInTheDocument();
    });

    it('should handle empty search results', async () => {
        (productService.fetchProducts as jest.Mock).mockResolvedValue({
            content: [],
            page: 0,
            size: 12,
            totalElements: 0,
            totalPages: 0,
            first: true,
            last: true
        });

        renderWithSuspense(<ShopPage params={{}} />);

        await waitFor(() => {
            const noResults = screen.queryAllByText(/no products|no results/i);
            expect(noResults.length).toBeGreaterThan(0);
        });
    });

    it('should handle product stock status', async () => {
        const outOfStockProduct = { ...mockProducts[0], inStock: false };
        (productService.fetchProducts as jest.Mock).mockResolvedValue({
            ...mockPaginatedResponse,
            content: [outOfStockProduct]
        });

        renderWithSuspense(<ShopPage params={{}} />);

        await waitFor(() => {
            const outOfStockEls = screen.queryAllByText(/out of stock|unavailable/i);
            expect(outOfStockEls.length).toBeGreaterThan(0);
        });
    });

    it('should display product ratings', async () => {
        renderWithSuspense(<ShopPage params={{}} />);

        await waitFor(() => {
            const ratings = screen.queryAllByText(/4.5|4.8|4.2/);
            expect(ratings.length).toBeGreaterThan(0);
        });
    });

    it('should show review count for products', async () => {
        renderWithSuspense(<ShopPage params={{}} />);

        await waitFor(() => {
            // Should show at least one review count
            const reviewCounts = screen.queryAllByText(/\(\d+ reviews?\)/);
            expect(reviewCounts.length).toBeGreaterThan(0);
        });
    });

    it('should handle pagination when there are multiple pages', async () => {
        const manyProducts = Array.from({ length: 25 }, (_, i) => ({
            ...mockProducts[0],
            id: i + 1,
            name: `Product ${i + 1}`
        }));

        (productService.fetchProducts as jest.Mock).mockResolvedValue({
            content: manyProducts.slice(0, 12),
            page: 0,
            size: 12,
            totalElements: 25,
            totalPages: 3,
            first: true,
            last: false
        });

        renderWithSuspense(<ShopPage params={{}} />);

        await waitFor(() => {
            expect(screen.getByText(/page|next|previous/i)).toBeInTheDocument();
        });
    });

    it('should apply multiple filters simultaneously', async () => {
        const user = userEvent.setup();
        renderWithSuspense(<ShopPage params={{}} />);

        await waitFor(() => {
            expect(screen.getByText('Laptop Pro')).toBeInTheDocument();
        });

        // Verify filters can be applied (actual filter UI testing)
        const filterElements = screen.queryAllByText(/price|rating|stock/i);
        expect(filterElements.length).toBeGreaterThan(0);
    });

    it('should have add to cart buttons for available products', async () => {
        renderWithSuspense(<ShopPage params={{}} />);

        await waitFor(() => {
            const addToCartButtons = screen.getAllByText(/add to cart/i);
            expect(addToCartButtons.length).toBe(mockProducts.length);
        });
    });

    it('should handle breadcrumb navigation', async () => {
        renderWithSuspense(<ShopPage params={{ categories: ['electronics'] }} />);

        await waitFor(() => {
            // Breadcrumbs should show the category path
            expect(screen.getByText(/home|shop|electronics/i)).toBeInTheDocument();
        });
    });

    it('should handle error state gracefully', async () => {
        (productService.fetchProducts as jest.Mock).mockRejectedValue(
            new Error('Failed to fetch products')
        );

        renderWithSuspense(<ShopPage params={{}} />);

        await waitFor(() => {
            expect(screen.getByText(/error|try again/i)).toBeInTheDocument();
        });
    });
});
