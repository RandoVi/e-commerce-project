// orderService.ts
import { fetchWithRefresh } from './fetchWithRefresh';

export async function fetchOrderByNumber(orderNumber: string) {
  const res = await fetchWithRefresh(`/api/orders/number/${orderNumber}`);
  if (!res.ok) throw new Error('Failed to fetch order');
  return await res.json();
}