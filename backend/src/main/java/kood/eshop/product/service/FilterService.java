package kood.eshop.product.service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import kood.eshop.product.dto.FilterDTO;
import kood.eshop.product.dto.FilterDTO.FilterValueDTO;
import kood.eshop.product.repository.ProductRepository;

/**
 * FilterService - Generates Dynamic Filter Options
 * 
 * FACETED SEARCH LOGIC:
 * This service implements true faceted search where filters narrow down the
 * product pool based on ALL selected criteria.
 * When user selects category=Tents AND brand=REI, the type filter shows only
 * REI tents.
 * When user selects brand=REI AND type=Backpacking Tent, category shows only
 * categories with REI backpacking tents.
 * 
 * Each filter's count reflects products matching ALL other selected filters.
 */
@Service
public class FilterService {

    private static final Logger logger = LoggerFactory.getLogger(FilterService.class);
    private final ProductRepository productRepository;

    public FilterService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    /**
     * Convert empty lists to null for query filtering
     */
    private <T> List<T> emptyAsNull(List<T> list) {
        return (list != null && !list.isEmpty()) ? list : null;
    }

    /**
     * Get all available filters with counts that reflect currently selected filters
     * 
     * @param category Optional category filter
     * @param brands   Optional list of selected brands
     * @param types    Optional list of selected types
     * @param minPrice Optional minimum price filter
     * @param maxPrice Optional maximum price filter
     * @return List of filter options with counts reflecting the intersection of all
     *         filters
     */
    public List<FilterDTO> getAvailableFilters(String category, List<String> brands, List<String> types,
            Double minPrice, Double maxPrice) {
        logger.debug("🔍 getAvailableFilters called - category={}, brands={}, types={}, minPrice={}, maxPrice={}",
                category, brands, types, minPrice, maxPrice);

        List<FilterDTO> filters = new ArrayList<>();

        // 1. Category filter - shows all categories, but counts reflect other selected
        // filters (brand, type)
        FilterDTO categoryFilter = buildCategoryFilter(brands, types);
        if (categoryFilter != null && categoryFilter.getValues() != null) {
            filters.add(categoryFilter);
        }

        // 2. Brand filter - counts reflect selected category and types
        FilterDTO brandFilter = buildBrandFilter(category, types);
        if (brandFilter != null && brandFilter.getValues() != null && !brandFilter.getValues().isEmpty()) {
            filters.add(brandFilter);
        }

        // 3. Type filter - counts reflect selected category and brands
        FilterDTO typeFilter = buildTypeFilter(category, brands);
        if (typeFilter != null && typeFilter.getValues() != null && !typeFilter.getValues().isEmpty()) {
            filters.add(typeFilter);
        }

        // 4. Price range filter - reflects all other selected filters
        FilterDTO priceFilter = buildPriceRangeFilter(category, brands, types);
        if (priceFilter != null) {
            filters.add(priceFilter);
        }

        return filters;
    }

    /**
     * Build category filter - counts show products matching the selected brands and
     * types
     */
    private FilterDTO buildCategoryFilter(List<String> brands, List<String> types) {
        List<Object[]> results = productRepository.findCategoriesWithCountsByFilters(emptyAsNull(brands),
                emptyAsNull(types));
        List<FilterValueDTO> values = results.stream()
                .filter(row -> row.length > 1 && row[0] != null && row[1] != null)
                .map(row -> new FilterValueDTO(
                        (String) row[0],
                        (String) row[0],
                        (Long) row[1]))
                .collect(Collectors.toList());

        return FilterDTO.select("category", "Category", values);
    }

    /**
     * Build brand filter - counts show products matching the selected category and
     * types
     */
    private FilterDTO buildBrandFilter(String category, List<String> types) {
        List<Object[]> results = productRepository.findBrandsWithCountsByFilters(category, emptyAsNull(types));
        List<FilterValueDTO> values = results.stream()
                .filter(row -> row != null && row.length > 1 && row[0] != null && row[1] != null)
                .map(row -> new FilterValueDTO(
                        (String) row[0],
                        (String) row[0],
                        (Long) row[1]))
                .collect(Collectors.toList());

        if (values.isEmpty())
            return null;
        return FilterDTO.checkbox("brand", "Brand", values);
    }

    /**
     * Build type filter - counts show products matching the selected category and
     * brands
     */
    private FilterDTO buildTypeFilter(String category, List<String> brands) {
        List<Object[]> results = productRepository.findTypesWithCountsByFilters(category, emptyAsNull(brands));
        List<FilterValueDTO> values = results.stream()
                .filter(row -> row != null && row.length > 1 && row[0] != null && row[1] != null)
                .map(row -> new FilterValueDTO(
                        (String) row[0],
                        (String) row[0],
                        (Long) row[1]))
                .collect(Collectors.toList());

        if (values.isEmpty())
            return null;
        return FilterDTO.checkbox("type", "Type", values);
    }

    /**
     * Build price range filter - reflects all selected category, brand, and type
     * filters
     */
    private FilterDTO buildPriceRangeFilter(String category, List<String> brands, List<String> types) {
        Object[] priceRange = productRepository.findPriceRangeByFilters(category, emptyAsNull(brands),
                emptyAsNull(types));

        if (priceRange == null || priceRange.length < 2 || priceRange[0] == null || priceRange[1] == null) {
            logger.warn("⚠️ FALLBACK TRIGGERED: Price range query returned null. " +
                    "category={}, brands={}, types={}. Using default range [0.0, 1000.0]",
                    category, brands, types);
            return FilterDTO.range("price", "Price", 0.0, 1000.0);
        }

        Double min = ((Number) priceRange[0]).doubleValue();
        Double max = ((Number) priceRange[1]).doubleValue();

        logger.debug("Price range found: min={}, max={}", min, max);
        return FilterDTO.range("price", "Price", min, max);
    }
}
