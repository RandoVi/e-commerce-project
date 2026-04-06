"use client";
import { Fragment, useEffect, useState } from "react";
import Link from "next/link";
import { fetchWithRefresh } from "../../../services/fetchWithRefresh";
import { OrdersListSkeleton } from "../../../components/SkeletonLoader/SkeletonLoader";
import styles from "./orders.module.css";
import ProductImage from "../../../components/ProductImage/ProductImage";

interface OrderItem {
  id: number;
  productName: string;
  imageUrl?: string;
  quantity: number;
  unitPrice: number;
  lineTotal: number;
}

interface Order {
  id: number;
  orderNumber: string;
  totalAmount: number;
  status: string;
  createdAt: string;
  items: OrderItem[];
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
}

type SortField = "date" | "status" | "total";
type SortDir = "asc" | "desc";

const STATUS_ORDER: Record<string, number> = {
  PROCESSING: 0, PAID: 1, SHIPPED: 2, DELIVERED: 3, FAILED: 4, CANCELLED: 5, REFUNDED: 6,
};

export default function OrdersPage() {
  const [orders, setOrders] = useState<Order[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [sortField, setSortField] = useState<SortField>("date");
  const [sortDir, setSortDir] = useState<SortDir>("desc");
  const [statusFilter, setStatusFilter] = useState<string>("ALL");
  const [expandedOrder, setExpandedOrder] = useState<number | null>(null);

  useEffect(() => { fetchOrders(); }, []);

  const fetchOrders = async () => {
    try {
      const res = await fetchWithRefresh(`/api/orders/my-orders`);
      if (!res.ok) throw new Error("Failed to fetch orders");
      const data = await res.json();
      setOrders(data);
    } catch (e: any) {
      setError(e.message);
    } finally {
      setLoading(false);
    }
  };

  const handleCancelOrder = async (orderId: number) => {
    if (!confirm("Are you sure you want to cancel this order? If paid, a full refund will be processed.")) return;
    try {
      const res = await fetchWithRefresh(`/api/orders/${orderId}/cancel`, { method: "POST" });
      if (!res.ok) throw new Error("Failed to cancel order");
      alert("Order cancelled successfully.");
      fetchOrders();
    } catch (e: any) {
      alert(e.message);
    }
  };

  const getStatusClass = (status: string) => {
    const s = status.toLowerCase();
    if (s.includes("pending")) return styles.statusPending;
    if (s.includes("paid")) return styles.statusPaid;
    if (s.includes("processing")) return styles.statusProcessing;
    if (s.includes("shipped")) return styles.statusShipped;
    if (s.includes("delivered")) return styles.statusDelivered;
    if (s.includes("failed")) return styles.statusFailed;
    if (s.includes("cancelled")) return styles.statusCancelled;
    if (s.includes("refunded")) return styles.statusRefunded;
    return styles.statusPending;
  };

  const handleSort = (field: SortField) => {
    if (sortField === field) {
      setSortDir(d => d === "asc" ? "desc" : "asc");
    } else {
      setSortField(field);
      setSortDir("asc");
    }
  };

  const sortIcon = (field: SortField) => {
    if (sortField !== field) return <span className={styles.sortIconNeutral}>⇅</span>;
    return sortDir === "asc"
      ? <span className={styles.sortIconActive}>↑</span>
      : <span className={styles.sortIconActive}>↓</span>;
  };

  const allStatuses = Array.from(new Set(orders.map(o => o.status)));

  const displayed = orders
    .filter(o => statusFilter === "ALL" || o.status === statusFilter)
    .sort((a, b) => {
      let cmp = 0;
      if (sortField === "date") cmp = new Date(a.createdAt).getTime() - new Date(b.createdAt).getTime();
      else if (sortField === "status") cmp = (STATUS_ORDER[a.status] ?? 99) - (STATUS_ORDER[b.status] ?? 99);
      else if (sortField === "total") cmp = a.totalAmount - b.totalAmount;
      return sortDir === "asc" ? cmp : -cmp;
    });

  if (loading) {
    return (
      <div className={styles.ordersPage}>
        <div className={styles.ordersContainer}>
          <h1 className={styles.ordersHeader}>Your Orders</h1>
          <OrdersListSkeleton number={3} />
        </div>
      </div>
    );
  }

  if (error) return <div className={styles.ordersPage} style={{ color: "red" }}>{error}</div>;

  return (
    <div className={styles.ordersPage}>
      <div className={styles.ordersContainer}>
        <Link href="/account" className={styles.backButton}>← Back to Account</Link>
        <h1 className={styles.ordersHeader}>Your Orders</h1>

        {orders.length === 0 ? (
          <div className={styles.ordersEmpty}>
            <p>No orders found. Start shopping!</p>
            <Link href="/shop" className={styles.orderLink}>Continue Shopping</Link>
          </div>
        ) : (
          <>
            {/* Controls */}
            <div className={styles.controls}>
              <div className={styles.filterGroup}>
                <label htmlFor="account-order-status-filter" className={styles.filterLabel}>Filter by Status:</label>
                <select
                  id="account-order-status-filter"
                  className={styles.filterSelect}
                  value={statusFilter}
                  onChange={e => setStatusFilter(e.target.value)}
                >
                  <option value="ALL">All Statuses</option>
                  {allStatuses.map(s => (
                    <option key={s} value={s}>{s.charAt(0) + s.slice(1).toLowerCase()}</option>
                  ))}
                </select>
              </div>
              <div className={styles.resultCount}>
                {displayed.length} of {orders.length} orders
              </div>
            </div>

            {displayed.length === 0 ? (
              <div className={styles.ordersEmpty}>
                <p>No orders match this filter.</p>
              </div>
            ) : (
              <div className={styles.ordersTableWrapper}>
                <table className={styles.ordersTable}>
                  <thead className={styles.ordersTableHead}>
                    <tr>
                      <th className={styles.ordersTableHeader}>Order #</th>
                      <th className={`${styles.ordersTableHeader} ${styles.sortable}`}>
                        <button
                          type="button"
                          className={styles.sortButton}
                          onClick={() => handleSort("date")}
                          aria-label={`Sort by date ${sortField === "date" && sortDir === "asc" ? "descending" : "ascending"}`}
                        >
                          Date {sortIcon("date")}
                        </button>
                      </th>
                      <th className={`${styles.ordersTableHeader} ${styles.sortable}`}>
                        <button
                          type="button"
                          className={styles.sortButton}
                          onClick={() => handleSort("status")}
                          aria-label={`Sort by status ${sortField === "status" && sortDir === "asc" ? "descending" : "ascending"}`}
                        >
                          Status {sortIcon("status")}
                        </button>
                      </th>
                      <th className={`${styles.ordersTableHeader} ${styles.sortable}`}>
                        <button
                          type="button"
                          className={styles.sortButton}
                          onClick={() => handleSort("total")}
                          aria-label={`Sort by total ${sortField === "total" && sortDir === "asc" ? "descending" : "ascending"}`}
                        >
                          Total {sortIcon("total")}
                        </button>
                      </th>
                      <th className={styles.ordersTableHeader}>Items</th>
                      <th className={styles.ordersTableHeader}>Actions</th>
                    </tr>
                  </thead>
                  <tbody className={styles.ordersTableBody}>
                    {displayed.map(order => (
                      <Fragment key={order.id}>
                        <tr className={styles.ordersTableRow}>
                          <td className={`${styles.ordersTableCell} ${styles.orderNumber}`}>
                            {order.orderNumber}
                          </td>
                          <td className={`${styles.ordersTableCell} ${styles.orderDate}`}>
                            {new Date(order.createdAt).toLocaleDateString("en-GB", {
                              day: "2-digit", month: "short", year: "numeric"
                            })}
                          </td>
                          <td className={styles.ordersTableCell}>
                            <span className={`${styles.orderStatus} ${getStatusClass(order.status)}`}>
                              {order.status.charAt(0) + order.status.slice(1).toLowerCase()}
                            </span>
                          </td>
                          <td className={`${styles.ordersTableCell} ${styles.orderTotal}`}>
                            ${order.totalAmount.toFixed(2)}
                          </td>
                          <td className={styles.ordersTableCell}>
                            <span className={styles.itemCount}>{order.items.length} item{order.items.length !== 1 ? "s" : ""}</span>
                          </td>
                          <td className={styles.ordersTableCell}>
                            <div className={styles.actionsCell}>
                              <button
                                className={styles.detailsBtn}
                                onClick={() => setExpandedOrder(expandedOrder === order.id ? null : order.id)}
                              >
                                {expandedOrder === order.id ? "Hide" : "View Details"}
                              </button>
                              {["PENDING", "PAID", "PROCESSING"].includes(order.status) && (
                                <button
                                  className={styles.cancelBtn}
                                  onClick={(e) => {
                                    e.stopPropagation();
                                    handleCancelOrder(order.id);
                                  }}
                                >
                                  Cancel
                                </button>
                              )}
                            </div>
                          </td>
                        </tr>

                        {/* Expandable detail row */}
                        {expandedOrder === order.id && (
                          <tr key={`${order.id}-detail`} className={styles.detailRow}>
                            <td colSpan={6} className={styles.detailCell}>
                              <div className={styles.detailPanel}>
                                <div className={styles.detailGrid}>

                                  {/* Items */}
                                  <div className={styles.detailSection}>
                                    <h4 className={styles.detailSectionTitle}>🛍 Order Items</h4>
                                    <div className={styles.detailItemsList}>
                                      {order.items.map(item => (
                                        <div key={item.id} className={styles.detailItem}>
                                          {item.imageUrl && (
                                            <ProductImage
                                              src={item.imageUrl}
                                              alt={item.productName}
                                              className={styles.detailItemImg}
                                              width={40}
                                              height={40}
                                            />
                                          )}
                                          <div className={styles.detailItemInfo}>
                                            <span className={styles.detailItemName}>{item.productName}</span>
                                            <span className={styles.detailItemMeta}>
                                              {item.quantity} × ${item.unitPrice.toFixed(2)}
                                            </span>
                                          </div>
                                          <span className={styles.detailItemTotal}>
                                            ${item.lineTotal.toFixed(2)}
                                          </span>
                                        </div>
                                      ))}
                                    </div>
                                    <div className={styles.detailTotals}>
                                      <div className={styles.detailTotalRow}>
                                        <span>Order Total</span>
                                        <strong>${order.totalAmount.toFixed(2)}</strong>
                                      </div>
                                    </div>
                                  </div>

                                  {/* Shipping address */}
                                  {order.shippingAddress && (
                                    <div className={styles.detailSection}>
                                      <h4 className={styles.detailSectionTitle}>📦 Shipping Address</h4>
                                      <address className={styles.shippingAddress}>
                                        <div>{order.shippingAddress.firstName} {order.shippingAddress.lastName}</div>
                                        <div>{order.shippingAddress.addressLine1}</div>
                                        {order.shippingAddress.addressLine2 && <div>{order.shippingAddress.addressLine2}</div>}
                                        <div>{order.shippingAddress.city}, {order.shippingAddress.state} {order.shippingAddress.postalCode}</div>
                                        <div>{order.shippingAddress.country}</div>
                                        {order.shippingAddress.phone && <div>📞 {order.shippingAddress.phone}</div>}
                                      </address>
                                    </div>
                                  )}
                                </div>
                              </div>
                            </td>
                          </tr>
                        )}
                      </Fragment>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </>
        )}
      </div>
    </div>
  );
}
