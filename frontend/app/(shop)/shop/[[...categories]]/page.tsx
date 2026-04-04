"use client"

import { useEffect, useState, useCallback, useRef } from "react";
import { useSearchParams, useRouter, usePathname } from "next/navigation";

import styles from "../../../../styles/shop.module.css"
import { Page, FetchProductDTO, FilterOption } from "../../../types/types";
import Breadcrumbs from "../../../components/shop/Breadcrumbs/Breadcrumbs";
import FilterSidebar from "../../../components/shop/FilterSideBar/FilterSideBar";
import ProductsGrid from "../../../components/shop/ProductsGrid/ProductsGrid";
import { fetchFilters, fetchProducts, fetchCategoryById, fetchCategoryBySlug } from "../../../services/productService";
import { ShopPageSkeleton } from "../../../components/SkeletonLoader/SkeletonLoader";
import { ViewModeProvider, useViewMode } from "../../../components/shop/ViewModeContext";

export default function ShopPage({ params }: { params: Promise<{ categories?: string[] }> }) {
  return (
    <ViewModeProvider>
      <ShopPageInner params={params} />
    </ViewModeProvider>
  );
}

function ShopPageInner({ params }: { params: Promise<{ categories?: string[] }> | { categories?: string[] } }) {
  const [resolvedParams, setResolvedParams] = useState<{ categories?: string[] } | null>(null);
  useEffect(() => {
    let mounted = true;
    if (params && typeof (params as any).then === 'function') {
      (params as Promise<{ categories?: string[] }>).then(p => { if (mounted) setResolvedParams(p); }).catch(() => { if (mounted) setResolvedParams(null); });
    } else {
      setResolvedParams(params as { categories?: string[] });
    }
    return () => { mounted = false };
  }, [params]);

  const categories = resolvedParams?.categories ?? [];

  const [products, setProducts] = useState<Page<FetchProductDTO>>();
  const [filters, setFilters] = useState<FilterOption[]>([]);
  const [loading, setLoading] = useState(true);
  const [categoryId, setCategoryId] = useState<number | null>(null);
  const [categoryResolved, setCategoryResolved] = useState(false);
  const { viewMode, setViewMode } = useViewMode();
  const requestIdRef = useRef(0);

  const searchParams = useSearchParams();
  const searchParamsString = searchParams.toString();
  const router = useRouter();
  const pathname = usePathname();

  const searchQuery = searchParams.get("search") || "";
  const sortBy = searchParams.get("sort") || "featured";
  const categoryParam = categories[0] ?? "";

  const buildApiParamsFromSearch = useCallback((baseParams: Record<string, string | string[]>) => {
    const normalized: Record<string, string | string[]> = { ...baseParams };

    searchParams.forEach((value, key) => {
      if (key === "search" || key === "sort") return;
      if (!value) return;

      if (key === "price") {
        normalized.maxPrice = value;
        return;
      }

      if (normalized[key]) {
        if (Array.isArray(normalized[key])) {
          (normalized[key] as string[]).push(value);
        } else {
          normalized[key] = [normalized[key] as string, value];
        }
      } else {
        normalized[key] = value;
      }
    });

    return normalized;
  }, [searchParamsString]);



  // Resolve category parameter (ID or slug) to category ID
  useEffect(() => {
    let cancelled = false;

    async function resolveCategoryId() {
      if (!resolvedParams) {
        return;
      }

      setCategoryResolved(false);

      if (!categoryParam) {
        setCategoryId(null);
        setCategoryResolved(true);
        return;
      }

      try {
        let category = null;

        // Check if categoryParam is numeric (ID) or string (slug)
        if (/^\d+$/.test(categoryParam)) {
          // It's a numeric ID
          category = await fetchCategoryById(Number(categoryParam));
        } else {
          // It's a slug
          category = await fetchCategoryBySlug(categoryParam);
        }

        if (!cancelled) {
          setCategoryId(category?.id ?? null);
          setCategoryResolved(true);
        }
      } catch (error) {
        console.error("Failed to fetch category:", error);
        if (!cancelled) {
          setCategoryId(null);
          setCategoryResolved(true);
        }
      }
    }

    resolveCategoryId();

    return () => { cancelled = true; };
  }, [categoryParam, resolvedParams]);

  // Fetch products when category or search params change
  const loadProducts = useCallback(async () => {
    if (!resolvedParams) {
      return;
    }

    const requestId = ++requestIdRef.current;
    setLoading(true);

    const apiParams: Record<string, string | string[]> = {};

    if (searchQuery) {
      apiParams.query = searchQuery;
    }

    if (categoryId) {
      apiParams.categoryId = categoryId.toString();
    }

    // Include sort parameter - convert frontend format to backend format
    // Frontend uses "price-asc", backend expects "price,asc"
    const currentSort = searchParams.get("sort");
    if (currentSort && currentSort !== "featured") {
      let backendSort = currentSort;
      if (currentSort === "price-asc") {
        backendSort = "price,asc";
      } else if (currentSort === "price-desc") {
        backendSort = "price,desc";
      } else if (currentSort === "name-asc") {
        backendSort = "name,asc";
      } else if (currentSort === "name-desc") {
        backendSort = "name,desc";
      } else if (currentSort === "newest") {
        backendSort = "createdAt,desc";
      } else if (currentSort === "rating") {
        backendSort = "rating,desc";
      }
      apiParams.sort = backendSort;
    }

    const normalizedParams = buildApiParamsFromSearch(apiParams);

    console.log("Fetching products with params:", normalizedParams);

    try {
      const [productsData, filtersData] = await Promise.all([
        fetchProducts(normalizedParams),
        fetchFilters(normalizedParams).catch(() => [])
      ]);

      if (requestId !== requestIdRef.current) {
        return;
      }

      setProducts(productsData);
      setFilters(filtersData);
    } catch (error) {
      console.error("Failed to fetch products:", error);
      if (requestId !== requestIdRef.current) {
        return;
      }
      setProducts(undefined);
    } finally {
      if (requestId === requestIdRef.current) {
        setLoading(false);
      }
    }
  }, [categoryId, searchQuery, searchParamsString, resolvedParams, buildApiParamsFromSearch]);

  // Fetch products immediately when category is resolved or params change
  // Only fetch when categoryResolved is true to ensure categoryId is available if needed
  useEffect(() => {
    if (categoryResolved) {
      loadProducts();
    }
  }, [loadProducts, categoryResolved]);

  if (!resolvedParams) {
    return <ShopPageSkeleton />;
  }

  // Build appliedFilters preserving repeated params as arrays
  const appliedFilters: { [key: string]: string | string[] } = {};
  for (const key of searchParams.keys()) {
    const vals = searchParams.getAll(key);
    appliedFilters[key] = vals.length > 1 ? vals : vals[0];
  }

  // Handle sort change
  const handleSortChange = (e: React.ChangeEvent<HTMLSelectElement>) => {
    const newSort = e.target.value;
    const params = new URLSearchParams(searchParams.toString());
    if (newSort === "featured") {
      params.delete("sort");
    } else {
      params.set("sort", newSort);
    }
    router.push(`${pathname}?${params.toString()}`);
  };

  // Handle page change
  const handlePageChange = (newPage: number) => {
    const params = new URLSearchParams(searchParams.toString());
    if (newPage === 0) {
      params.delete("page");
    } else {
      params.set("page", newPage.toString());
    }
    router.push(`${pathname}?${params.toString()}`);
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  // Calculate display range for pagination info
  const pageSize = products?.size || 12;
  const currentPage = products?.page ?? 0;
  const productCount = products?.content?.length || 0;
  const totalElements = products?.totalElements ?? productCount;
  const startItem = productCount > 0 ? currentPage * pageSize + 1 : 0;
  const endItem = totalElements > 0
    ? Math.min((currentPage + 1) * pageSize, totalElements)
    : productCount;

  // Pagination helpers
  const totalPages = products?.totalPages || 0;
  const isFirstPage = products?.first ?? (currentPage === 0);
  const isLastPage = products?.last ?? (currentPage >= totalPages - 1);

  // Generate page numbers to display
  const getPageNumbers = () => {
    if (totalPages <= 7) {
      return Array.from({ length: totalPages }, (_, i) => i);
    }

    const pages: (number | string)[] = [];
    const current = currentPage;

    // Always show first page
    pages.push(0);

    if (current > 3) {
      pages.push('...');
    }

    // Show pages around current
    for (let i = Math.max(1, current - 1); i <= Math.min(totalPages - 2, current + 1); i++) {
      if (!pages.includes(i)) {
        pages.push(i);
      }
    }

    if (current < totalPages - 4) {
      pages.push('...');
    }

    // Always show last page
    if (totalPages > 1) {
      pages.push(totalPages - 1);
    }

    return pages;
  };

  return (
    <div className={styles["main-content"]}>
      {loading ? (
        <ShopPageSkeleton />
      ) : (
        <>
          <aside className={styles.sidebar}>
            <div className={styles.sidebarSticky}>
              <FilterSidebar
                filters={filters}
                appliedFilters={appliedFilters}
                categories={categories}
              />
            </div>
          </aside>

          <div className={styles.productsArea}>
            <h1 className={styles.pageTitle}>{categories[0] ?? 'Shop'}</h1>
            <Breadcrumbs categories={categories} />
            <div className={styles.shopHeader}>
              {searchQuery && (
                <div className={styles.searchInfo}>
                  Showing results for: <strong>&quot;{searchQuery}&quot;</strong>
                </div>
              )}

              {products && (
                <div className={styles.toolbar}>
                  <div className={styles.toolbarLeft}>
                    <span className={styles.resultsCount}>
                      {productCount > 0 ? (
                        <>Showing <strong>{startItem}–{endItem}</strong>{totalElements > productCount && <> of <strong>{totalElements}</strong></>} products</>
                      ) : (
                        'No products found'
                      )}
                    </span>
                  </div>
                  <div className={styles.toolbarRight}>
                    <div className={styles.viewToggle}>
                      <button
                        className={viewMode === 'grid' ? `${styles.viewButton} ${styles.active}` : styles.viewButton}
                        aria-label="Grid view"
                        onClick={() => setViewMode('grid')}
                        type="button"
                      >
                        <svg width="20" height="20" viewBox="0 0 20 20" fill="none"><rect x="2" y="2" width="6" height="6" rx="1" fill="currentColor" /><rect x="12" y="2" width="6" height="6" rx="1" fill="currentColor" /><rect x="2" y="12" width="6" height="6" rx="1" fill="currentColor" /><rect x="12" y="12" width="6" height="6" rx="1" fill="currentColor" /></svg>
                      </button>
                      <button
                        className={viewMode === 'list' ? `${styles.viewButton} ${styles.active}` : styles.viewButton}
                        aria-label="List view"
                        onClick={() => setViewMode('list')}
                        type="button"
                      >
                        <svg width="20" height="20" viewBox="0 0 20 20" fill="none"><rect x="2" y="4" width="16" height="3" rx="1" fill="currentColor" /><rect x="2" y="9" width="16" height="3" rx="1" fill="currentColor" /><rect x="2" y="14" width="16" height="3" rx="1" fill="currentColor" /></svg>
                      </button>
                    </div>
                    <div className={styles.sortWrapper}>
                      <label htmlFor="sort-select" className={styles.sortLabel}>Sort by:</label>
                      <select
                        id="sort-select"
                        className={styles.sortSelect}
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
            </div>

            {products && products.content.length > 0 && (
              <ProductsGrid products={products.content} viewMode={viewMode} />
            )}

            {/* Pagination Controls */}
            {products && totalPages > 1 && (
              <div className={styles.pagination}>
                <button
                  className={styles.paginationBtn}
                  onClick={() => handlePageChange(currentPage - 1)}
                  disabled={isFirstPage}
                  aria-label="Previous page"
                >
                  ← Previous
                </button>

                <div className={styles.pageNumbers}>
                  {getPageNumbers().map((page, index) => (
                    typeof page === 'string' ? (
                      <span key={`ellipsis-${index}`} className={styles.ellipsis}>...</span>
                    ) : (
                      <button
                        key={page}
                        className={`${styles.pageBtn} ${page === currentPage ? styles.pageBtnActive : ''}`}
                        onClick={() => handlePageChange(page)}
                        aria-label={`Page ${page + 1}`}
                        aria-current={page === currentPage ? 'page' : undefined}
                      >
                        {page + 1}
                      </button>
                    )
                  ))}
                </div>

                <button
                  className={styles.paginationBtn}
                  onClick={() => handlePageChange(currentPage + 1)}
                  disabled={isLastPage}
                  aria-label="Next page"
                >
                  Next →
                </button>
              </div>
            )}

            {products && products.content.length === 0 && (
              <div className={styles.noProducts}>
                <p>{searchQuery ? `No products found for "${searchQuery}"` : "No products found in this category"}</p>
              </div>
            )}

            {!products && (
              <div className={styles.errorState}>
                <p>Error fetching products. Please try again.</p>
              </div>
            )}
          </div>
        </>
      )}
    </div>
  );
}
