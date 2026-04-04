import React from 'react';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import * as navigationModule from 'next/navigation';
import * as productService from '../app/services/productService';
import { fetchWithRefresh } from '../app/services/fetchWithRefresh';

jest.mock('next/navigation', () => ({
    useRouter: jest.fn(),
    useSearchParams: jest.fn(),
    usePathname: jest.fn(),
}));

jest.mock('../app/services/productService', () => ({
    fetchProducts: jest.fn(),
    fetchFilters: jest.fn(),
}));

jest.mock('../app/services/fetchWithRefresh', () => ({
    fetchWithRefresh: jest.fn(),
}));

jest.mock('../app/components/Header/HeaderResponsive', () => () => <div>Header</div>);
jest.mock('../app/components/shop/ProductsGrid/ProductsGrid', () => ({
    __esModule: true,
    default: ({ products, viewMode }: { products: any[]; viewMode: string }) => (
        <div data-testid="products-grid">grid:{viewMode}:items:{products.length}</div>
    ),
}));
jest.mock('../app/components/shop/FilterSideBar/FilterSideBar', () => ({
    __esModule: true,
    default: () => <div data-testid="filter-sidebar">filters</div>,
}));
jest.mock('../app/components/SkeletonLoader/SkeletonLoader', () => ({
    ShopPageSkeleton: () => <div>Loading shop page...</div>,
}));

describe('Search flow', () => {
    const mockRouter = { push: jest.fn(), replace: jest.fn() };

    beforeEach(() => {
        jest.clearAllMocks();
        (navigationModule.useRouter as jest.Mock).mockReturnValue(mockRouter);
        (navigationModule.usePathname as jest.Mock).mockReturnValue('/');
        (navigationModule.useSearchParams as jest.Mock).mockReturnValue(new URLSearchParams(''));
        (productService.fetchFilters as jest.Mock).mockResolvedValue([]);
        (fetchWithRefresh as jest.Mock).mockResolvedValue({
            ok: true,
            json: async () => [],
        });
    });

    it('redirects search bar submit to search page', async () => {
        const user = userEvent.setup();
        const SearchBar = require('../app/components/shop/SearchBar/SearchBar').default;

        render(<SearchBar categories={[]} />);

        const input = screen.getByLabelText('Search products');
        await user.type(input, 'nike shoes');
        await user.click(screen.getByRole('button', { name: /search/i }));

        expect(mockRouter.push).toHaveBeenCalledWith('/search?q=nike%20shoes');
    });

    it('renders search page with PLP-like controls and search-specific text', async () => {
        (navigationModule.useSearchParams as jest.Mock).mockReturnValue(new URLSearchParams('q=laptop'));
        (productService.fetchProducts as jest.Mock).mockResolvedValue({
            content: [
                {
                    id: 1,
                    name: 'Laptop Pro',
                    brandName: 'Campers Inc',
                    categoryName: 'Electronics',
                    productTypeNames: ['Gear'],
                    price: 199.99,
                    images: [],
                    description: 'test',
                },
            ],
            page: 0,
            size: 12,
            totalElements: 1,
            totalPages: 1,
            first: true,
            last: true,
        });

        const SearchPage = require('../app/(shop)/search/page').default;
        render(<SearchPage />);

        await waitFor(() => {
            expect(screen.getByText('Search Results')).toBeInTheDocument();
            expect(screen.getByText(/Showing results for:/i)).toBeInTheDocument();
            expect(screen.getByText(/"laptop"/i)).toBeInTheDocument();
            expect(screen.getByLabelText('Sort by:')).toBeInTheDocument();
            expect(screen.getByTestId('filter-sidebar')).toBeInTheDocument();
            expect(screen.getByTestId('products-grid')).toHaveTextContent('items:1');
        });
    });

    it('shows did-you-mean and suggestions on zero results', async () => {
        (navigationModule.useSearchParams as jest.Mock).mockReturnValue(new URLSearchParams('q=laptpo'));
        (productService.fetchProducts as jest.Mock).mockResolvedValue({
            content: [],
            page: 0,
            size: 12,
            totalElements: 0,
            totalPages: 0,
            first: true,
            last: true,
        });
        (fetchWithRefresh as jest.Mock).mockResolvedValue({
            ok: true,
            json: async () => [
                { id: 1, name: 'laptop', matchType: 'product' },
                { id: 2, name: 'gaming laptop', matchType: 'product' },
            ],
        });

        const SearchPage = require('../app/(shop)/search/page').default;
        render(<SearchPage />);

        await waitFor(() => {
            expect(screen.getByText(/Did you mean/i)).toBeInTheDocument();
            expect(screen.getByRole('button', { name: 'laptop' })).toBeInTheDocument();
            expect(screen.getByRole('button', { name: 'gaming laptop' })).toBeInTheDocument();
        });
    });
});
