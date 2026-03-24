"use client";

import { useRouter, usePathname, useSearchParams } from "next/navigation";
import { useState, useTransition } from "react";
import { FilterOption } from "../../../types/types";
import styles from "./FilterSideBar.module.css";
import RangeSliderFilter from "./RangeSliderFilter";

/**
 * FilterSidebar - Dynamic filter component with URL-based state
 * 
 * WHY URL-BASED STATE?
 * - Shareable: Users can copy/paste filtered URLs
 * - Bookmarkable: Save filtered views for later
 * - SEO friendly: Search engines can index filtered pages
 * - Browser history: Back/forward buttons work naturally
 * - Survives refresh: State persists across page reloads
 */

type Props = {
  filters: FilterOption[];
  appliedFilters: { [key: string]: string | string[] };
  categories: string[];
};

export default function FilterSidebar({ filters, appliedFilters, categories }: Props) {
  const router = useRouter();
  const pathname = usePathname();
  const searchParams = useSearchParams();
  const [isPending, startTransition] = useTransition();

  // Local state for range filters (debounced updates)
  const [priceRange, setPriceRange] = useState({
    min: (appliedFilters.minPrice as string) || "",
    max: (appliedFilters.maxPrice as string) || "",
  });

  const [weightRange, setWeightRange] = useState({
    min: (appliedFilters.minWeight as string) || "",
    max: (appliedFilters.maxWeight as string) || "",
  });

  // Track collapsed filter groups
  const [collapsedGroups, setCollapsedGroups] = useState<Set<string>>(new Set());

  /**
   * Update URL with new filter value
   * Uses useTransition for non-blocking UI updates
   */
  function handleFilterChange(key: string, value: string, isMultiSelect: boolean = false) {
    const params = new URLSearchParams(searchParams.toString());

    if (isMultiSelect) {
      // Multi-select: toggle value in comma-separated list
      const currentValues = params.get(key)?.split(",").filter(Boolean) || [];
      const valueIndex = currentValues.indexOf(value);

      if (valueIndex > -1) {
        currentValues.splice(valueIndex, 1);
      } else {
        currentValues.push(value);
      }

      if (currentValues.length > 0) {
        params.set(key, currentValues.join(","));
      } else {
        params.delete(key);
      }
    } else {
      // Single-select
      if (value) {
        params.set(key, value);
      } else {
        params.delete(key);
      }
    }

    // Reset to page 1 when filters change
    params.delete("page");

    startTransition(() => {
      router.push(`${pathname}?${params.toString()}`, { scroll: false });
    });
  }

  /**
   * Handle price range filter (on blur or enter)
   */
  function handlePriceChange() {
    const params = new URLSearchParams(searchParams.toString());

    if (priceRange.min) {
      params.set("minPrice", priceRange.min);
    } else {
      params.delete("minPrice");
    }

    if (priceRange.max) {
      params.set("maxPrice", priceRange.max);
    } else {
      params.delete("maxPrice");
    }

    params.delete("page");

    startTransition(() => {
      router.push(`${pathname}?${params.toString()}`, { scroll: false });
    });
  }

  /**
   * Handle weight range filter (on blur or enter)
   */
  function handleWeightChange() {
    const params = new URLSearchParams(searchParams.toString());

    if (weightRange.min) {
      params.set("minWeight", weightRange.min);
    } else {
      params.delete("minWeight");
    }

    if (weightRange.max) {
      params.set("maxWeight", weightRange.max);
    } else {
      params.delete("maxWeight");
    }

    params.delete("page");

    startTransition(() => {
      router.push(`${pathname}?${params.toString()}`, { scroll: false });
    });
  }

  /**
   * Remove a specific filter
   */
  function handleRemoveFilter(key: string, value?: string) {
    const params = new URLSearchParams(searchParams.toString());

    if (value) {
      // Remove specific value from multi-select
      const currentValues = params.get(key)?.split(",").filter(v => v !== value) || [];
      if (currentValues.length > 0) {
        params.set(key, currentValues.join(","));
      } else {
        params.delete(key);
      }
    } else {
      params.delete(key);
    }

    // Reset local state if removing range filters
    if (key === "minPrice" || key === "maxPrice") {
      setPriceRange(prev => ({
        ...prev,
        [key === "minPrice" ? "min" : "max"]: ""
      }));
    }
    if (key === "minWeight" || key === "maxWeight") {
      setWeightRange(prev => ({
        ...prev,
        [key === "minWeight" ? "min" : "max"]: ""
      }));
    }

    startTransition(() => {
      router.push(`${pathname}?${params.toString()}`, { scroll: false });
    });
  }

  /**
   * Clear all filters
   */
  function handleClearAll() {
    setPriceRange({ min: "", max: "" });
    setWeightRange({ min: "", max: "" });
    startTransition(() => {
      router.push(pathname, { scroll: false });
    });
  }

  /**
   * Toggle filter group collapse
   */
  function toggleGroup(groupId: string) {
    setCollapsedGroups(prev => {
      const next = new Set(prev);
      if (next.has(groupId)) {
        next.delete(groupId);
      } else {
        next.add(groupId);
      }
      return next;
    });
  }

  /**
   * Check if a value is selected (handles both single and multi-select)
   */
  function isValueSelected(filterId: string, value: string): boolean {
    const applied = appliedFilters[filterId];
    if (!applied) return false;
    if (Array.isArray(applied)) return applied.includes(value);
    return applied.split(",").includes(value);
  }

  /**
   * Get display name for filter key
   */
  function getFilterDisplayName(key: string): string {
    const displayNames: Record<string, string> = {
      minPrice: "Min Price",
      maxPrice: "Max Price",
      minWeight: "Min Weight",
      maxWeight: "Max Weight",
      brandId: "Brand",
      typeIds: "Type",
      inStock: "In Stock",
    };
    return displayNames[key] || key;
  }

  const hasActiveFilters = Object.keys(appliedFilters).length > 0;

  return (
    <aside className={`${styles.sidebar} ${isPending ? styles.pending : ""}`} aria-label="Product Filters">
      {/* Header */}
      <div className={styles.header}>
        <h3 className={styles.title}>Filters</h3>
        {hasActiveFilters && (
          <button onClick={handleClearAll} className={styles.clearAll}>
            Clear all
          </button>
        )}
      </div>

      {/* Loading indicator */}
      {isPending && <div className={styles.loadingBar} />}

      {/* Active Filters Chips */}
      {hasActiveFilters && (
        <div className={styles.activeFilters}>
          <span className={styles.activeLabel}>Active:</span>
          <div className={styles.chipContainer}>
            {Object.entries(appliedFilters).map(([key, value]) => {
              const values = Array.isArray(value) ? value : String(value).split(",");
              return values.map(v => (
                <span key={`${key}-${v}`} className={styles.chip}>
                  {getFilterDisplayName(key)}: {v}
                  <button
                    onClick={() => handleRemoveFilter(key, v)}
                    className={styles.chipRemove}
                    aria-label={`Remove ${key}: ${v}`}
                  >
                    ×
                  </button>
                </span>
              ));
            })}
          </div>
        </div>
      )}

      {/* Price Range Filter */}
      <div className={styles.filterGroup}>
        <button
          className={styles.groupHeader}
          onClick={() => toggleGroup("price")}
          aria-expanded={!collapsedGroups.has("price")}
        >
          <span>💰 Price Range</span>
          <span className={`${styles.chevron} ${collapsedGroups.has("price") ? styles.collapsed : ""}`}>
            ▼
          </span>
        </button>

        {!collapsedGroups.has("price") && (
          <div className={styles.priceInputs}>
            <input
              type="number"
              placeholder="min $"
              value={priceRange.min}
              onChange={(e) => setPriceRange(prev => ({ ...prev, min: e.target.value }))}
              onBlur={handlePriceChange}
              onKeyDown={(e) => e.key === "Enter" && handlePriceChange()}
              className={styles.priceInput}
              min="0"
              step="0.01"
            />
            <span className={styles.priceSeparator}>—</span>
            <input
              type="number"
              placeholder="max $"
              value={priceRange.max}
              onChange={(e) => setPriceRange(prev => ({ ...prev, max: e.target.value }))}
              onBlur={handlePriceChange}
              onKeyDown={(e) => e.key === "Enter" && handlePriceChange()}
              className={styles.priceInput}
              min="0"
              step="0.01"
            />
          </div>
        )}
      </div>

      {/* Weight Range Filter */}
      <div className={styles.filterGroup}>
        <button
          className={styles.groupHeader}
          onClick={() => toggleGroup("weight")}
          aria-expanded={!collapsedGroups.has("weight")}
        >
          <span>⚖️ Weight (grams)</span>
          <span className={`${styles.chevron} ${collapsedGroups.has("weight") ? styles.collapsed : ""}`}>
            ▼
          </span>
        </button>

        {!collapsedGroups.has("weight") && (
          <div className={styles.priceInputs}>
            <input
              type="number"
              placeholder="min g"
              value={weightRange.min}
              onChange={(e) => setWeightRange(prev => ({ ...prev, min: e.target.value }))}
              onBlur={handleWeightChange}
              onKeyDown={(e) => e.key === "Enter" && handleWeightChange()}
              className={styles.priceInput}
              min="0"
            />
            <span className={styles.priceSeparator}>—</span>
            <input
              type="number"
              placeholder="max g"
              value={weightRange.max}
              onChange={(e) => setWeightRange(prev => ({ ...prev, max: e.target.value }))}
              onBlur={handleWeightChange}
              onKeyDown={(e) => e.key === "Enter" && handleWeightChange()}
              className={styles.priceInput}
              min="0"
            />
          </div>
        )}
      </div>

      {/* In Stock Filter */}
      <div className={styles.filterGroup}>
        <button
          className={styles.groupHeader}
          onClick={() => toggleGroup("stock")}
          aria-expanded={!collapsedGroups.has("stock")}
        >
          <span>📦 Availability</span>
          <span className={`${styles.chevron} ${collapsedGroups.has("stock") ? styles.collapsed : ""}`}>
            ▼
          </span>
        </button>

        {!collapsedGroups.has("stock") && (
          <div className={styles.filterOptions}>
            <label className={styles.checkboxLabel}>
              <input
                type="checkbox"
                checked={appliedFilters.inStock === "true"}
                onChange={() => handleFilterChange("inStock", appliedFilters.inStock === "true" ? "" : "true")}
                className={styles.checkbox}
              />
              <span className={styles.checkboxText}>In Stock Only</span>
            </label>
          </div>
        )}
      </div>

      {/* Dynamic Filter Groups */}
      {filters.map(filter => (
        <div key={filter.id} className={styles.filterGroup}>
          <button
            className={styles.groupHeader}
            onClick={() => toggleGroup(filter.id)}
            aria-expanded={!collapsedGroups.has(filter.id)}
          >
            <span>{filter.label}</span>
            <span className={`${styles.chevron} ${collapsedGroups.has(filter.id) ? styles.collapsed : ""}`}>
              ▼
            </span>
          </button>

          {!collapsedGroups.has(filter.id) && (
            <div className={styles.filterOptions}>
              {filter.type === "select" && (
                <select
                  value={(appliedFilters[filter.id] as string) || ""}
                  onChange={e => handleFilterChange(filter.id, e.target.value)}
                  className={styles.select}
                >
                  <option value="">All</option>
                  {filter.values.map(v => (
                    <option key={v.value} value={v.value}>
                      {v.label} ({v.count})
                    </option>
                  ))}
                </select>
              )}

              {filter.type === "checkbox" && (
                <div className={styles.checkboxGroup}>
                  {filter.values.map(v => (
                    <label key={v.value} className={styles.checkboxLabel}>
                      <input
                        type="checkbox"
                        checked={isValueSelected(filter.id, v.value)}
                        onChange={() => handleFilterChange(filter.id, v.value, true)}
                        className={styles.checkbox}
                      />
                      <span className={styles.checkboxText}>{v.label}</span>
                      <span className={styles.count}>({v.count})</span>
                    </label>
                  ))}
                </div>
              )}

              {filter.type === "range" && filter.min !== undefined && filter.max !== undefined && (
                <RangeSliderFilter
                  filter={filter}
                  appliedValue={appliedFilters[filter.id] as string}
                  onFilterChange={handleFilterChange}
                />
              )}
            </div>
          )}
        </div>
      ))}
    </aside>
  );
}