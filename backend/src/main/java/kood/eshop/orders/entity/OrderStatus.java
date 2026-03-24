package kood.eshop.orders.entity;

/**
 * Order Status Enum - defines the workflow states for an order
 * 
 * Workflow: PENDING -> PAID -> PROCESSING -> SHIPPED -> DELIVERED
 * \-> CANCELLED
 * PAID -> REFUNDED
 */
public enum OrderStatus {
    PENDING, // Order created, awaiting payment
    PAID, // Payment confirmed
    PROCESSING, // Order is being prepared
    SHIPPED, // Order has been shipped
    DELIVERED, // Order delivered to customer
    FAILED, // Payment failed
    CANCELLED, // Order was cancelled
    REFUNDED // Payment was refunded
}
