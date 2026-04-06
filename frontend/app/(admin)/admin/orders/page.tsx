"use client";
import styles from './page.module.css';
import { useEffect, useState } from 'react';
import Link from 'next/link';
import { fetchWithRefresh } from '../../../services/fetchWithRefresh';
import ProductImage from '../../../components/ProductImage/ProductImage';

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
  customerEmail: string;
  customerName: string;
  user?: { email: string; name?: string };
  createdAt: string;
  items?: OrderItem[];
  shippingAddress?: {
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

type SortField = 'date' | 'status' | 'total';
type SortDir = 'asc' | 'desc';

const STATUS_ORDER: Record<string, number> = {
  PROCESSING: 0, PAID: 1, SHIPPED: 2, DELIVERED: 3, FAILED: 4, CANCELLED: 5, REFUNDED: 6,
};

const ORDER_STATUS_OPTIONS = ['ALL', 'PROCESSING', 'PAID', 'SHIPPED', 'DELIVERED', 'FAILED', 'CANCELLED', 'REFUNDED'] as const;

export default function AdminOrdersPage() {
  const [orders, setOrders] = useState<Order[]>([]);
  const [totalOrders, setTotalOrders] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [page, setPage] = useState(0);
  const [pageSize, setPageSize] = useState(10);
  const [loading, setLoading] = useState(true);
  const [searchTerm, setSearchTerm] = useState('');
  const [sortField, setSortField] = useState<SortField>('date');
  const [sortDir, setSortDir] = useState<SortDir>('desc');
  const [statusFilter, setStatusFilter] = useState<string>('ALL');
  const [detailOrder, setDetailOrder] = useState<Order | null>(null);
  const [detailLoading, setDetailLoading] = useState(false);

  const [isCreateModalOpen, setIsCreateModalOpen] = useState(false);
  const [createCustomerEmail, setCreateCustomerEmail] = useState('');
  const [createShippingAddress, setCreateShippingAddress] = useState({
    firstName: '', lastName: '', addressLine1: '', addressLine2: '', city: '', state: '', postalCode: '', country: '', phone: ''
  });
  const [createItems, setCreateItems] = useState<{ productId: number, quantity: number }[]>([]);
  const [createProductId, setCreateProductId] = useState('');
  const [createQuantity, setCreateQuantity] = useState('1');
  const [createStatus, setCreateStatus] = useState('PAID');
  const [createSaving, setCreateSaving] = useState(false);

  useEffect(() => { fetchOrders(); }, [page, pageSize, statusFilter, searchTerm]);

  const fetchOrders = async () => {
    try {
      const params = new URLSearchParams();
      params.set('page', String(page));
      params.set('size', String(pageSize));
      if (searchTerm.trim()) params.set('search', searchTerm.trim());
      if (statusFilter !== 'ALL') params.set('status', statusFilter);

      const res = await fetchWithRefresh(`/api/admin/orders?${params.toString()}`);
      const data = await res.json();
      setOrders(data.content || []);
      setTotalOrders(typeof data.totalElements === 'number' ? data.totalElements : (data.content || []).length);
      setTotalPages(typeof data.totalPages === 'number' ? Math.max(1, data.totalPages) : 1);
    } catch (error) {
      console.error('Failed to fetch orders', error);
    } finally {
      setLoading(false);
    }
  };

  const resetAndSetSearchTerm = (value: string) => {
    setPage(0);
    setSearchTerm(value);
  };

  const resetAndSetStatusFilter = (value: string) => {
    setPage(0);
    setStatusFilter(value);
  };

  const resetAndSetPageSize = (value: number) => {
    setPage(0);
    setPageSize(value);
  };

  const deleteOrder = async (id: number) => {
    if (!confirm('Are you sure you want to delete this order?')) return;
    try {
      await fetchWithRefresh(`/api/admin/orders/${id}`, { method: 'DELETE' });
      fetchOrders();
    } catch (error) {
      console.error('Failed to delete order', error);
      alert('Failed to delete order');
    }
  };

  const handleCreateOrder = async () => {
    if (!createCustomerEmail || createItems.length === 0 || !createShippingAddress.firstName || !createShippingAddress.city) {
      return alert("Missing required fields (email, at least one item, name, city).");
    }
    setCreateSaving(true);
    try {
      const res = await fetchWithRefresh(`/api/admin/orders`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          customerEmail: createCustomerEmail,
          shippingAddress: createShippingAddress,
          items: createItems,
          status: createStatus
        })
      });
      if (res.ok) {
        setIsCreateModalOpen(false);
        setCreateCustomerEmail('');
        setCreateItems([]);
        fetchOrders();
      } else {
        alert("Failed to create order.");
      }
    } catch (e) {
      console.error(e);
      alert("Failed to create order.");
    } finally {
      setCreateSaving(false);
    }
  };

  const updateStatus = async (id: number, status: string) => {
    try {
      await fetchWithRefresh(`/api/admin/orders/${id}/status`, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ status })
      });
      fetchOrders();
      // If detail modal is open for this order, refresh it too
      if (detailOrder?.id === id) {
        setDetailOrder(prev => prev ? { ...prev, status } : null);
      }
    } catch (error) {
      console.error('Failed to update status', error);
    }
  };

  const openDetail = async (order: Order) => {
    setDetailOrder(order);
    if (!order.items) {
      setDetailLoading(true);
      try {
        const res = await fetchWithRefresh(`/api/admin/orders/${order.id}`);
        if (res.ok) {
          const data = await res.json();
          setDetailOrder(data);
        }
      } catch (e) {
        console.error('Failed to load order detail', e);
      } finally {
        setDetailLoading(false);
      }
    }
  };

  const handleSort = (field: SortField) => {
    if (sortField === field) setSortDir(d => d === 'asc' ? 'desc' : 'asc');
    else { setSortField(field); setSortDir('asc'); }
  };

  const sortIcon = (field: SortField) => {
    if (sortField !== field) return <span className={styles.sortIconNeutral}>⇅</span>;
    return sortDir === 'asc'
      ? <span className={styles.sortIconActive}>↑</span>
      : <span className={styles.sortIconActive}>↓</span>;
  };

  const isEmptyResult = totalOrders === 0;
  const hasPageGap = totalOrders > 0 && orders.length === 0;

  const displayed = orders
    .filter(o => {
      const query = searchTerm.trim().toLowerCase();
      const matchesSearch = !query
        || o.orderNumber.toLowerCase().includes(query)
        || o.customerName.toLowerCase().includes(query)
        || o.customerEmail.toLowerCase().includes(query);
      const matchesStatus = statusFilter === 'ALL' || o.status === statusFilter;
      return matchesSearch && matchesStatus;
    })
    .sort((a, b) => {
      let cmp = 0;
      if (sortField === 'date') cmp = new Date(a.createdAt).getTime() - new Date(b.createdAt).getTime();
      else if (sortField === 'status') cmp = (STATUS_ORDER[a.status] ?? 99) - (STATUS_ORDER[b.status] ?? 99);
      else if (sortField === 'total') cmp = a.totalAmount - b.totalAmount;
      return sortDir === 'asc' ? cmp : -cmp;
    });

  if (loading) return (
    <div className={styles.loading}>
      <div className={styles.spinner}></div>
      <p>Loading orders...</p>
    </div>
  );

  return (
    <div className={styles.container}>
      {/* Header */}
      <div className={styles.headerNav}>
        <div>
          <div className={styles.headerWithBack}>
            <h1 className={styles.heading}>Order Management</h1>
            <button className={styles.createBtn} onClick={() => setIsCreateModalOpen(true)}>Create Order</button>
            <Link href="/admin" className={styles.backButton}>← Dashboard</Link>
          </div>
          <p className={styles.subheading}>Manage and track all customer orders</p>
        </div>
        <div className={styles.orderStats}>
          <div className={styles.statItem}>
            <span className={styles.statLabel}>Total Orders</span>
            <span className={styles.statValue}>{totalOrders}</span>
          </div>
          <div className={styles.statItem}>
            <span className={styles.statLabel}>Showing</span>
            <span className={styles.statValue}>{displayed.length}</span>
          </div>
        </div>
      </div>

      {/* Controls */}
      {totalOrders > 0 && (
        <div className={styles.controls}>
          <div className={styles.filterGroup}>
            <label htmlFor="order-search" className={styles.filterLabel}>Search:</label>
            <input
              id="order-search"
              type="text"
              className={styles.filterInput}
              placeholder="Order #, customer, email"
              value={searchTerm}
              onChange={e => resetAndSetSearchTerm(e.target.value)}
            />
          </div>
          <div className={styles.filterGroup}>
            <label htmlFor="order-status-filter" className={styles.filterLabel}>Status:</label>
            <select
              id="order-status-filter"
              className={styles.filterSelect}
              value={statusFilter}
              onChange={e => resetAndSetStatusFilter(e.target.value)}
            >
              <option value="ALL">All Statuses</option>
              {ORDER_STATUS_OPTIONS.filter(s => s !== 'ALL').map(s => (
                <option key={s} value={s}>{s.charAt(0) + s.slice(1).toLowerCase()}</option>
              ))}
            </select>
          </div>
          <div className={styles.filterGroup}>
            <label htmlFor="order-page-size" className={styles.filterLabel}>Rows:</label>
            <select
              id="order-page-size"
              className={styles.filterSelect}
              value={pageSize}
              onChange={e => resetAndSetPageSize(Number(e.target.value))}
            >
              <option value={10}>10</option>
              <option value={25}>25</option>
              <option value={50}>50</option>
              <option value={100}>100</option>
            </select>
          </div>
        </div>
      )}

      {isEmptyResult ? (
        <div className={styles.emptyState}>
          <div className={styles.emptyIcon}>📦</div>
          <h2 className={styles.emptyTitle}>No Orders Yet</h2>
          <p className={styles.emptyMessage}>Orders will appear here once customers place them.</p>
        </div>
      ) : (
        <>
          <div className={styles.tableWrapper}>
            <table className={styles.orderTable}>
              <thead>
                <tr>
                  <th>Order #</th>
                  <th>Customer</th>
                  <th
                    className={styles.sortableHeader}
                  >
                    <button
                      type="button"
                      className={styles.sortButton}
                      onClick={() => handleSort('total')}
                      aria-label={`Sort by total amount ${sortField === 'total' && sortDir === 'asc' ? 'descending' : 'ascending'}`}
                    >
                      Total {sortIcon('total')}
                    </button>
                  </th>
                  <th
                    className={styles.sortableHeader}
                  >
                    <button
                      type="button"
                      className={styles.sortButton}
                      onClick={() => handleSort('date')}
                      aria-label={`Sort by date ${sortField === 'date' && sortDir === 'asc' ? 'descending' : 'ascending'}`}
                    >
                      Date {sortIcon('date')}
                    </button>
                  </th>
                  <th
                    className={styles.sortableHeader}
                  >
                    <button
                      type="button"
                      className={styles.sortButton}
                      onClick={() => handleSort('status')}
                      aria-label={`Sort by status ${sortField === 'status' && sortDir === 'asc' ? 'descending' : 'ascending'}`}
                    >
                      Status {sortIcon('status')}
                    </button>
                  </th>
                  <th>Change Status</th>
                  <th>Details</th>
                </tr>
              </thead>
              <tbody>
                {hasPageGap ? (
                  <tr>
                    <td className={styles.tableCell} colSpan={7}>
                      <div className={styles.noResults}>No matching orders on this page.</div>
                    </td>
                  </tr>
                ) : orders.map(order => (
                  <tr key={order.id} className={styles.tableRow}>
                    <td className={styles.tableCell}>
                      <span className={styles.orderNumber}>{order.orderNumber}</span>
                    </td>
                    <td className={styles.tableCell}>
                      <div className={styles.customerInfo}>
                        <span className={styles.customerName}>{order.customerName}</span>
                        <span className={styles.customerEmail}>{order.customerEmail}</span>
                      </div>
                    </td>
                    <td className={styles.tableCell}>
                      <span className={styles.amount}>${order.totalAmount.toFixed(2)}</span>
                    </td>
                    <td className={styles.tableCell}>
                      {new Date(order.createdAt).toLocaleDateString('en-GB', {
                        day: '2-digit', month: 'short', year: 'numeric'
                      })}
                    </td>
                    <td className={styles.tableCell}>
                      <span className={`${styles.statusBadge} ${styles[order.status.toLowerCase()]}`}>
                        {order.status}
                      </span>
                    </td>
                    <td className={styles.tableCell}>
                      <select
                        value={order.status}
                        onChange={e => updateStatus(order.id, e.target.value)}
                        className={styles.statusSelect}
                      >
                        <option value="PROCESSING">Processing</option>
                        <option value="PAID">Paid</option>
                        <option value="SHIPPED">Shipped</option>
                        <option value="DELIVERED">Delivered</option>
                        <option value="FAILED">Failed</option>
                        <option value="CANCELLED">Cancelled</option>
                        <option value="REFUNDED">Refunded</option>
                      </select>
                    </td>
                    <td className={styles.tableCell}>
                      <div className={styles.actionsBox}>
                        <button className={styles.viewBtn} onClick={() => openDetail(order)}>View</button>
                        <button className={styles.deleteBtn} onClick={() => deleteOrder(order.id)}>Delete</button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          <div className={styles.paginationBar}>
            <div className={styles.paginationInfo}>
              Showing {orders.length} of {totalOrders} orders
            </div>
            <div className={styles.paginationControls}>
              <button
                type="button"
                className={styles.paginationBtn}
                onClick={() => setPage(0)}
                disabled={page <= 0}
              >
                First
              </button>
              <button
                type="button"
                className={styles.paginationBtn}
                onClick={() => setPage(p => Math.max(0, p - 1))}
                disabled={page <= 0}
              >
                Prev
              </button>
              <span className={styles.paginationCurrent}>
                Page {Math.min(page + 1, totalPages)} of {totalPages}
              </span>
              <button
                type="button"
                className={styles.paginationBtn}
                onClick={() => setPage(p => Math.min(totalPages - 1, p + 1))}
                disabled={page >= totalPages - 1}
              >
                Next
              </button>
              <button
                type="button"
                className={styles.paginationBtn}
                onClick={() => setPage(Math.max(0, totalPages - 1))}
                disabled={page >= totalPages - 1}
              >
                Last
              </button>
            </div>
          </div>
        </>
      )}

      {/* Detail Modal */}
      {detailOrder && (
        <div className={styles.modalOverlay} onClick={() => setDetailOrder(null)}>
          <div className={styles.modal} onClick={e => e.stopPropagation()} role="dialog" aria-modal="true" aria-labelledby="order-detail-title">
            <div className={styles.modalHeader}>
              <div>
                <h2 id="order-detail-title" className={styles.modalTitle}>Order {detailOrder.orderNumber}</h2>
                <p className={styles.modalSubtitle}>Customer: {detailOrder.customerName} ({detailOrder.customerEmail})</p>
              </div>
              <div className={styles.modalHeaderRight}>
                <span className={`${styles.statusBadge} ${styles[detailOrder.status.toLowerCase()]}`}>
                  {detailOrder.status}
                </span>
                <button className={styles.modalClose} onClick={() => setDetailOrder(null)} aria-label="Close order details">✕</button>
              </div>
            </div>

            {detailLoading ? (
              <div className={styles.modalLoading}>
                <div className={styles.spinner}></div>
                <p>Loading order details...</p>
              </div>
            ) : (
              <div className={styles.modalBody}>
                {/* Meta row */}
                <div className={styles.modalMeta}>
                  <div className={styles.modalMetaItem}>
                    <span className={styles.modalMetaLabel}>Date</span>
                    <span className={styles.modalMetaValue}>
                      {new Date(detailOrder.createdAt).toLocaleDateString('en-GB', {
                        day: '2-digit', month: 'long', year: 'numeric'
                      })}
                    </span>
                  </div>
                  <div className={styles.modalMetaItem}>
                    <span className={styles.modalMetaLabel}>Order Total</span>
                    <span className={`${styles.modalMetaValue} ${styles.modalTotal}`}>
                      ${detailOrder.totalAmount.toFixed(2)}
                    </span>
                  </div>
                  <div className={styles.modalMetaItem}>
                    <span className={styles.modalMetaLabel}>Update Status</span>
                    <select
                      value={detailOrder.status}
                      onChange={e => updateStatus(detailOrder.id, e.target.value)}
                      className={styles.statusSelect}
                    >
                      <option value="PROCESSING">Processing</option>
                      <option value="PAID">Paid</option>
                      <option value="SHIPPED">Shipped</option>
                      <option value="DELIVERED">Delivered</option>
                      <option value="FAILED">Failed</option>
                      <option value="CANCELLED">Cancelled</option>
                      <option value="REFUNDED">Refunded</option>
                    </select>
                  </div>
                </div>

                <div className={styles.modalGrid}>
                  {/* Items */}
                  <div className={styles.modalSection}>
                    <h3 className={styles.modalSectionTitle}>🛍 Items</h3>
                    {detailOrder.items && detailOrder.items.length > 0 ? (
                      <>
                        <div className={styles.modalItemsList}>
                          {detailOrder.items.map(item => (
                            <div key={item.id} className={styles.modalItem}>
                              {item.imageUrl && (
                                <ProductImage src={item.imageUrl} alt={item.productName} className={styles.modalItemImg} width={56} height={56} style={{ objectFit: 'cover' }} />
                              )}
                              <div className={styles.modalItemInfo}>
                                <span className={styles.modalItemName}>{item.productName}</span>
                                <span className={styles.modalItemMeta}>{item.quantity} × ${item.unitPrice.toFixed(2)}</span>
                              </div>
                              <span className={styles.modalItemTotal}>${item.lineTotal.toFixed(2)}</span>
                            </div>
                          ))}
                        </div>
                        <div className={styles.modalTotals}>
                          <div className={styles.modalTotalRow}>
                            <span>Order Total</span>
                            <strong>${detailOrder.totalAmount.toFixed(2)}</strong>
                          </div>
                        </div>
                      </>
                    ) : (
                      <p className={styles.modalNoData}>No item details available.</p>
                    )}
                  </div>

                  {/* Shipping */}
                  {detailOrder.shippingAddress && (
                    <div className={styles.modalSection}>
                      <h3 className={styles.modalSectionTitle}>📦 Shipping Address</h3>
                      <address className={styles.modalAddress}>
                        <div>{detailOrder.shippingAddress.firstName} {detailOrder.shippingAddress.lastName}</div>
                        <div>{detailOrder.shippingAddress.addressLine1}</div>
                        {detailOrder.shippingAddress.addressLine2 && (
                          <div>{detailOrder.shippingAddress.addressLine2}</div>
                        )}
                        <div>
                          {detailOrder.shippingAddress.city}, {detailOrder.shippingAddress.state} {detailOrder.shippingAddress.postalCode}
                        </div>
                        <div>{detailOrder.shippingAddress.country}</div>
                        {detailOrder.shippingAddress.phone && (
                          <div>📞 {detailOrder.shippingAddress.phone}</div>
                        )}
                      </address>
                    </div>
                  )}
                </div>
              </div>
            )}
          </div>
        </div>
      )}

      {/* Create Order Modal */}
      {isCreateModalOpen && (
        <div className={styles.modalOverlay} onClick={() => setIsCreateModalOpen(false)}>
          <div className={`${styles.modal} ${styles.createModal}`} onClick={e => e.stopPropagation()} role="dialog" aria-modal="true" aria-labelledby="create-order-title">
            <div className={styles.modalHeader}>
              <h2 id="create-order-title" className={styles.modalTitle}>Create Custom Order</h2>
              <button className={styles.modalClose} onClick={() => setIsCreateModalOpen(false)} aria-label="Close create order form">✕</button>
            </div>
            <div className={styles.modalBody}>
              <div className={styles.formGroup}>
                <label htmlFor="create-customer-email">Customer Email *</label>
                <input id="create-customer-email" type="email" value={createCustomerEmail} onChange={e => setCreateCustomerEmail(e.target.value)} className={styles.inputField} />
              </div>
              <div className={styles.formGroup}>
                <label htmlFor="create-order-status">Initial Status</label>
                <select id="create-order-status" value={createStatus} onChange={e => setCreateStatus(e.target.value)} className={styles.inputField}>
                  <option value="PROCESSING">Processing</option>
                  <option value="PAID">Paid</option>
                  <option value="SHIPPED">Shipped</option>
                  <option value="DELIVERED">Delivered</option>
                </select>
              </div>

              <h3 className={styles.sectionTitle}>Shipping Address</h3>
              <div className={styles.addressGrid}>
                <input placeholder="First Name *" value={createShippingAddress.firstName} onChange={e => setCreateShippingAddress({ ...createShippingAddress, firstName: e.target.value })} className={styles.inputField} />
                <input placeholder="Last Name" value={createShippingAddress.lastName} onChange={e => setCreateShippingAddress({ ...createShippingAddress, lastName: e.target.value })} className={styles.inputField} />
                <input placeholder="Address Line 1 *" value={createShippingAddress.addressLine1} onChange={e => setCreateShippingAddress({ ...createShippingAddress, addressLine1: e.target.value })} className={styles.inputField} />
                <input placeholder="Address Line 2" value={createShippingAddress.addressLine2} onChange={e => setCreateShippingAddress({ ...createShippingAddress, addressLine2: e.target.value })} className={styles.inputField} />
                <input placeholder="City *" value={createShippingAddress.city} onChange={e => setCreateShippingAddress({ ...createShippingAddress, city: e.target.value })} className={styles.inputField} />
                <input placeholder="State" value={createShippingAddress.state} onChange={e => setCreateShippingAddress({ ...createShippingAddress, state: e.target.value })} className={styles.inputField} />
                <input placeholder="Postal Code" value={createShippingAddress.postalCode} onChange={e => setCreateShippingAddress({ ...createShippingAddress, postalCode: e.target.value })} className={styles.inputField} />
                <input placeholder="Country" value={createShippingAddress.country} onChange={e => setCreateShippingAddress({ ...createShippingAddress, country: e.target.value })} className={styles.inputField} />
                <input placeholder="Phone" value={createShippingAddress.phone} onChange={e => setCreateShippingAddress({ ...createShippingAddress, phone: e.target.value })} className={styles.inputField} />
              </div>

              <h3 className={styles.sectionTitle}>Order Items</h3>
              <div className={styles.addItemGroup}>
                <input type="number" placeholder="Product ID" value={createProductId} onChange={e => setCreateProductId(e.target.value)} className={styles.inputField} />
                <input type="number" placeholder="Qty" value={createQuantity} onChange={e => setCreateQuantity(e.target.value)} className={styles.inputField} />
                <button type="button" onClick={() => {
                  if (createProductId && createQuantity) {
                    setCreateItems([...createItems, { productId: parseInt(createProductId), quantity: parseInt(createQuantity) }]);
                    setCreateProductId('');
                    setCreateQuantity('1');
                  }
                }} className={styles.addItemBtn}>Add Item</button>
              </div>

              <ul className={styles.itemsList}>
                {createItems.map((item, idx) => (
                  <li key={idx}>
                    Product #{item.productId} — Qty: {item.quantity}
                    <button onClick={() => setCreateItems(createItems.filter((_, i) => i !== idx))} className={styles.removeBtn}>Remove</button>
                  </li>
                ))}
              </ul>

            </div>
            <div className={styles.modalFooter}>
              <button disabled={createSaving} onClick={handleCreateOrder} className={styles.submitBtn}>
                {createSaving ? "Saving..." : "Create Order"}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
