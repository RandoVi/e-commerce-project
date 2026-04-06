'use client';

import { useEffect, useState } from 'react';
import Link from 'next/link';
import { useParams } from 'next/navigation';

import styles from './order-confirmation.module.css';
import { fetchOrderByNumber } from '../../../services/orderService';
import { fetchWithRefresh } from '../../../services/fetchWithRefresh';
import ProductImage from '../../../components/ProductImage/ProductImage';

interface OrderItem {
    id: number;
    productId: number;
    productName: string;
    imageUrl: string;
    quantity: number;
    unitPrice: number;
    lineTotal: number;
}

interface OrderDetails {
    id: number;
    orderNumber: string;
    status: string;
    items: OrderItem[];
    subtotal: number;
    shippingCost: number;
    taxAmount: number;
    totalAmount: number;
    totalItems: number;
    shippingAddress: {
        firstName: string;
        lastName: string;
        addressLine1: string;
        addressLine2?: string;
        city: string;
        state: string;
        postalCode: string;
        country: string;
        phone?: string;
    };
    billingAddress?: any;
    trackingNumber?: string;
    shippingCarrier?: string;
    createdAt: string;
    paidAt?: string;
    shippedAt?: string;
    deliveredAt?: string;
}

function formatDateLabel(dateValue: Date): string {
    return dateValue.toLocaleDateString(undefined, {
        weekday: 'short',
        month: 'short',
        day: 'numeric',
        year: 'numeric',
    });
}

function getEstimatedDelivery(order: OrderDetails): string | null {
    // Only show estimated delivery for paid orders
    if (!order.paidAt && order.status === 'PROCESSING') {
        return null;
    }

    if (order.status === 'CANCELLED') {
        return null;
    }

    if (order.status === 'DELIVERED' && order.deliveredAt) {
        return `Delivered on ${formatDateLabel(new Date(order.deliveredAt))}`;
    }

    if (order.status === 'SHIPPED' && order.shippedAt) {
        const estimate = new Date(order.shippedAt);
        estimate.setDate(estimate.getDate() + 4);
        return `Estimated delivery: ${formatDateLabel(estimate)}`;
    }

    // Only show estimated delivery for paid orders
    if (order.paidAt) {
        const placedAt = new Date(order.createdAt);
        placedAt.setDate(placedAt.getDate() + 7);
        return `Estimated delivery: ${formatDateLabel(placedAt)}`;
    }

    return null;
}

export default function OrderConfirmationPage() {
    const params = useParams();
    const orderNumber = params.orderNumber as string;

    const [order, setOrder] = useState<OrderDetails | null>(null);
    const [loading, setLoading] = useState(true);
    const [isLoggedIn, setIsLoggedIn] = useState<boolean | null>(null);

    useEffect(() => {
        if (orderNumber) {
            const fetchOrder = async () => {
                try {
                    const data = await fetchOrderByNumber(orderNumber);
                    setOrder(data);
                } catch (error) {
                    console.error('Failed to fetch order:', error);
                } finally {
                    setLoading(false);
                }
            };
            fetchOrder();
        }
    }, [orderNumber]);

    // Check if user is logged in; show "View Your Orders" only to authenticated users
    useEffect(() => {
        const checkLogin = async () => {
            try {
                const res = await fetchWithRefresh('/api/account/me');
                setIsLoggedIn(res.ok);
            } catch (err) {
                setIsLoggedIn(false);
            }
        };
        checkLogin();
    }, []);

    if (loading) {
        return (
            <div className={styles['confirmation-container']}>
                <div className={styles['skeleton-loader']}>Loading order details...</div>
            </div>
        );
    }

    const estimatedDeliveryText = order ? getEstimatedDelivery(order) : null;

    return (
        <div className={styles['confirmation-container']}>
            <div className={styles['success-icon']}>✓</div>
            <h1 className={styles['confirmation-title']}>{order ? `Order ${order.status}` : 'Order Status'}</h1>
            <p className={styles['order-number']}>Order #{orderNumber}</p>

            <p className={styles['confirmation-message']}>
                {order && (order.status === 'PROCESSING') ?
                    "Your payment is being processed. You can cancel the order while it's being processed." :
                    "Thank you for your purchase! We've sent a confirmation email to your inbox."}
            </p>

            {estimatedDeliveryText && (
                <p className={styles['estimated-delivery']}>
                    {estimatedDeliveryText}
                </p>
            )}

            {order && (
                <div className={styles['order-details']}>
                    <h2 className={styles['order-section-title']}>Order Summary</h2>
                    <div className={styles['items-list']}>
                        {order.items.map((item) => (
                            <div key={item.id} className={styles['item-row']}>
                                {item.imageUrl && (
                                    <ProductImage src={item.imageUrl} alt={item.productName} width={40} height={40} style={{ objectFit: 'cover', marginRight: 8, borderRadius: 4 }} />
                                )}
                                <span className={styles['item-name']}>{item.productName} (x{item.quantity})</span>
                                <span className={styles['item-price']}>${item.lineTotal.toFixed(2)}</span>
                            </div>
                        ))}
                    </div>

                    <div className={styles['total-row']}>
                        <span>Subtotal</span>
                        <span>${order.subtotal.toFixed(2)}</span>
                    </div>
                    <div className={styles['total-row']}>
                        <span>Shipping</span>
                        <span>${order.shippingCost.toFixed(2)}</span>
                    </div>
                    <div className={styles['total-row']}>
                        <span>Tax</span>
                        <span>${order.taxAmount.toFixed(2)}</span>
                    </div>
                    <div className={styles['total-row']}>
                        <span>Total</span>
                        <span>${order.totalAmount.toFixed(2)}</span>
                    </div>

                    <div className={styles['shipping-info']}>
                        <h3 className={styles['shipping-info-title']}>Shipping To</h3>
                        <p className={styles['shipping-info-text']}>
                            <strong>Name:</strong> {order.shippingAddress.firstName} {order.shippingAddress.lastName}<br />
                            <strong>Street Address:</strong> {order.shippingAddress.addressLine1}<br />
                            {order.shippingAddress.addressLine2 && <><strong>Unit/Apartment:</strong> {order.shippingAddress.addressLine2}<br /></>}
                            <strong>City:</strong> {order.shippingAddress.city}<br />
                            <strong>State:</strong> {order.shippingAddress.state}<br />
                            <strong>Postal Code:</strong> {order.shippingAddress.postalCode}<br />
                            <strong>Country:</strong> {order.shippingAddress.country}<br />
                            {order.shippingAddress.phone && <><strong>Phone:</strong> {order.shippingAddress.phone}</>}
                        </p>
                    </div>
                </div>
            )}

            <div className={styles['action-buttons']}>
                <Link href="/shop" className={styles['btn-primary']}>Continue Shopping</Link>
                {isLoggedIn && (
                    <Link href="/account/orders" className={styles['btn-secondary']}>View Your Orders</Link>
                )}
                {order && (order.status === 'PROCESSING') && (
                    <button
                        className={styles['btn-secondary']}
                        onClick={async () => {
                            try {
                                const res = await fetch(`/api/orders/${order.id}/cancel`, { method: 'POST' });
                                if (!res.ok) throw new Error('Cancellation failed');
                                const updated = await res.json();
                                setOrder(updated);
                                alert('Order cancelled successfully');
                            } catch (err) {
                                console.error('Cancel order failed', err);
                                alert('Failed to cancel order');
                            }
                        }}
                    >Cancel Order</button>
                )}
            </div>
        </div>
    );
}
