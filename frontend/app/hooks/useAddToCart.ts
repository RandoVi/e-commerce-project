import { useState, useCallback } from 'react';
import { addToCart as addToCartService } from '../services/cartService';

interface UseAddToCartState {
  addingToCart: number | null;
  addedToCart: number | null;
}

/**
 * useAddToCart Hook
 * 
 * Manages the loading and success states for adding products to cart.
 * Returns handler function and state for UI feedback.
 * 
 * Usage:
 * const { handleAddToCart, addingToCart, addedToCart } = useAddToCart();
 */
export function useAddToCart() {
  const [state, setState] = useState<UseAddToCartState>({
    addingToCart: null,
    addedToCart: null,
  });

  const handleAddToCart = useCallback(
    async (e: React.MouseEvent, productId: number, quantity: number = 1) => {
      e.preventDefault();
      e.stopPropagation();

      setState((prev) => ({ ...prev, addingToCart: productId }));

      try {
        await addToCartService(productId, quantity);
        setState((prev) => ({ ...prev, addedToCart: productId }));

        // Reset "added" state after 2 seconds
        setTimeout(() => {
          setState((prev) => ({ ...prev, addedToCart: null }));
        }, 2000);
      } catch (error) {
        console.error('Failed to add product to cart:', error);
        setState((prev) => ({ ...prev, addingToCart: null }));
      } finally {
        setState((prev) => ({ ...prev, addingToCart: null }));
      }
    },
    []
  );

  return {
    handleAddToCart,
    addingToCart: state.addingToCart,
    addedToCart: state.addedToCart,
  };
}
