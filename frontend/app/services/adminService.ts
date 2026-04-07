import { fetchWithRefresh } from "./fetchWithRefresh";

export interface AdminReview {
  id: number;
  productId: number;
  productName: string;
  productSku: string;
  userId: number;
  userName: string;
  rating: number;
  comment: string;
  status: string;
  reportCount: number;
  createdAt: string;
  verifiedPurchase: boolean;
  anonymous: boolean;
}

export async function getPendingReviews(): Promise<PaginatedResponse<AdminReview>> {
  const response = await fetchWithRefresh(`/api/admin/reviews/pending`, {
    method: "GET",
  });
  if (!response.ok) {
    // Check for 2FA requirement (403 Forbidden)
    if (response.status === 403) {
      const errorData = await response.json().catch(() => ({}));
      if (errorData.action === 'setup_2fa' || errorData.error?.includes('2FA')) {
        throw new Error("2FA required - Admin users must enable two-factor authentication");
      }
    }
    throw new Error("Failed to fetch pending reviews");
  }
  return response.json();
}

export async function approveReview(id: number): Promise<void> {
  const response = await fetchWithRefresh(`/api/admin/reviews/${id}/approve`, {
    method: "POST",
  });
  if (!response.ok) {
    // Check for 2FA requirement (403 Forbidden)
    if (response.status === 403) {
      const errorData = await response.json().catch(() => ({}));
      if (errorData.action === 'setup_2fa' || errorData.error?.includes('2FA')) {
        throw new Error("2FA required - Admin users must enable two-factor authentication");
      }
    }
    throw new Error("Failed to approve review");
  }
}

export async function rejectReview(id: number, reason: string): Promise<void> {
  const response = await fetchWithRefresh(`/api/admin/reviews/${id}/reject`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ reason }),
  });
  if (!response.ok) {
    // Check for 2FA requirement (403 Forbidden)
    if (response.status === 403) {
      const errorData = await response.json().catch(() => ({}));
      if (errorData.action === 'setup_2fa' || errorData.error?.includes('2FA')) {
        throw new Error("2FA required - Admin users must enable two-factor authentication");
      }
    }
    throw new Error("Failed to reject review");
  }
}

export async function deleteReview(id: number): Promise<void> {
  const response = await fetchWithRefresh(`/api/admin/reviews/${id}`, {
    method: "DELETE",
  });
  if (!response.ok) {
    // Check for 2FA requirement (403 Forbidden)
    if (response.status === 403) {
      const errorData = await response.json().catch(() => ({}));
      if (errorData.action === 'setup_2fa' || errorData.error?.includes('2FA')) {
        throw new Error("2FA required - Admin users must enable two-factor authentication");
      }
    }
    throw new Error("Failed to delete review");
  }
}
/**
 * Admin Service - Handles all admin dashboard API operations
 */

export interface DashboardStats {
  totalOrders: number;
  totalRevenue: number;
  totalProducts: number;
  totalUsers: number;
  pendingOrders: number;
  lowStockProducts: number;
}

export interface SalesAnalytics {
  totalSales: number;
  orderCount: number;
  averageOrderValue: number;
  dailySales: { date: string; amount: number }[];
}

export interface TopProduct {
  productId: number;
  productName: string;
  totalSold: number;
  revenue: number;
}

export interface AdminOrder {
  id: number;
  customerEmail: string;
  status: string;
  total: number;
  createdAt: string;
  itemCount: number;
}

export interface PaginatedResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  page: number;
  size: number;
}

/**
 * Get dashboard overview statistics
 */
export async function getDashboardStats(): Promise<DashboardStats> {
  const response = await fetchWithRefresh(`/api/admin/dashboard`, {
    method: "GET",
  });
  if (!response.ok) {
    // Check for 2FA requirement (403 Forbidden)
    if (response.status === 403) {
      const errorData = await response.json().catch(() => ({}));
      if (errorData.action === 'setup_2fa' || errorData.error?.includes('2FA')) {
        throw new Error("2FA required - Admin users must enable two-factor authentication");
      }
    }
    throw new Error("Failed to fetch dashboard stats");
  }
  return response.json();
}

/**
 * Get sales analytics for a date range
 */
export async function getSalesAnalytics(days: number = 30): Promise<SalesAnalytics> {
  const response = await fetchWithRefresh(`/api/admin/analytics/sales?days=${days}`, {
    method: "GET",
  });
  if (!response.ok) {
    // Check for 2FA requirement (403 Forbidden)
    if (response.status === 403) {
      const errorData = await response.json().catch(() => ({}));
      if (errorData.action === 'setup_2fa' || errorData.error?.includes('2FA')) {
        throw new Error("2FA required - Admin users must enable two-factor authentication");
      }
    }
    throw new Error("Failed to fetch sales analytics");
  }
  return response.json();
}

/**
 * Get top selling products
 */
export async function getTopProducts(limit: number = 10): Promise<TopProduct[]> {
  const response = await fetchWithRefresh(`/api/admin/analytics/top-products?limit=${limit}`, {
    method: "GET",
  });
  if (!response.ok) {
    // Check for 2FA requirement (403 Forbidden)
    if (response.status === 403) {
      const errorData = await response.json().catch(() => ({}));
      if (errorData.action === 'setup_2fa' || errorData.error?.includes('2FA')) {
        throw new Error("2FA required - Admin users must enable two-factor authentication");
      }
    }
    throw new Error("Failed to fetch top products");
  }
  return response.json();
}

/**
 * Get all orders with pagination
 */
export async function getOrders(
  page: number = 0, 
  size: number = 20, 
  status?: string
): Promise<PaginatedResponse<AdminOrder>> {
  const params = new URLSearchParams({ 
    page: page.toString(), 
    size: size.toString() 
  });
  if (status) {
    params.set("status", status);
  }
  const response = await fetchWithRefresh(`/api/admin/orders?${params}`, {
    method: "GET",
  });
  if (!response.ok) {
    // Check for 2FA requirement (403 Forbidden)
    if (response.status === 403) {
      const errorData = await response.json().catch(() => ({}));
      if (errorData.action === 'setup_2fa' || errorData.error?.includes('2FA')) {
        throw new Error("2FA required - Admin users must enable two-factor authentication");
      }
    }
    throw new Error("Failed to fetch orders");
  }
  return response.json();
}

/**
 * Update order status
 */
export async function updateOrderStatus(orderId: number, status: string): Promise<AdminOrder> {
  const response = await fetchWithRefresh(`/api/admin/orders/${orderId}/status`, {
    method: "PUT",
    headers: {
      "Content-Type": "application/json",
    },
    body: JSON.stringify({ status }),
  });
  if (!response.ok) {
    // Check for 2FA requirement (403 Forbidden)
    if (response.status === 403) {
      const errorData = await response.json().catch(() => ({}));
      if (errorData.action === 'setup_2fa' || errorData.error?.includes('2FA')) {
        throw new Error("2FA required - Admin users must enable two-factor authentication");
      }
    }
    throw new Error("Failed to update order status");
  }
  return response.json();
}
