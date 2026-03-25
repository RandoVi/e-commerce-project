import React, { useState, useRef, useEffect } from 'react';
import Image from 'next/image';
import styles from './CartPreview.module.css';

/**
 * Cart Item for preview display
 */
interface CartPreviewItem {
    id: number;
    productId: number;
    productName: string;
    quantity: number;
    price: number;
    lineTotal: number;
    imageUrl?: string;
}

/**
 * CartPreview Props
 */
interface CartPreviewProps {
    items: CartPreviewItem[];
    subtotal: number;
    tax?: number;
    shipping?: number;
    total: number;
    itemCount: number;
    isVisible?: boolean;
    onCheckout?: () => void;
    onViewCart?: () => void;
    onClearCart?: () => void;
    onItemClick?: (productId: number) => void;
}

/**
 * CartPreview
 * 
 * Hover preview component for shopping cart.
 * Displays:
 * - Cart items (thumbnail, name, quantity, price)
 * - Subtotal and total
 * - Quick action buttons (View Cart, Checkout)
 * 
 * Shows on hover of cart icon/button and auto-hides when mouse leaves.
 * Animated expand/collapse for smooth UX.
 * 
 * @returns React component
 */
export const CartPreview: React.FC<CartPreviewProps> = ({
    items,
    subtotal,
    tax = 0,
    shipping = 0,
    total,
    itemCount,
    isVisible = false,
    onCheckout,
    onViewCart,
    onClearCart,
    onItemClick,
}) => {
    const containerRef = useRef<HTMLDivElement>(null);

    return (
        <div ref={containerRef} className={styles.cartPreviewContainer}>
            {/* Popover */}
            {isVisible && (
                <div className={styles.previewPopover}>
                    {/* Header */}
                    <div className={styles.header}>
                        <h3>Shopping Cart</h3>
                        <span className={styles.itemCount}>{itemCount} items</span>
                    </div>

                    {/* Items List */}
                    <div className={styles.itemsList}>
                        {items.length > 0 ? (
                            items.slice(0, 5).map((item) => (
                                <div
                                    key={item.id}
                                    className={styles.cartItem}
                                    onClick={() => onItemClick?.(item.productId)}
                                >
                                    {/* Product Image */}
                                    {item.imageUrl && (
                                        <div className={styles.itemImage}>
                                            <Image
                                                src={item.imageUrl}
                                                alt={item.productName}
                                                width={56}
                                                height={56}
                                                style={{ objectFit: 'cover', borderRadius: 4 }}
                                                onError={() => { /* fallback handled by server or placeholder */ }}
                                            />
                                        </div>
                                    )}

                                    {/* Item Details */}
                                    <div className={styles.itemDetails}>
                                        <p className={styles.itemName}>{item.productName}</p>
                                        <p className={styles.itemQuantity}>Qty: {item.quantity}</p>
                                        <p className={styles.itemPrice}>
                                            ${item.lineTotal.toFixed(2)}
                                        </p>
                                    </div>
                                </div>
                            ))
                        ) : (
                            <div className={styles.emptyCart}>
                                <p>Your cart is empty</p>
                            </div>
                        )}
                    </div>

                    {/* Show more indicator if cart has many items */}
                    {items.length > 5 && (
                        <div className={styles.moreItems}>
                            +{items.length - 5} more items
                        </div>
                    )}

                    {/* Pricing Summary */}
                    {items.length > 0 && (
                        <div className={styles.pricingSummary}>
                            <div className={styles.priceRow}>
                                <span>Subtotal:</span>
                                <span>${subtotal.toFixed(2)}</span>
                            </div>
                            {shipping > 0 && (
                                <div className={styles.priceRow}>
                                    <span>Shipping:</span>
                                    <span>${shipping.toFixed(2)}</span>
                                </div>
                            )}
                            {tax > 0 && (
                                <div className={styles.priceRow}>
                                    <span>Tax:</span>
                                    <span>${tax.toFixed(2)}</span>
                                </div>
                            )}
                            <div className={styles.totalRow}>
                                <span>Total:</span>
                                <span>${total.toFixed(2)}</span>
                            </div>
                        </div>
                    )}

                    {/* Action Buttons */}
                    {items.length > 0 && (
                        <div className={styles.actions}>
                            {onViewCart && (
                                <button className={styles.viewCartBtn} onClick={onViewCart}>
                                    View Cart
                                </button>
                            )}
                            {onCheckout && (
                                <button className={styles.checkoutBtn} onClick={onCheckout}>
                                    Checkout
                                </button>
                            )}
                            {onClearCart && (
                                <button className={styles.clearCartBtn} onClick={onClearCart}>
                                    Clear Cart
                                </button>
                            )}
                        </div>
                    )}
                </div>
            )}
        </div>
    );
};

export default CartPreview;
