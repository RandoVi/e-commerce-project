"use client";

import { useRouter, usePathname, useSearchParams } from "next/navigation";
import { useEffect, useState, useTransition } from "react";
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

  const [weightRange, setWeightRange] = useState({
    min: (appliedFilters.minWeight as string) || "",
    max: (appliedFilters.maxWeight as string) || "",
  });

  const [dimensionUnit, setDimensionUnit] = useState<string>((appliedFilters.dimensionUnit as string) || "cm");
  const [dimensionRange, setDimensionRange] = useState({
    min: (appliedFilters.minDimension as string) || "",
    max: (appliedFilters.maxDimension as string) || "",
  });

  useEffect(() => {
    setWeightRange({
      min: (appliedFilters.minWeight as string) || "",
      max: (appliedFilters.maxWeight as string) || "",
    });
  }, [appliedFilters.minWeight, appliedFilters.maxWeight]);

  useEffect(() => {
    setDimensionRange({
      min: (appliedFilters.minDimension as string) || "",
      max: (appliedFilters.maxDimension as string) || "",
    });
  }, [appliedFilters.minDimension, appliedFilters.maxDimension]);

  useEffect(() => {
    setDimensionUnit((appliedFilters.dimensionUnit as string) || "cm");
  }, [appliedFilters.dimensionUnit]);

  // Track collapsed filter groups
  const [collapsedGroups, setCollapsedGroups] = useState<Set<string>>(new Set());

  /**
   * Update URL with new filter value
   * Uses useTransition for non-blocking UI updates
   */
  function handleFilterChange(key: string, value: string, isMultiSelect: boolean = false) {
    const params = new URLSearchParams(searchParams.toString());

    if (isMultiSelect) {
      // Multi-select: use repeated query params (key=value1&key=value2)
      const currentValues = params.getAll(key).filter(Boolean) || [];
      const valueIndex = currentValues.indexOf(value);

      if (valueIndex > -1) {
        currentValues.splice(valueIndex, 1);
      } else {
        currentValues.push(value);
      }

      params.delete(key);
      if (currentValues.length > 0) {
        currentValues.forEach(v => params.append(key, v));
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
      // Remove specific value from multi-select (handles repeated params)
      const currentValues = params.getAll(key).filter(v => v !== value) || [];
      params.delete(key);
      if (currentValues.length > 0) {
        currentValues.forEach(v => params.append(key, v));
      }
    } else {
      params.delete(key);
    }

    if (key === "minWeight" || key === "maxWeight") {
      setWeightRange(prev => ({
        ...prev,
        [key === "minWeight" ? "min" : "max"]: ""
      }));
    }

    if (key === "minDimension" || key === "maxDimension") {
      setDimensionRange(prev => ({
        ...prev,
        [key === "minDimension" ? "min" : "max"]: ""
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
    setWeightRange({ min: "", max: "" });
    setDimensionRange({ min: "", max: "" });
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
      minDimension: "Min Dimension",
      maxDimension: "Max Dimension",
      dimensionUnit: "Dimension Unit",
      brandId: "Brand",
      typeIds: "Type",
      inStock: "In Stock",
    };
    return displayNames[key] || key;
  }

  // Pull out a price filter (if provided) so we can render it at the top
  const priceFilter = filters.find(f => /price/i.test(f.id) || /price/i.test(f.label));
  const otherFilters = filters.filter(f => f !== priceFilter);

  function handleDimensionChange() {
    const params = new URLSearchParams(searchParams.toString());

    if (dimensionRange.min) {
      params.set("minDimension", dimensionRange.min);
    } else {
      params.delete("minDimension");
    }

    if (dimensionRange.max) {
      params.set("maxDimension", dimensionRange.max);
    } else {
      params.delete("maxDimension");
    }

    if (dimensionUnit) {
      params.set("dimensionUnit", dimensionUnit);
    } else {
      params.delete("dimensionUnit");
    }

    params.delete("page");

    startTransition(() => {
      router.push(`${pathname}?${params.toString()}`, { scroll: false });
    });
  }

  function setDimensionUnitAndUpdate(unit: string) {
    setDimensionUnit(unit);

    const params = new URLSearchParams(searchParams.toString());
    if (dimensionRange.min) {
      params.set("minDimension", dimensionRange.min);
    } else {
      params.delete("minDimension");
    }

    if (dimensionRange.max) {
      params.set("maxDimension", dimensionRange.max);
    } else {
      params.delete("maxDimension");
    }

    params.set("dimensionUnit", unit);
    params.delete("page");

    startTransition(() => {
      router.push(`${pathname}?${params.toString()}`, { scroll: false });
    });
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

      {/* Price slider (render at top if provided in filters) */}
      {priceFilter && (
        <div className={styles.filterGroup}>
          <button
            className={styles.groupHeader}
            onClick={() => toggleGroup(priceFilter.id)}
            aria-expanded={!collapsedGroups.has(priceFilter.id)}
          >
            <span>{priceFilter.label}</span>
            <span className={`${styles.chevron} ${collapsedGroups.has(priceFilter.id) ? styles.collapsed : ""}`}>
              ▼
            </span>
          </button>

          {!collapsedGroups.has(priceFilter.id) && (
            <div className={styles.filterOptions}>
              {priceFilter.type === "range" && priceFilter.min !== undefined && priceFilter.max !== undefined && (
                <RangeSliderFilter
                  filter={priceFilter}
                  appliedValue={appliedFilters[priceFilter.id] as string}
                  onFilterChange={handleFilterChange}
                />
              )}
            </div>
          )}
        </div>
      )}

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

      {/* Dimensions Filter (unit toggle cm/in and min/max) */}
      <div className={styles.filterGroup}>
        <button
          className={styles.groupHeader}
          onClick={() => toggleGroup("dimensions")}
          aria-expanded={!collapsedGroups.has("dimensions")}
        >
          <span>📐 Dimensions</span>
          <span className={`${styles.chevron} ${collapsedGroups.has("dimensions") ? styles.collapsed : ""}`}>
            ▼
          </span>
        </button>

        {!collapsedGroups.has("dimensions") && (
          <div className={styles.filterOptions}>
            <div style={{ display: "flex", gap: "0.5rem", marginBottom: "0.5rem", alignItems: "center" }}>
              <label className={styles.checkboxLabel} style={{ margin: 0 }}>
                <input
                  type="radio"
                  name="dimensionUnit"
                  checked={dimensionUnit === "cm"}
                  onChange={() => setDimensionUnitAndUpdate("cm")}
                  className={styles.checkbox}
                />
                <span className={styles.checkboxText}>cm</span>
              </label>
              <label className={styles.checkboxLabel} style={{ margin: 0 }}>
                <input
                  type="radio"
                  name="dimensionUnit"
                  checked={dimensionUnit === "in"}
                  onChange={() => setDimensionUnitAndUpdate("in")}
                  className={styles.checkbox}
                />
                <span className={styles.checkboxText}>in</span>
              </label>
            </div>

            <div className={styles.priceInputs}>
              <input
                type="number"
                placeholder={`min ${dimensionUnit}`}
                value={dimensionRange.min}
                onChange={(e) => setDimensionRange(prev => ({ ...prev, min: e.target.value }))}
                onBlur={handleDimensionChange}
                onKeyDown={(e) => e.key === "Enter" && handleDimensionChange()}
                className={styles.priceInput}
                min="0"
              />
              <span className={styles.priceSeparator}>—</span>
              <input
                type="number"
                placeholder={`max ${dimensionUnit}`}
                value={dimensionRange.max}
                onChange={(e) => setDimensionRange(prev => ({ ...prev, max: e.target.value }))}
                onBlur={handleDimensionChange}
                onKeyDown={(e) => e.key === "Enter" && handleDimensionChange()}
                className={styles.priceInput}
                min="0"
              />
            </div>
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

      {/* Dynamic Filter Groups (remaining) */}
      {otherFilters.map(filter => (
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