"use client";
import styles from './page.module.css';
import shopStyles from '../../../styles/shop.module.css';

import { fetchWithRefresh } from '../../services/fetchWithRefresh';
import { fetchProducts, fetchFilters } from '../../services/productService';
import { FetchProductDTO, FilterOption, Page } from '../../types/types';
import ProductsGrid from '../../components/shop/ProductsGrid/ProductsGrid';
import FilterSidebar from '../../components/shop/FilterSideBar/FilterSideBar';

import { Suspense } from 'react';
import { useSearchParams, useRouter } from 'next/navigation';
import { useState, useEffect, useRef } from 'react';
import Link from 'next/link';
import { ShopPageSkeleton } from '../../components/SkeletonLoader/SkeletonLoader';

type SearchSuggestion = {
  id: number;
  name: string;
  brand?: string;
  matchType?: 'product' | 'brand' | 'category' | 'type';
  types?: string[];
};

function toBackendSort(sortBy: string) {
  if (sortBy === 'price-asc') return 'price,asc';
  if (sortBy === 'price-desc') return 'price,desc';
  if (sortBy === 'name-asc') return 'name,asc';
  if (sortBy === 'name-desc') return 'name,desc';
  if (sortBy === 'newest') return 'createdAt,desc';
  if (sortBy === 'rating') return 'rating,desc';
  return undefined;
}

function SearchResults() {
  const searchParams = useSearchParams();
  const searchParamsString = searchParams.toString();
  const router = useRouter();
  const query = searchParams.get('q') || '';
  const sortBy = searchParams.get('sort') || 'featured';
  const parsedPage = Number(searchParams.get('page') || '0');
  const page = Number.isFinite(parsedPage) && parsedPage >= 0 ? parsedPage : 0;

  const [products, setProducts] = useState<Page<FetchProductDTO> | null>(null);
  const [filters, setFilters] = useState<FilterOption[]>([]);
  const [loading, setLoading] = useState(true);
  const [didYouMean, setDidYouMean] = useState<string | null>(null);
  const [continuations, setContinuations] = useState<string[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [viewMode, setViewMode] = useState<'grid' | 'list'>('grid');
  const requestIdRef = useRef(0);

  function updateParams(next: { page?: number; sort?: string }) {
    const params = new URLSearchParams(searchParams.toString());
    if (next.page === undefined || next.page <= 0) {
      params.delete('page');
    } else {
      params.set('page', String(next.page));
    }

    if (!next.sort || next.sort === 'featured') {
      params.delete('sort');
    } else {
      params.set('sort', next.sort);
    }

    router.push(`/search?${params.toString()}`);
  }

  const collectSearchParams = (excludedKeys: string[]) => {
    const excluded = new Set(excludedKeys);
    const params: Record<string, string | string[]> = {};

    searchParams.forEach((value, key) => {
      if (excluded.has(key)) return;
      if (!value) return;

      if (params[key]) {
        if (Array.isArray(params[key])) {
          (params[key] as string[]).push(value);
        } else {
          params[key] = [params[key] as string, value];
        }
      } else {
        params[key] = value;
      }
    });

    return params;
  };

  const normalizeFilterParams = (params: Record<string, string | string[]>) => {
    const normalized: Record<string, string | string[]> = {};

    Object.entries(params).forEach(([key, value]) => {
      if (key === 'price') {
        normalized.maxPrice = value;
        return;
      }

      normalized[key] = value;
    });

    return normalized;
  };

  const buildProductParams = () => {
    const apiParams = normalizeFilterParams({
      query,
      page: String(page),
      ...collectSearchParams(['q', 'sort', 'page']),
    });
    const backendSort = toBackendSort(sortBy);
    if (backendSort) {
      apiParams.sort = backendSort;
    }

    return apiParams;
  };

  const buildFilterParams = () => {
    const params = normalizeFilterParams(collectSearchParams(['q', 'sort', 'page']));

    // Keep query context for faceted search counts on search results.
    params.query = query;
    return params;
  };

  useEffect(() => {
    const fetchResults = async () => {
      if (!query.trim()) {
        setProducts(null);
        setDidYouMean(null);
        setContinuations([]);
        setError(null);
        setLoading(false);
        return;
      }

      setLoading(true);
      const requestId = ++requestIdRef.current;
      try {
        setError(null);

        const apiParams = buildProductParams();
        const filterParams = buildFilterParams();

        const [data, filterData] = await Promise.all([
          fetchProducts(apiParams),
          fetchFilters(filterParams).catch(() => []),
        ]);

        if (requestId !== requestIdRef.current) {
          return;
        }

        setProducts(data);
        setFilters(filterData);

        if (data.content.length === 0) {
          const suggestRes = await fetchWithRefresh(`/api/products/suggest?query=${encodeURIComponent(query)}`, {
            method: 'GET',
          });

          if (suggestRes.ok) {
            const suggestionData: SearchSuggestion[] = await suggestRes.json();
            if (requestId !== requestIdRef.current) {
              return;
            }
            const normalizedQuery = query.toLowerCase().trim();

            const suggestedTerms = suggestionData
              .flatMap((suggestion) => {
                if (suggestion.matchType === 'brand' && suggestion.brand) return [suggestion.brand];
                if (suggestion.matchType === 'type' && suggestion.types?.length) return [suggestion.types[0]];
                return [suggestion.name];
              })
              .map((value) => value.trim())
              .filter((value) => value && value.toLowerCase() !== normalizedQuery)
              .filter((value, index, arr) => arr.findIndex((item) => item.toLowerCase() === value.toLowerCase()) === index);

            setDidYouMean(suggestedTerms[0] ?? null);
            setContinuations(suggestedTerms.slice(1, 5));
          } else {
            setDidYouMean(null);
            setContinuations([]);
          }
        } else {
          setDidYouMean(null);
          setContinuations([]);
        }
      } catch (error) {
        console.error('Search failed:', error);
        if (requestId !== requestIdRef.current) {
          return;
        }
        setError('Search failed. Please try again.');
        setFilters([]);
      } finally {
        if (requestId === requestIdRef.current) {
          setLoading(false);
        }
      }
    };

    fetchResults();
  }, [query, page, sortBy, searchParamsString]);

  if (loading) {
    return <ShopPageSkeleton />;
  }

  if (!query.trim()) {
    return (
      <div className={shopStyles['main-content']}>
        <div className={shopStyles.productsArea}>
          <h1 className={shopStyles.pageTitle}>Search</h1>
          <div className={shopStyles.noProducts}>
            <p>Start by entering a search term in the top search bar.</p>
            <Link href="/shop" className={shopStyles.paginationBtn}>Browse all products</Link>
          </div>
        </div>
      </div>
    );
  }

  const productCount = products?.content.length || 0;
  const totalElements = products?.totalElements ?? productCount;
  const pageSize = products?.size || 12;
  const currentPage = products?.page ?? 0;
  const totalPages = products?.totalPages || 0;
  const startItem = productCount > 0 ? currentPage * pageSize + 1 : 0;
  const endItem = totalElements > 0
    ? Math.min((currentPage + 1) * pageSize, totalElements)
    : productCount;

  const hasNoResults = !error && products && products.content.length === 0;

  const handleSortChange = (e: React.ChangeEvent<HTMLSelectElement>) => {
    updateParams({ sort: e.target.value, page: 0 });
  };

  const handlePageChange = (nextPage: number) => {
    updateParams({ sort: sortBy, page: nextPage });
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const runSuggestedSearch = (value: string) => {
    router.push(`/search?q=${encodeURIComponent(value)}`);
  }

  const appliedFilters: { [key: string]: string | string[] } = {};
  for (const key of searchParams.keys()) {
    if (key === 'q' || key === 'sort' || key === 'page') continue;
    const vals = searchParams.getAll(key);
    if (vals.length > 0) {
      appliedFilters[key] = vals.length > 1 ? vals : vals[0];
    }
  }

  return (
    <div className={shopStyles["main-content"]}>
      <aside className={shopStyles.sidebar}>
        <div className={shopStyles.sidebarSticky}>
          <FilterSidebar
            filters={filters}
            appliedFilters={appliedFilters}
            categories={[]}
          />
        </div>
      </aside>
      <div className={shopStyles.productsArea}>
        <h1 className={shopStyles.pageTitle}>Search Results</h1>

        <div className={shopStyles.searchInfo}>
          Showing results for: <strong>&quot;{query}&quot;</strong>
        </div>

        {didYouMean && (
          <h2 className={styles.didYouMean}>
            Did you mean{' '}
            <button type="button" className={styles.inlineButton} onClick={() => runSuggestedSearch(didYouMean)}>
              {didYouMean}
            </button>
            ?
          </h2>
        )}

        {products && (
          <div className={shopStyles.toolbar}>
            <div className={shopStyles.toolbarLeft}>
              <span className={shopStyles.resultsCount}>
                {productCount > 0 ? (
                  <>Showing <strong>{startItem}–{endItem}</strong>{totalElements > productCount && <> of <strong>{totalElements}</strong></>} results</>
                ) : (
                  'No matching products found'
                )}
              </span>
            </div>

            <div className={shopStyles.toolbarRight}>
              <div className={shopStyles.viewToggle}>
                <button
                  className={viewMode === 'grid' ? `${shopStyles.viewButton} ${shopStyles.active}` : shopStyles.viewButton}
                  aria-label="Grid view"
                  onClick={() => setViewMode('grid')}
                  type="button"
                >
                  <svg width="20" height="20" viewBox="0 0 20 20" fill="none"><rect x="2" y="2" width="6" height="6" rx="1" fill="currentColor" /><rect x="12" y="2" width="6" height="6" rx="1" fill="currentColor" /><rect x="2" y="12" width="6" height="6" rx="1" fill="currentColor" /><rect x="12" y="12" width="6" height="6" rx="1" fill="currentColor" /></svg>
                </button>
                <button
                  className={viewMode === 'list' ? `${shopStyles.viewButton} ${shopStyles.active}` : shopStyles.viewButton}
                  aria-label="List view"
                  onClick={() => setViewMode('list')}
                  type="button"
                >
                  <svg width="20" height="20" viewBox="0 0 20 20" fill="none"><rect x="2" y="4" width="16" height="3" rx="1" fill="currentColor" /><rect x="2" y="9" width="16" height="3" rx="1" fill="currentColor" /><rect x="2" y="14" width="16" height="3" rx="1" fill="currentColor" /></svg>
                </button>
              </div>

              <div className={shopStyles.sortWrapper}>
                <label htmlFor="search-sort-select" className={shopStyles.sortLabel}>Sort by:</label>
                <select
                  id="search-sort-select"
                  className={shopStyles.sortSelect}
                  value={sortBy}
                  onChange={handleSortChange}
                >
                  <option value="featured">Featured</option>
                  <option value="price-asc">Price: Low to High</option>
                  <option value="price-desc">Price: High to Low</option>
                  <option value="name-asc">Name: A to Z</option>
                  <option value="name-desc">Name: Z to A</option>
                  <option value="newest">Newest First</option>
                  <option value="rating">Rating: High to Low</option>
                </select>
              </div>
            </div>
          </div>
        )}

        {error && (
          <div className={shopStyles.errorState}>
            <p>{error}</p>
          </div>
        )}

        {products && products.content.length > 0 && (
          <ProductsGrid
            products={products.content}
            viewMode={viewMode}
            singleItemCentered={products.content.length === 1}
          />
        )}

        {hasNoResults && (
          <div className={shopStyles.noProducts}>
            <p>No results found for &quot;{query}&quot;.</p>
            {continuations.length > 0 && (
              <div className={styles.suggestionWrap}>
                <h3 className={styles.suggestionTitle}>Try one of these searches:</h3>
                <div className={styles.suggestionList}>
                  {continuations.map((term) => (
                    <button key={term} type="button" className={styles.suggestionChip} onClick={() => runSuggestedSearch(term)}>
                      {term}
                    </button>
                  ))}
                </div>
              </div>
            )}
            <Link href="/shop" className={shopStyles.paginationBtn}>Browse all products</Link>
          </div>
        )}

        {products && totalPages > 1 && (
          <div className={shopStyles.pagination}>
            <button
              disabled={currentPage === 0}
              onClick={() => handlePageChange(currentPage - 1)}
              className={shopStyles.paginationBtn}
            >
              Previous
            </button>
            <span className={styles.pageInfo}>Page {currentPage + 1} of {totalPages}</span>
            <button
              disabled={currentPage >= totalPages - 1}
              onClick={() => handlePageChange(currentPage + 1)}
              className={shopStyles.paginationBtn}
            >
              Next
            </button>
          </div>
        )}
      </div>
    </div>
  );
}

export default function SearchPage() {
  return (
    <Suspense fallback={<div>Loading search...</div>}>
      <SearchResults />
    </Suspense>
  );
}
