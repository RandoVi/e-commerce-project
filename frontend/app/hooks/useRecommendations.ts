import { useState, useCallback, useEffect } from 'react';
import { fetchWithRefresh } from '../services/fetchWithRefresh';

/**
 * Product Recommendation Type
 */
export interface RecommendedProduct {
  id: number;
  name: string;
  price: number;
  imageUrl: string;
  rating: number;
  reason: string;
  brand?: string;
  reviewCount?: number;
}

/**
 * useRecommendations
 * 
 * Custom hook for fetching product recommendations.
 * Supports multiple recommendation types:
 * - CART: Based on items in shopping cart
 * - PRODUCT: Similar products in same category
 * - HISTORY: Based on user purchase history
 * - TRENDING: Highest-rated products
 * 
 * @param backendUrl Base URL for API calls
 * @returns Hook object with methods and state
 */
export const useRecommendations = () => {
  const [recommendations, setRecommendations] = useState<RecommendedProduct[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  /**
   * Fetch recommendations based on cart contents
   */
  const getCartRecommendations = useCallback(
    async (cartProductIds: number[], limit: number = 5) => {
      setLoading(true);
      setError(null);
      
      try {
        const response = await fetchWithRefresh(`/api/recommendations/cart`, {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json',
          },
          body: JSON.stringify({
            cartProductIds,
            limit,
            type: 'CART',
          }),
        });

        if (!response.ok) {
          throw new Error(`Failed to fetch cart recommendations: ${response.status}`);
        }

        const data = await response.json();
        setRecommendations(data);
        return data;
      } catch (err) {
        const errorMessage = err instanceof Error ? err.message : 'Unknown error';
        setError(errorMessage);
        console.error('Error fetching cart recommendations:', err);
        return [];
      } finally {
        setLoading(false);
      }
    },
    []
  );

  /**
   * Fetch recommendations for a specific product
   */
  const getProductRecommendations = useCallback(
    async (productId: number, limit: number = 5) => {
      setLoading(true);
      setError(null);
      
      try {
        const response = await fetchWithRefresh(
          `/api/recommendations/product/${productId}?limit=${limit}`
        );

        if (!response.ok) {
          throw new Error(`Failed to fetch product recommendations: ${response.status}`);
        }

        const data = await response.json();
        setRecommendations(data);
        return data;
      } catch (err) {
        const errorMessage = err instanceof Error ? err.message : 'Unknown error';
        setError(errorMessage);
        console.error('Error fetching product recommendations:', err);
        return [];
      } finally {
        setLoading(false);
      }
    },
    []
  );

  /**
   * Fetch recommendations based on user purchase history
   */
  const getUserHistoryRecommendations = useCallback(
    async (userId: number, limit: number = 5) => {
      setLoading(true);
      setError(null);
      
      try {
        const response = await fetchWithRefresh(
          `/api/recommendations/user/${userId}?limit=${limit}`
        );

        if (!response.ok) {
          throw new Error(`Failed to fetch user history recommendations: ${response.status}`);
        }

        const data = await response.json();
        setRecommendations(data);
        return data;
      } catch (err) {
        const errorMessage = err instanceof Error ? err.message : 'Unknown error';
        setError(errorMessage);
        console.error('Error fetching user history recommendations:', err);
        return [];
      } finally {
        setLoading(false);
      }
    },
    []
  );

  /**
   * Fetch trending products
   */
  const getTrendingRecommendations = useCallback(
    async (limit: number = 5) => {
      setLoading(true);
      setError(null);
      
      try {
        const response = await fetchWithRefresh(
          `/api/recommendations/trending?limit=${limit}`
        );

        if (!response.ok) {
          throw new Error(`Failed to fetch trending recommendations: ${response.status}`);
        }

        const data = await response.json();
        setRecommendations(data);
        return data;
      } catch (err) {
        const errorMessage = err instanceof Error ? err.message : 'Unknown error';
        setError(errorMessage);
        console.error('Error fetching trending recommendations:', err);
        return [];
      } finally {
        setLoading(false);
      }
    },
    []
  );

  return {
    recommendations,
    loading,
    error,
    getCartRecommendations,
    getProductRecommendations,
    getUserHistoryRecommendations,
    getTrendingRecommendations,
  };
};
