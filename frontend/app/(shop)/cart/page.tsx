"use client";

import { useState, useEffect } from "react";
import Link from "next/link";
import styles from "./cart.module.css";
import ProductImage from "../../components/ProductImage/ProductImage";
import {
  getCart,
  updateCartItemQuantity,
  removeCartItem,
  clearCart as clearCartService,
  Cart
} from "../../services/cartService";
import { CartSkeleton } from "../../components/SkeletonLoader/SkeletonLoader";
import ProductRecommendations from "../../components/ProductRecommendations/ProductRecommendations";

export default function CartPage() {
  const [cart, setCart] = useState<Cart | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [updating, setUpdating] = useState<number | null>(null);

  useEffect(() => {
    fetchCart();
  }, []);

  const fetchCart = async () => {
    try {
      const data = await getCart();
      setCart(data);
      setError(null);
    } catch (err) {
      setError("Failed to load cart");
    } finally {
      setLoading(false);
    }
  };

  const updateQuantity = async (itemId: number, newQuantity: number) => {
    if (!cart || newQuantity < 0) return;

    setUpdating(itemId);
    try {
      const updatedCart = await updateCartItemQuantity(itemId, newQuantity);
      setCart(updatedCart);
      setError(null);
    } catch (err) {
      setError("Failed to update quantity");
    } finally {
      setUpdating(null);
    }
  };

  const removeItem = async (itemId: number) => {
    if (!cart) return;

    setUpdating(itemId);
    try {
      const updatedCart = await removeCartItem(itemId);
      setCart(updatedCart);
      setError(null);
    } catch (err) {
      setError("Failed to remove item");
    } finally {
      setUpdating(null);
    }
  };

  const handleClearCart = async () => {
    if (!cart) return;

    try {
      const updatedCart = await clearCartService();
      setCart(updatedCart);
      setError(null);
    } catch (err) {
      setError("Failed to clear cart");
    }
  };

  if (loading) {
    return (
      <div className={styles.container} role="main" aria-busy="true">
        <CartSkeleton />
      </div>
    );
  }

  if (error) {
    return (
      <div className={styles.container} role="main">
        <div className={styles.error} role="alert" aria-live="polite">
          <h1>Error</h1>
          <p>{error}</p>
          <button onClick={fetchCart} className={styles.retryButton}>
            Try Again
          </button>
        </div>
      </div>
    );
  }

  if (!cart || cart.empty) {
    return (
      <div className={styles.container} role="main">
        <div className={styles.emptyCart}>
          <h1>Your Cart is Empty</h1>
          <p>Looks like you haven&apos;t added any items to your cart yet.</p>
          <Link href="/shop" className={styles.continueShoppingBtn}>
            Continue Shopping
          </Link>
        </div>
      </div>
    );
  }

  return (
    <div className={styles.container} role="main">
      <header className={styles.header}>
        <h1>Shopping Cart</h1>
        <p aria-live="polite">
          {cart.totalItems} {cart.totalItems === 1 ? "item" : "items"} in your cart
        </p>
      </header>

      {/* Cart Items */}
      <section className={styles.cartContent} aria-label="Cart items">
        <div className={styles.cartItems}>
          <table className={styles.cartTable} role="table">
            <thead>
              <tr>
                <th scope="col">Product</th>
                <th scope="col">Price</th>
                <th scope="col">Quantity</th>
                <th scope="col">Total</th>
                <th scope="col">
                  <span className="sr-only">Actions</span>
                </th>
              </tr>
            </thead>
            <tbody>
              {cart.items.map((item) => (
                <tr
                  key={`${item.productId}-${item.id}`}
                  className={`${styles.cartItem} ${updating === item.id ? styles.updating : ""
                    }`}
                >
                  <td className={styles.productCell}>
                    <div className={styles.productInfo}>
                      {item.imageUrl && (
                        <ProductImage
                          src={item.imageUrl}
                          alt={item.productName}
                          className={styles.productThumbnail}
                          width={40}
                          height={40}
                          priority
                        />
                      )}
                      <div className={styles.productDetails}>
                        <Link
                          href={`/shop/product/${item.productId}`}
                          className={styles.productName}
                        >
                          {item.productName}
                        </Link>
                        {!item.inStock && (
                          <span className={styles.outOfStock} role="alert">
                            Out of Stock
                          </span>
                        )}
                        {item.inStock && item.availableStock < 10 && (
                          <span className={styles.lowStock}>
                            Only {item.availableStock} left
                          </span>
                        )}
                      </div>
                    </div>
                  </td>
                  <td className={styles.priceCell}>
                    ${item.unitPrice.toFixed(2)}
                  </td>
                  <td className={styles.quantityCell}>
                    <div
                      className={styles.quantityControls}
                      role="group"
                      aria-label={`Quantity for ${item.productName}`}
                    >
                      <button
                        onClick={() => updateQuantity(item.id, item.quantity - 1)}
                        disabled={item.quantity <= 1 || updating === item.id}
                        aria-label="Decrease quantity"
                        className={styles.quantityBtn}
                      >
                        −
                      </button>
                      <input
                        type="number"
                        min="1"
                        max={item.availableStock}
                        value={item.quantity}
                        onChange={(e) =>
                          updateQuantity(item.id, parseInt(e.target.value) || 1)
                        }
                        aria-label="Quantity"
                        className={styles.quantityInput}
                      />
                      <button
                        onClick={() => updateQuantity(item.id, item.quantity + 1)}
                        disabled={
                          item.quantity >= item.availableStock ||
                          updating === item.id
                        }
                        aria-label="Increase quantity"
                        className={styles.quantityBtn}
                      >
                        +
                      </button>
                    </div>
                  </td>
                  <td className={styles.totalCell}>
                    <strong>${item.lineTotal.toFixed(2)}</strong>
                  </td>
                  <td className={styles.actionsCell}>
                    <button
                      onClick={() => removeItem(item.id)}
                      disabled={updating === item.id}
                      aria-label={`Remove ${item.productName} from cart`}
                      className={styles.removeBtn}
                    >
                      <svg
                        xmlns="http://www.w3.org/2000/svg"
                        width="20"
                        height="20"
                        viewBox="0 0 24 24"
                        fill="none"
                        stroke="currentColor"
                        strokeWidth="2"
                        aria-hidden="true"
                      >
                        <path d="M3 6h18M19 6v14a2 2 0 01-2 2H7a2 2 0 01-2-2V6m3 0V4a2 2 0 012-2h4a2 2 0 012 2v2" />
                      </svg>
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>

          <div className={styles.cartActions}>
            <button onClick={handleClearCart} className={styles.clearCartBtn}>
              Clear Cart
            </button>
            <Link href="/shop" className={styles.continueShoppingLink}>
              Continue Shopping
            </Link>
          </div>

          {/* Frequently Bought Together */}
          {cart.items.length > 0 && (
            <div className={styles.recommendationsSection}>
              <ProductRecommendations
                type="CART"
                cartProductIds={cart.items.map(item => item.productId)}
                limit={4}
                title="Frequently Bought Together"
                showReason={true}
              />
            </div>
          )}
        </div>

        {/* Order Summary */}
        <aside className={styles.orderSummary} aria-label="Order summary">
          <h2>Order Summary</h2>

          <div className={styles.summaryRow}>
            <span>Subtotal</span>
            <span>${cart.subtotal.toFixed(2)}</span>
          </div>

          <div className={styles.summaryRow}>
            <span>Shipping</span>
            <span>Calculated at checkout</span>
          </div>

          <div className={styles.summaryRow}>
            <span>Tax</span>
            <span>Calculated at checkout</span>
          </div>

          <hr className={styles.divider} />

          <div className={styles.summaryTotal}>
            <span>Estimated Total</span>
            <span>${cart.subtotal.toFixed(2)}</span>
          </div>

          <Link
            href="/checkout"
            className={styles.checkoutBtn}
            aria-label="Proceed to checkout"
          >
            Proceed to Checkout
          </Link>

          <div className={styles.securityBadges}>
            <div className={styles.badge}>
              <svg
                xmlns="http://www.w3.org/2000/svg"
                width="16"
                height="16"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                strokeWidth="2"
                aria-hidden="true"
              >
                <path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z" />
              </svg>
              <span>Secure Checkout</span>
            </div>
            <div className={styles.badge}>
              <svg
                xmlns="http://www.w3.org/2000/svg"
                width="16"
                height="16"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                strokeWidth="2"
                aria-hidden="true"
              >
                <rect x="1" y="4" width="22" height="16" rx="2" ry="2" />
                <line x1="1" y1="10" x2="23" y2="10" />
              </svg>
              <span>Multiple Payment Options</span>
            </div>
          </div>
        </aside>
      </section>
    </div>
  );
}