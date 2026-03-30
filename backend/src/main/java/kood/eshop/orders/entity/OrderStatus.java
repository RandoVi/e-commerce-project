package kood.eshop.orders.entity;

/**
 * Order Status Enum - defines the workflow states for an order
 * 
 * Workflow: PROCESSING -> PAID -> SHIPPED -> DELIVERED
 * \-> CANCELLED
 * PAID -> REFUNDED
 * PROCESSING -> FAILED (payment failed)
 */
public enum OrderStatus {
    PROCESSING, // Order created, awaiting payment
    PAID, // Payment confirmed
    SHIPPED, // Order has been shipped
    DELIVERED, // Order delivered to customer
    FAILED, // Payment failed
    CANCELLED, // Order was cancelled
    REFUNDED // Payment was refunded
}
