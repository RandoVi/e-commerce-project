// orderService.ts
import { fetchWithRefresh } from './fetchWithRefresh';

export async function fetchOrderByNumber(orderNumber: string) {
  const res = await fetchWithRefresh(`/api/orders/number/${orderNumber}`);
  if (!res.ok) throw new Error('Failed to fetch order');
  return await res.json();
}

// Initiate checkout - minimal wrapper used by frontend tests/mocks
export async function initiateCheckout(payload: any) {
  const res = await fetchWithRefresh('/api/checkout', {
    method: 'POST',
    body: JSON.stringify(payload),
    headers: { 'Content-Type': 'application/json' }
  });
  if (!res.ok) throw new Error('Failed to initiate checkout');
  return res.json();
}

// Confirm payment placeholder
export async function confirmPayment(paymentIntentId: string, data?: any) {
  const res = await fetchWithRefresh(`/api/payments/confirm/${paymentIntentId}`, {
    method: 'POST',
    body: JSON.stringify(data || {}),
    headers: { 'Content-Type': 'application/json' }
  });
  if (!res.ok) throw new Error('Failed to confirm payment');
  return res.json();
}