/**
 * Cart Service - Handles all cart API operations
 * 
 * The backend cart API works with:
 * - Guest users: Uses cart_session cookie
 * - Authenticated users: Uses Authorization header
 */

import { fetchWithRefresh } from "./fetchWithRefresh";

export interface CartItem {
  id: number;
  productId: number;
  productName: string;
  imageUrl: string | null;
  quantity: number;
  unitPrice: number;
  lineTotal: number;
  inStock: boolean;
  availableStock: number;
}

export interface Cart {
  id: number;
  items: CartItem[];
  subtotal: number;
  totalItems: number;
  empty: boolean;
}

export interface AddToCartRequest {
  productId: number;
  quantity: number;
}

/**
 * Dispatch cart update event to notify components
 */
function dispatchCartUpdate() {
  if (typeof window !== 'undefined') {
    window.dispatchEvent(new CustomEvent('cartUpdated'));
  }
}

/**
 * Get the current cart
 */
export async function getCart(): Promise<Cart> {
  const response = await fetchWithRefresh(`/api/cart`, {
    method: "GET",
  });
  if (!response.ok) {
    throw new Error("Failed to fetch cart");
  }
  return response.json();
}

/**
 * Add an item to the cart
 */
export async function addToCart(productId: number, quantity: number = 1): Promise<Cart> {
  const response = await fetchWithRefresh(`/api/cart/items`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
    },
    body: JSON.stringify({ productId, quantity } as AddToCartRequest),
  });
  if (!response.ok) {
    const errorText = await response.text();
    throw new Error(errorText || "Failed to add item to cart");
  }
  const cart = await response.json();
  dispatchCartUpdate();
  return cart;
}

/**
 * Update item quantity in cart
 */
export async function updateCartItemQuantity(itemId: number, quantity: number): Promise<Cart> {
  const response = await fetchWithRefresh(`/api/cart/items/${itemId}?quantity=${quantity}`, {
    method: "PATCH",
  });
  if (!response.ok) {
    throw new Error("Failed to update item quantity");
  }
  const cart = await response.json();
  dispatchCartUpdate();
  return cart;
}

/**
 * Remove an item from the cart
 */
export async function removeCartItem(itemId: number): Promise<Cart> {
  const response = await fetchWithRefresh(`/api/cart/items/${itemId}`, {
    method: "DELETE",
  });
  if (!response.ok) {
    throw new Error("Failed to remove item from cart");
  }
  const cart = await response.json();
  dispatchCartUpdate();
  return cart;
}

/**
 * Clear the entire cart
 */
export async function clearCart(): Promise<Cart> {
  const response = await fetchWithRefresh(`/api/cart`, {
    method: "DELETE",
  });
  if (!response.ok) {
    throw new Error("Failed to clear cart");
  }
  const cart = await response.json();
  dispatchCartUpdate();
  return cart;
}

/**
 * Merge guest cart to user cart (call after login)
 */
export async function mergeCart(): Promise<Cart> {
  const response = await fetchWithRefresh(`/api/cart/merge`, {
    method: "POST",
  });
  if (!response.ok) {
    throw new Error("Failed to merge cart");
  }
  const cart = await response.json();
  dispatchCartUpdate();
  return cart;
}
