import { fetchWithRefresh } from "./fetchWithRefresh";

export async function hasPurchasedProduct(productId: number): Promise<boolean> {
  const response = await fetchWithRefresh(`/api/orders/has-purchased?productId=${productId}`, {
    method: "GET",
    credentials: "include",
  });
  if (!response.ok) {
    throw new Error("Failed to check purchase status");
  }
  const data = await response.json();
  return data.hasPurchased;
}
