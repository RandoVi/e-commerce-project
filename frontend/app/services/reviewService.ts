// Review Service - Handles fetching and creating reviews
import { Review, CreateReviewRequest } from '../types/review';
import { FetchProductDTO } from '../types/types';
import { fetchWithRefresh } from "./fetchWithRefresh";

export async function fetchReviews(productId: number, page = 0, size = 10): Promise<Review[]> {
  const response = await fetchWithRefresh(`/api/reviews?productId=${productId}&page=${page}&size=${size}`, {
    method: 'GET',
  });
  if (!response.ok) throw new Error('Failed to fetch reviews');
  const data = await response.json();
  return data.content || [];
}

export async function createReview(request: CreateReviewRequest): Promise<Review> {
  const response = await fetchWithRefresh(`/api/reviews`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    body: JSON.stringify(request),
  });
  if (!response.ok) throw new Error(await response.text() || 'Failed to submit review');
  return await response.json();
}

export async function reportReview(reviewId: number, reason: string): Promise<void> {
  const response = await fetchWithRefresh(`/api/reviews/${reviewId}/report`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    body: JSON.stringify({ reason }),
  });
  if (!response.ok) {
    throw new Error(await response.text() || 'Failed to report review');
  }
}

/**
 * Check if user has already reviewed a product
 * @returns true if reviewed, false if eligible but not reviewed, null if not eligible
 */
export async function checkHasReviewed(productId: number): Promise<boolean | null> {
  try {
    const response = await fetchWithRefresh(`/api/reviews/has-reviewed?productId=${productId}`, {
      method: 'GET',
    });
    if (response.status === 403) return null; // not eligible to review
    if (!response.ok) {
      console.error('Failed to check review status:', response.statusText);
      return false; // assume not reviewed on error
    }
    return await response.json();
  } catch (error) {
    console.error('Error checking review status:', error);
    return false; // assume not reviewed on error
  }
}
