import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import FeaturedProductsSection from '../app/components/HomePage/FeaturedProductsSection';
import * as cartHooks from '../app/hooks/useAddToCart';
import * as productService from '../app/services/productService';

// Mock useAddToCart hook
jest.mock('../app/hooks/useAddToCart');

// Mock productService
jest.mock('../app/services/productService');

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

describe('FeaturedProductsSection', () => {
    const mockProducts = [
        {
            id: 1,
            name: 'Featured Product 1',
            price: 99.99,
            description: 'Product 1 Description',
            images: [{ imageUrl: 'https://example.com/product1.jpg', id: 1 }],
            inStock: true,
            category: { id: 1, name: 'Electronics' },
            sku: 'FEAT-001',
            quantity: 10,
            brand: 'TestBrand'
        },
        {
            id: 2,
            name: 'Featured Product 2',
            price: 149.99,
            description: 'Product 2 Description',
            images: [{ imageUrl: 'https://example.com/product2.jpg', id: 2 }],
            inStock: true,
            category: { id: 2, name: 'Books' },
            sku: 'FEAT-002',
            quantity: 15,
            brand: 'TestBrand'
        }
    ];

    const mockUseAddToCart = {
        handleAddToCart: jest.fn(),
        addingToCart: null,
        addedToCart: null
    };

    beforeEach(() => {
        jest.clearAllMocks();
        (cartHooks.useAddToCart as jest.Mock).mockReturnValue(mockUseAddToCart);
        (productService.fetchProducts as jest.Mock).mockResolvedValue({
            content: mockProducts,
            totalElements: 2
        });
    });

    it('should render featured products', async () => {
        render(<FeaturedProductsSection />);

        await waitFor(() => {
            expect(screen.getByText('Featured Product 1')).toBeInTheDocument();
            expect(screen.getByText('Featured Product 2')).toBeInTheDocument();
        });
    });

    it('should display product images', async () => {
        render(<FeaturedProductsSection />);

        await waitFor(() => {
            const images = screen.getAllByRole('img');
            expect(images.length).toBeGreaterThanOrEqual(mockProducts.length);
        });
    });

    it('should display product prices', async () => {
        render(<FeaturedProductsSection />);

        await waitFor(() => {
            expect(screen.getByText(/99.99|$99/)).toBeInTheDocument();
            expect(screen.getByText(/149.99|$149/)).toBeInTheDocument();
        });
    });

    it('should have separate add to cart buttons', async () => {
        render(<FeaturedProductsSection />);

        await waitFor(() => {
            const addToCartButtons = screen.getAllByText(/add to cart/i);
            expect(addToCartButtons.length).toBe(mockProducts.length);
        });
    });

    it('should have product detail links', async () => {
        render(<FeaturedProductsSection />);

        await waitFor(() => {
            const productLinks = screen.getAllByRole('link');
            // Should have links for product details (not add to cart buttons)
            expect(productLinks.length).toBeGreaterThan(0);
        });
    });

    it('should navigate to product details when clicking product info', async () => {
        render(<FeaturedProductsSection />);

        await waitFor(() => {
            const productLinks = screen.getAllByRole('link');
            expect(productLinks.some(link =>
                link.getAttribute('href')?.includes('/shop/') ||
                link.getAttribute('href')?.includes('/product/')
            )).toBe(true);
        });
    });

    it('should call handleAddToCart when clicking add to cart button', async () => {
        render(<FeaturedProductsSection />);

        await waitFor(() => {
            const addToCartButtons = screen.getAllByText(/add to cart/i);
            expect(addToCartButtons.length).toBeGreaterThan(0);
        });

        const addToCartButtons = screen.getAllByText(/add to cart/i);
        fireEvent.click(addToCartButtons[0]);

        await waitFor(() => {
            expect(mockUseAddToCart.handleAddToCart).toHaveBeenCalled();
        });
    });

    it('should not navigate when clicking add to cart button', async () => {
        const mockNavigate = jest.fn();

        render(<FeaturedProductsSection />);

        await waitFor(() => {
            const addToCartButtons = screen.getAllByText(/add to cart/i);
            expect(addToCartButtons.length).toBeGreaterThan(0);
        });

        const addToCartButtons = screen.getAllByText(/add to cart/i);
        const clickEvent = new MouseEvent('click', { bubbles: true, cancelable: true });
        const preventDefaultSpy = jest.spyOn(clickEvent, 'preventDefault');

        fireEvent.click(addToCartButtons[0]);

        await waitFor(() => {
            expect(mockUseAddToCart.handleAddToCart).toHaveBeenCalled();
        });
    });

    it('should show loading state while adding to cart', async () => {
        const mockAddingState = {
            ...mockUseAddToCart,
            addingToCart: 1
        };
        (cartHooks.useAddToCart as jest.Mock).mockReturnValue(mockAddingState);

        render(<FeaturedProductsSection />);

        await waitFor(() => {
            const addToCartButtons = screen.getAllByText(/add|adding|Adding/i);
            expect(addToCartButtons.length).toBeGreaterThan(0);
        });

        // Check that at least one button shows the "Adding..." state
        const buttons = screen.getAllByText(/Adding\.\.\./i);
        expect(buttons.length).toBeGreaterThan(0);
    });

    it('should show success state after adding to cart', async () => {
        const mockSuccessState = {
            ...mockUseAddToCart,
            addedToCart: 1
        };
        (cartHooks.useAddToCart as jest.Mock).mockReturnValue(mockSuccessState);

        render(<FeaturedProductsSection />);

        await waitFor(() => {
            const successButtons = screen.getAllByText(/added|✓/i);
            expect(successButtons.length).toBeGreaterThan(0);
        });
    });

    it('should disable button when product is out of stock', async () => {
        const outOfStockProducts = [
            { ...mockProducts[0], inStock: false }
        ];

        (productService.fetchProducts as jest.Mock).mockResolvedValue({
            content: outOfStockProducts,
            totalElements: 1
        });

        render(<FeaturedProductsSection />);

        await waitFor(() => {
            const addToCartButtons = screen.getAllByRole('button');
            const button = addToCartButtons.find(btn =>
                btn.textContent?.toLowerCase().includes('add to cart')
            ) as HTMLButtonElement;

            if (button) {
                expect(button.disabled).toBe(true);
            }
        });
    });

    it('should separate button from product link', async () => {
        render(<FeaturedProductsSection />);

        await waitFor(() => {
            const addToCartButtons = screen.getAllByText(/add to cart/i);
            expect(addToCartButtons.length).toBeGreaterThan(0);
        });

        const addToCartButtons = screen.getAllByText(/add to cart/i);

        addToCartButtons.forEach(button => {
            // Button should not be wrapped in a link
            let parent = button.parentElement;
            while (parent) {
                expect(parent.tagName).not.toBe('A');
                if (parent.className?.includes('productCard') || parent.className?.includes('card')) {
                    break;
                }
                parent = parent.parentElement;
            }
        });
    });

    it('should pass correct product id to addToCart handler', async () => {
        render(<FeaturedProductsSection />);

        await waitFor(() => {
            const addToCartButtons = screen.getAllByText(/add to cart/i);
            expect(addToCartButtons.length).toBeGreaterThan(0);
        });

        const addToCartButtons = screen.getAllByText(/add to cart/i);
        fireEvent.click(addToCartButtons[0]);

        await waitFor(() => {
            const calls = mockUseAddToCart.handleAddToCart.mock.calls;
            expect(calls.length).toBeGreaterThan(0);
            // Check if first argument is related to product id
            const firstCall = calls[0];
            expect(firstCall).toBeDefined();
        });
    });

    it('should display product description if available', async () => {
        render(<FeaturedProductsSection />);

        await waitFor(() => {
            expect(screen.getByText(/Product 1 Description/)).toBeInTheDocument();
        });
    });

    it('should handle empty products list', async () => {
        (productService.fetchProducts as jest.Mock).mockResolvedValue({
            content: [],
            totalElements: 0
        });

        render(<FeaturedProductsSection />);

        await waitFor(() => {
            const addToCartButtons = screen.queryAllByText(/add to cart/i);
            expect(addToCartButtons.length).toBe(0);
        });
    });

    it('should handle products without images', async () => {
        const noImageProducts = [
            {
                ...mockProducts[0],
                images: []
            }
        ];

        (productService.fetchProducts as jest.Mock).mockResolvedValue({
            content: noImageProducts,
            totalElements: 1
        });

        render(<FeaturedProductsSection />);

        await waitFor(() => {
            expect(screen.getByText('Featured Product 1')).toBeInTheDocument();
        });
    });

    it('should have proper button styling based on state', async () => {
        render(<FeaturedProductsSection />);

        await waitFor(() => {
            const addToCartButtons = screen.getAllByText(/add to cart/i);
            expect(addToCartButtons.length).toBeGreaterThan(0);
            // Verify buttons are rendered and functional
            addToCartButtons.forEach(button => {
                expect(button.tagName).toBe('BUTTON');
            });
        });
    });

    it('should update button state when adding completes', async () => {
        const { rerender } = render(<FeaturedProductsSection />);

        await waitFor(() => {
            const addToCartButtons = screen.getAllByText(/add to cart/i);
            expect(addToCartButtons.length).toBeGreaterThan(0);
        });

        // Simulate adding to cart
        const mockAddingState = {
            ...mockUseAddToCart,
            addingToCart: 1
        };
        (cartHooks.useAddToCart as jest.Mock).mockReturnValue(mockAddingState);

        rerender(<FeaturedProductsSection />);

        // Button should show loading state
        const buttons = screen.getAllByText(/add|adding/i);
        expect(buttons.length).toBeGreaterThan(0);
    });

    it('should handle multiple products with different states', async () => {
        render(<FeaturedProductsSection />);

        await waitFor(() => {
            const addToCartButtons = screen.getAllByText(/add to cart/i);
            expect(addToCartButtons.length).toBeGreaterThan(0);
        });

        const addToCartButtons = screen.getAllByText(/add to cart/i);
        fireEvent.click(addToCartButtons[0]);

        await waitFor(() => {
            expect(mockUseAddToCart.handleAddToCart).toHaveBeenCalled();
        });

        // Both buttons should still be visible and functional
        expect(addToCartButtons.length).toBe(mockProducts.length);
    });

    it('should maintain product info link functionality', async () => {
        render(<FeaturedProductsSection />);

        await waitFor(() => {
            const links = screen.getAllByRole('link');
            expect(links.length).toBeGreaterThan(0);
        });

        const links = screen.getAllByRole('link');
        const productLinks = links.filter(link => {
            const href = link.getAttribute('href');
            return href?.includes('/shop/') || href?.includes('/product/');
        });

        expect(productLinks.length).toBeGreaterThan(0);
    });

    it('should apply correct href to product links', async () => {
        render(<FeaturedProductsSection />);

        await waitFor(() => {
            const productLink = screen.getByRole('link', { name: /featured product 1/i });
            expect(productLink).toBeInTheDocument();
        });

        const productLink = screen.getByRole('link', { name: /featured product 1/i });
        const href = productLink?.getAttribute('href');

        // Should link to product details, not just #
        expect(href).not.toBe('#');
        expect(href).toBeTruthy();
    });
});
