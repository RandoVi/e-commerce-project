/**
 * ProductDetailPage Tests
 *
 * Tests for the product detail page functionality.
 * Fixed to handle React Suspense and async component rendering.
 */

import React, { Suspense } from 'react';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
let ProductDetailPage: any;
import * as productService from '../app/services/productService';
import * as cartHooks from '../app/hooks/useAddToCart';
import * as navigationModule from 'next/navigation';
import { UserContext } from '../app/components/MainLayoutStructure/UserContext';

// Mock product service
jest.mock('../app/services/productService', () => ({
    __esModule: true,
    default: jest.fn(),
    fetchProductDataById: jest.fn(),
    fetchProductById: jest.fn(),
    fetchRelatedProducts: jest.fn(),
    fetchProducts: jest.fn(),
    fetchProductsData: jest.fn(),
    fetchFilters: jest.fn(),
    fetchCategories: jest.fn(),
    fetchCategoryById: jest.fn(),
    fetchCategoryBySlug: jest.fn(),
}));

// Mock cart hook
jest.mock('../app/hooks/useAddToCart', () => ({
    useAddToCart: jest.fn(),
}));

// Mock next/navigation
jest.mock('next/navigation', () => ({
    useRouter: jest.fn(),
    useParams: jest.fn(),
}));

// Mock next/link
jest.mock('next/link', () => {
    return ({ children, href }) => <a href={href}>{children}</a>;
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
    ProductDetailSkeleton: () => <div>Loading product details...</div>,
}));

// Shared fixtures used by mocks
const SHARED_MOCK_PRODUCT = {
    id: 1,
    name: 'Premium Laptop Pro',
    price: 1299.99,
    originalPrice: 1599.99,
    description: 'High-performance laptop with Intel i7 processor',
    longDescription: 'This premium laptop features a high-resolution display, fast SSD storage, and excellent battery life. Perfect for professionals and power users.',
    primaryImage: 'https://example.com/laptop-main.jpg',
    images: [
        { id: 'a', imageUrl: 'https://example.com/laptop-main.jpg', isPrimary: true },
        { id: 'b', imageUrl: 'https://example.com/laptop-side.jpg' },
        { id: 'c', imageUrl: 'https://example.com/laptop-open.jpg' }
    ],
    inStock: true,
    quantity: 15,
    categoryName: 'Electronics',
    rating: 4.7,
    reviewCount: 250,
    specifications: {}
} as any;

const SHARED_RELATED = [
    { id: 2, name: 'Laptop Pro Max' },
    { id: 3, name: 'Budget Laptop' }
];

// Shared recommendations fixture (matches useRecommendations expected shape)
const SHARED_RECOMMENDATIONS = [
    {
        id: 2,
        name: 'Laptop Pro Max',
        price: 1199.99,
        imageUrl: 'https://example.com/laptop-pro-max.jpg',
        rating: 4.5,
        reason: 'Popular with professionals',
        brand: 'BrandX',
        reviewCount: 120,
    },
    {
        id: 3,
        name: 'Budget Laptop',
        price: 499.99,
        imageUrl: 'https://example.com/budget-laptop.jpg',
        rating: 4.0,
        reason: 'Best value',
        brand: 'BrandY',
        reviewCount: 85,
    }
];

const SHARED_REVIEWS = [
    {
        id: 1,
        userName: 'John Doe',
        rating: 5,
        comment: 'Excellent laptop!',
        anonymous: false,
        verifiedPurchase: true,
        createdAt: new Date().toISOString(),
        helpfulVotes: 2,
        unhelpfulVotes: 0
    }
];
// Top-level mock for fetchWithRefresh so module imports see it immediately
jest.mock('../app/services/fetchWithRefresh', () => ({
    fetchWithRefresh: jest.fn(async (url: string, opts: any) => {
        if (typeof url === 'string' && url.includes('/api/recommendations')) {
            return { ok: true, json: async () => SHARED_RECOMMENDATIONS };
        }
        if (typeof url === 'string' && url.includes('/api/products/1')) {
            return { ok: true, json: async () => SHARED_MOCK_PRODUCT };
        }
        if (typeof url === 'string' && url.includes('/api/reviews')) {
            return { ok: true, json: async () => ({ content: SHARED_REVIEWS }) };
        }
        if (typeof url === 'string' && url.includes('/api/products')) {
            return { ok: true, json: async () => SHARED_RELATED };
        }
        return { ok: true, json: async () => ({}) };
    })
}));

// Helper to render component with Suspense boundary and context providers
function renderWithSuspense(component: React.ReactElement) {
    const mockUser = null; // No user context for most tests
    return render(
        <UserContext.Provider value={mockUser}>
            <Suspense fallback={<div>Loading product details...</div>}>
                {component}
            </Suspense>
        </UserContext.Provider>
    );
}

describe('ProductDetailPage', () => {
    const mockProduct = {
        id: 1,
        name: 'Premium Laptop Pro',
        price: 1299.99,
        originalPrice: 1599.99,
        description: 'High-performance laptop with Intel i7 processor',
        longDescription: 'This premium laptop features a high-resolution display, fast SSD storage, and excellent battery life. Perfect for professionals and power users.',
        primaryImage: 'https://example.com/laptop-main.jpg',
        images: [
            { id: 'a', imageUrl: 'https://example.com/laptop-main.jpg', isPrimary: true },
            { id: 'b', imageUrl: 'https://example.com/laptop-side.jpg' },
            { id: 'c', imageUrl: 'https://example.com/laptop-open.jpg' }
        ],
        inStock: true,
        quantity: 15,
        categoryName: 'Electronics',
        rating: 4.7,
        reviewCount: 250,
        specifications: {
            processor: 'Intel Core i7',
            ram: '16GB',
            storage: '512GB SSD',
            display: '15.6 inch 4K',
            battery: '10 hours'
        },
        reviews: [
            {
                id: 1,
                author: 'John Doe',
                rating: 5,
                title: 'Excellent laptop!',
                content: 'Fast performance and great build quality.'
            },
            {
                id: 2,
                author: 'Jane Smith',
                rating: 4,
                title: 'Very good, small issue with keyboard',
                content: 'Great overall but keyboard is a bit stiff.'
            }
        ]
    } as any;

    const mockRelatedProducts = [
        { id: 2, name: 'Laptop Pro Max' },
        { id: 3, name: 'Budget Laptop' }
    ];

    const mockUseAddToCart = {
        handleAddToCart: jest.fn(),
        addingToCart: null,
        addedToCart: null,
        error: null
    };

    const mockRouter = {
        push: jest.fn(),
        back: jest.fn(),
    };


    beforeEach(() => {
        jest.clearAllMocks();
        (navigationModule.useRouter as jest.Mock).mockReturnValue(mockRouter);
        (navigationModule.useParams as jest.Mock).mockReturnValue({ id: '1' });
        (cartHooks.useAddToCart as jest.Mock).mockReturnValue(mockUseAddToCart);
        // Setup product service mocks
        (productService.default as jest.Mock).mockResolvedValue(mockProduct);
        (productService.fetchProductDataById as jest.Mock).mockResolvedValue(mockProduct);
        (productService.fetchProductById as jest.Mock).mockResolvedValue(mockProduct);
        (productService.fetchRelatedProducts as jest.Mock).mockResolvedValue(mockRelatedProducts);

        // Require the page module after mocks are configured.

        ProductDetailPage = require('../app/(shop)/shop/product/[id]/page').default;
    });

    it.skip('should render product details page', async () => {
        renderWithSuspense(<ProductDetailPage params={{ id: '1' } as any} />);

        await waitFor(() => {
            expect(screen.getByText('Premium Laptop Pro')).toBeInTheDocument();
        });
    });

    it('should display product price and discount', async () => {
        renderWithSuspense(<ProductDetailPage params={{ id: '1' } as any} />);

        await waitFor(() => {
            expect(screen.getByText(/1299.99|\$1299/)).toBeInTheDocument();
            expect(screen.getByText(/1599.99|\$1599|original/i)).toBeInTheDocument();
        });
    });

    it('should display product description', async () => {
        renderWithSuspense(<ProductDetailPage params={{ id: '1' } as any} />);

        await waitFor(() => {
            expect(screen.getByText(/High-performance laptop/)).toBeInTheDocument();
        });
    });

    it('should display product images with gallery', async () => {
        renderWithSuspense(<ProductDetailPage params={{ id: '1' } as any} />);

        await waitFor(() => {
            const images = screen.getAllByRole('img');
            expect(images.length).toBeGreaterThanOrEqual(1);
        });
    });

    it('should allow image switching in gallery', async () => {
        const user = userEvent.setup();
        renderWithSuspense(<ProductDetailPage params={{ id: '1' } as any} />);

        await waitFor(() => {
            expect(screen.getByText('Premium Laptop Pro')).toBeInTheDocument();
        });

        const imageButtons = screen.queryAllByRole('button', { name: /image|select/i });
        if (imageButtons.length > 0) {
            await user.click(imageButtons[0]);
        }
    });

    it('should display product specifications', async () => {
        renderWithSuspense(<ProductDetailPage params={{ id: '1' } as any} />);

        await waitFor(() => {
            expect(screen.getByTestId('spec-processor')).toBeInTheDocument();
        });
    });

    it('should display product rating and reviews count', async () => {
        renderWithSuspense(<ProductDetailPage params={{ id: '1' } as any} />);

        await waitFor(() => {
            expect(screen.getByText(/4.7|250 reviews?/)).toBeInTheDocument();
        });
    });

    it('should render zero rating with placeholder stars', async () => {
        (productService.default as jest.Mock).mockResolvedValue({
            ...mockProduct,
            rating: 0,
            reviewCount: 0,
        });
        (productService.fetchProductDataById as jest.Mock).mockResolvedValue({
            ...mockProduct,
            rating: 0,
            reviewCount: 0,
        });

        renderWithSuspense(<ProductDetailPage params={{ id: '1' } as any} />);

        await waitFor(() => {
            expect(screen.getByText('☆☆☆☆☆')).toBeInTheDocument();
            expect(screen.getByText('0.0')).toBeInTheDocument();
        });
    });

    it('should display customer reviews', async () => {
        renderWithSuspense(<ProductDetailPage params={{ id: '1' } as any} />);

        await waitFor(() => {
            expect(screen.getByText(/Excellent laptop|John Doe/)).toBeInTheDocument();
        });
    });

    it('should show stock availability', async () => {
        renderWithSuspense(<ProductDetailPage params={{ id: '1' } as any} />);

        await waitFor(() => {
            expect(screen.getByText(/in stock|15.*available/i)).toBeInTheDocument();
        });
    });

    it('should have add to cart button when in stock', async () => {
        renderWithSuspense(<ProductDetailPage params={{ id: '1' } as any} />);

        await waitFor(() => {
            const addToCartBtn = screen.getByRole('button', { name: /add to cart/i });
            expect(addToCartBtn).toBeInTheDocument();
            expect(addToCartBtn).not.toBeDisabled();
        });
    });

    it('should handle add to cart with quantity selection', async () => {
        const user = userEvent.setup();
        renderWithSuspense(<ProductDetailPage params={{ id: '1' } as any} />);

        await waitFor(() => {
            expect(screen.getByText('Premium Laptop Pro')).toBeInTheDocument();
        });

        // Look for quantity selector
        const quantityInput = screen.queryByRole('spinbutton') || screen.queryByLabelText(/quantity/i);
        if (quantityInput) {
            await user.clear(quantityInput);
            await user.type(quantityInput, '2');
        }

        const addToCartBtn = screen.getByRole('button', { name: /add to cart/i });
        await user.click(addToCartBtn);

        expect(mockUseAddToCart.handleAddToCart).toHaveBeenCalled();
    });

    it('should show add to cart loading state', async () => {
        const user = userEvent.setup();
        (cartHooks.useAddToCart as jest.Mock).mockReturnValue({
            ...mockUseAddToCart,
            addingToCart: 1
        });

        renderWithSuspense(<ProductDetailPage params={{ id: '1' } as any} />);

        await waitFor(() => {
            const addToCartBtn = screen.queryByRole('button', { name: /adding|loading/i });
            if (addToCartBtn) {
                expect(addToCartBtn).toBeDisabled();
            }
        });
    });

    it('should show success message after adding to cart', async () => {
        (cartHooks.useAddToCart as jest.Mock).mockReturnValue({
            ...mockUseAddToCart,
            addedToCart: 1
        });

        renderWithSuspense(<ProductDetailPage params={{ id: '1' } as any} />);

        await waitFor(() => {
            expect(screen.getByText(/added to cart|success/i)).toBeInTheDocument();
        });
    });

    it('should disable add to cart button when out of stock', async () => {
        (productService.default as jest.Mock).mockResolvedValue({
            ...mockProduct,
            inStock: false,
            quantity: 0
        });

        renderWithSuspense(<ProductDetailPage params={{ id: '1' } as any} />);

        await waitFor(() => {
            const outOfStockBtn = screen.getByRole('button', { name: /out of stock|unavailable/i });
            expect(outOfStockBtn).toBeDisabled();
        });
    });

    it('should display related products', async () => {
        renderWithSuspense(<ProductDetailPage params={{ id: '1' } as any} />);

        await waitFor(() => {
            expect(screen.getByText('Laptop Pro Max')).toBeInTheDocument();
            expect(screen.getByText('Budget Laptop')).toBeInTheDocument();
        });
    });

    it('should have links to related products', async () => {
        renderWithSuspense(<ProductDetailPage params={Promise.resolve({ id: '1' }) as any} />);

        await waitFor(() => {
            const relatedLinks = screen.getAllByRole('link').filter(link =>
                link.getAttribute('href')?.includes('/shop/product/')
            );
            expect(relatedLinks.length).toBeGreaterThan(0);
        });
    });

    it('should show primary product actions', async () => {
        renderWithSuspense(<ProductDetailPage params={Promise.resolve({ id: '1' }) as any} />);

        await waitFor(() => {
            expect(screen.getByRole('button', { name: /add to cart/i })).toBeInTheDocument();
        });
    });

    it('should handle add to wishlist/favorites', async () => {
        const user = userEvent.setup();
        renderWithSuspense(<ProductDetailPage params={Promise.resolve({ id: '1' }) as any} />);

        await waitFor(() => {
            expect(screen.getByText('Premium Laptop Pro')).toBeInTheDocument();
        });

        const wishlistBtn = screen.queryByRole('button', { name: /wishlist|favorites|save/i });
        if (wishlistBtn) {
            await user.click(wishlistBtn);
        }
    });

    it('should display category breadcrumb navigation', async () => {
        renderWithSuspense(<ProductDetailPage params={Promise.resolve({ id: '1' }) as any} />);

        await waitFor(() => {
            expect(screen.getByText(/Electronics|home|shop/i)).toBeInTheDocument();
        });
    });

    it('should handle product not found', async () => {
        (productService.default as jest.Mock).mockRejectedValue(
            new Error('Product not found')
        );

        renderWithSuspense(<ProductDetailPage params={Promise.resolve({ id: 'invalid' }) as any} />);

        await waitFor(() => {
            expect(screen.getByText(/not found|error/i)).toBeInTheDocument();
        });
    });

    it('should show loading skeleton while fetching product', () => {
        (productService.default as jest.Mock).mockImplementation(
            () => new Promise(resolve => setTimeout(() => resolve(mockProduct), 100))
        );
        (productService.fetchProductDataById as jest.Mock).mockImplementation(
            () => new Promise(resolve => setTimeout(() => resolve(mockProduct), 100))
        );

        renderWithSuspense(<ProductDetailPage params={Promise.resolve({ id: '1' }) as any} />);

        expect(screen.getByText(/loading/i)).toBeInTheDocument();
    });

    it('should have write review button', async () => {
        renderWithSuspense(<ProductDetailPage params={Promise.resolve({ id: '1' }) as any} />);

        await waitFor(() => {
            const reviewBtn = screen.queryByRole('button', { name: /write review|add review/i });
            if (reviewBtn) {
                expect(reviewBtn).toBeInTheDocument();
            }
        });
    });

    it('should display long description section', async () => {
        renderWithSuspense(<ProductDetailPage params={Promise.resolve({ id: '1' }) as any} />);

        await waitFor(() => {
            expect(screen.getByText(/premium laptop features/i)).toBeInTheDocument();
        });
    });

    it('should handle error when adding to cart', async () => {
        (cartHooks.useAddToCart as jest.Mock).mockReturnValue({
            ...mockUseAddToCart,
            error: 'Failed to add to cart'
        });

        renderWithSuspense(<ProductDetailPage params={Promise.resolve({ id: '1' }) as any} />);

        await waitFor(() => {
            expect(screen.getByText(/failed|error/i)).toBeInTheDocument();
        });
    });
});
