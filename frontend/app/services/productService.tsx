import { Product, FilterOption, FetchProductDTO, Page, ProductSearchParams, ProductCategoryDTO } from "../types/types";
import { fetchWithRefresh } from "./fetchWithRefresh";

export async function fetchProductsData(): Promise<Product[] | null> {
    const response = await fetchWithRefresh(`/api/products`, {
        method: "GET",
    });
    if (!response.ok) {
        throw new Error("Fetching products failed!");
    }
    return response.json();
}

export async function fetchProductDataById(id: number): Promise<FetchProductDTO | null> {
    const response = await fetchWithRefresh(`/api/products/${id}`, {
        method: "GET",
    });
    if (response.status === 404) {
        return null;
    }
    if (!response.ok) {
        throw new Error("Fetching product failed!" + "Product ID: " + id);
    }
    const data = await response.json();
    return data as FetchProductDTO;
}

// Provide a default export for compatibility and named aliases for tests
export default fetchProductDataById;

// Alias that some tests expect
export const fetchProductById = fetchProductDataById;

// Simple related-products helper (backend may provide a dedicated endpoint)
export async function fetchRelatedProducts(id: number): Promise<FetchProductDTO[]> {
    const res = await fetchWithRefresh(`/api/products/${id}/related`, {
        method: 'GET',
    });
    if (!res.ok) throw new Error('Failed to fetch related products');
    return res.json();
}

/**
 * Fetches paginated products with search and filter support
 * Converts params to URLSearchParams for proper query string formatting
 */
export async function fetchProducts(params: ProductSearchParams): Promise<Page<FetchProductDTO>> {
    const query = new URLSearchParams();
    Object.entries(params).forEach(([key, value]) => {
        if (value === undefined || value === null || value === "") return;
        if (Array.isArray(value)) {
            value.forEach(v => {
                if (v) query.append(key, v);
            });
        } else {
            query.set(key, value);
        }
    });
    const res = await fetchWithRefresh(`/api/products/search?${query.toString()}`, {
        method: "GET",
    });
    if (!res.ok) {
        throw new Error("Failed to fetch products");
    }
    return res.json();
}

/**
 * Fetches available filter options based on current context
 * Passes current filters to enable faceted search (show only valid remaining options)
 * 
 * Why faceted search?
 * - Shows product counts next to each filter value
 * - Prevents dead-end filtering (no 0-result options)
 * - Updates dynamically based on current selections
 */
export async function fetchFilters(params: ProductSearchParams): Promise<FilterOption[]> {
    const query = new URLSearchParams();
    Object.entries(params).forEach(([key, value]) => {
        if (value === undefined || value === null || value === "") return;
        if (Array.isArray(value)) {
            value.forEach(v => {
                if (v) query.append(key, v);
            });
        } else {
            query.set(key, value);
        }
    });
    const res = await fetchWithRefresh(`/api/filters?${query.toString()}`, {
        method: "GET",
    });
    if (!res.ok) {
        throw new Error("Failed to fetch filters");
    }
    return res.json();
}

/**
 * Fetches all categories
 */
export async function fetchCategories(): Promise<ProductCategoryDTO[]> {
    const res = await fetchWithRefresh(`/api/categories`, {
        method: "GET",
    });
    if (!res.ok) {
        throw new Error("Failed to fetch categories");
    }
    return res.json();
}

/**
 * Fetches a category by its ID
 */
export async function fetchCategoryById(id: number): Promise<ProductCategoryDTO | null> {
    const res = await fetchWithRefresh(`/api/categories/${id}`, {
        method: "GET",
    });
    if (res.status === 404) {
        return null;
    }
    if (!res.ok) {
        throw new Error("Failed to fetch category");
    }
    return res.json();
}

/**
 * Fetches a category by its slug
 */
export async function fetchCategoryBySlug(slug: string): Promise<ProductCategoryDTO | null> {
    const res = await fetchWithRefresh(`/api/categories/slug/${encodeURIComponent(slug)}`, {
        method: "GET",
    });
    if (res.status === 404) {
        return null;
    }
    if (!res.ok) {
        throw new Error("Failed to fetch category");
    }
    return res.json();
}
