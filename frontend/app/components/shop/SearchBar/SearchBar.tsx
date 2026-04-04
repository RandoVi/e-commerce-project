"use client";
import { useRouter, usePathname, useSearchParams } from "next/navigation";
import { fetchWithRefresh } from '../../../services/fetchWithRefresh';
import { useState, useEffect, useRef } from "react";
import styles from "./SearchBar.module.css"

interface SearchSuggestion {
  id: number;
  name: string;
  brand?: string;
  category?: string; // display name (optional)
  categorySlug?: string; // slug for navigation
  types?: string[];
  matchType?: 'product' | 'brand' | 'category' | 'type';
}

export default function SearchBar({ categories }: { categories: string[] }) {
  const router = useRouter();
  const pathname = usePathname();
  const searchParams = useSearchParams();
  const [query, setQuery] = useState(
    searchParams.get("q") ?? searchParams.get("search") ?? searchParams.get("query") ?? ""
  );
  const [suggestions, setSuggestions] = useState<SearchSuggestion[]>([]);
  const [showSuggestions, setShowSuggestions] = useState(false);
  const [loading, setLoading] = useState(false);
  const containerRef = useRef<HTMLDivElement>(null);

  // Fetch suggestions as user types
  useEffect(() => {
    const fetchSuggestions = async () => {
      if (query.trim().length < 2) {
        setSuggestions([]);
        setShowSuggestions(false);
        return;
      }

      setLoading(true);
      try {

        const response = await fetchWithRefresh(`/api/products/suggest?query=${encodeURIComponent(query)}`,
          { "method": "GET" });

        console.log("Response status:", response.status);

        if (response.ok) {
          const data = await response.json();
          console.log("Suggestions received:", data);

          // Separate suggestions by type
          const products = [];
          let brand = null;
          let category = null;
          let type = null;
          if (Array.isArray(data)) {
            for (const s of data) {
              if (s.matchType === 'product') {
                products.push(s);
              } else if (s.matchType === 'brand' && !brand) {
                brand = s;
              } else if (s.matchType === 'category' && !category) {
                category = s;
              } else if (s.matchType === 'type' && !type) {
                type = s;
              }
            }
          }

          // Only one of each brand/category/type, and up to 5 products
          const suggestionList = [];
          if (brand) suggestionList.push(brand);
          if (category) suggestionList.push(category);
          if (type) suggestionList.push(type);
          suggestionList.push(...products.slice(0, 5));

          console.log("Final suggestions:", suggestionList);

          setSuggestions(suggestionList);
          setShowSuggestions(suggestionList.length > 0);
        } else {
          console.warn("Suggestions response not ok:", response.status, response.statusText);
          setSuggestions([]);
          setShowSuggestions(false);
        }
      } catch (error) {
        console.error("Failed to fetch search suggestions:", error);
        setSuggestions([]);
        setShowSuggestions(false);
      } finally {
        setLoading(false);
      }
    };

    const debounceTimer = setTimeout(fetchSuggestions, 300);
    return () => clearTimeout(debounceTimer);
  }, [query]);

  // Close suggestions when clicking outside
  useEffect(() => {
    const handleClickOutside = (event: MouseEvent) => {
      if (containerRef.current && !containerRef.current.contains(event.target as Node)) {
        setShowSuggestions(false);
      }
    };

    document.addEventListener("mousedown", handleClickOutside);
    return () => document.removeEventListener("mousedown", handleClickOutside);
  }, []);

  function handleSubmit(e: React.SyntheticEvent<HTMLFormElement>) {
    e.preventDefault();
    setShowSuggestions(false);
    if (query.trim()) {
      router.push(`/search?q=${encodeURIComponent(query.trim())}`);
    }
  }

  function handleSuggestionClick(suggestion: SearchSuggestion) {
    setShowSuggestions(false);
    if (suggestion.matchType === 'brand' && suggestion.brand) {
      router.push(`/search?q=${encodeURIComponent(suggestion.brand)}`);
    } else if (suggestion.matchType === 'category' && suggestion.categorySlug) {
      router.push(`/shop/${encodeURIComponent(suggestion.categorySlug)}`);
    } else if (suggestion.matchType === 'type' && suggestion.types && suggestion.types.length > 0) {
      router.push(`/search?q=${encodeURIComponent(suggestion.types[0])}`);
    } else {
      router.push(`/search?q=${encodeURIComponent(suggestion.name)}`);
    }
  }

  return (
    <div className={styles.search}>
      <div className={styles.searchContainer} ref={containerRef}>
        <form onSubmit={handleSubmit} className={styles.searchForm}>
          <input
            value={query}
            placeholder="Search products..."
            aria-label="Search products"
            onChange={e => setQuery(e.target.value)}
            onFocus={() => query.trim().length >= 2 && setShowSuggestions(true)}
            className={styles.searchInput}
            autoComplete="off"
          />
          <button type="submit" className={styles.searchButton}>Search</button>
        </form>

        {/* Search Suggestions Dropdown */}
        {showSuggestions && suggestions.length > 0 && (
          <div className={styles.suggestionsDropdown}>
            {suggestions.map((product) => {
              let content = null;
              if (product.matchType === 'product') {
                content = (
                  <span className={styles.suggestionName}>{product.name}</span>
                );
              } else if (product.matchType === 'brand' && product.brand) {
                content = (
                  <>
                    <span className={styles.suggestionName}>{product.brand}</span>
                  </>
                );
              } else if (product.matchType === 'category' && product.categorySlug) {
                content = (
                  <>
                    <span className={styles.suggestionName}>{product.category}</span>
                  </>
                );
              } else if (product.matchType === 'type' && product.types && product.types.length > 0) {
                content = (
                  <>
                    <span className={styles.suggestionName}>{product.types[0]}</span>
                  </>
                );
              }
              return (
                <div
                  key={product.id}
                  className={styles.suggestionItem}
                  onClick={() => handleSuggestionClick(product)}
                >
                  {content}
                </div>
              );
            })}
          </div>
        )}
      </div>
    </div>
  );
}