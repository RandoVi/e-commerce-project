package kood.eshop.product.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import kood.eshop.product.dto.FilterDTO;
import kood.eshop.product.service.FilterService;
import kood.eshop.product.repository.ProductCategoryRepository;
import kood.eshop.product.entity.ProductCategory;

@RestController
@RequestMapping("/api/filters")
public class ProductFilterController {

    private final FilterService filterService;
    private final ProductCategoryRepository categoryRepository;

    public ProductFilterController(FilterService filterService, ProductCategoryRepository categoryRepository) {
        this.filterService = filterService;
        this.categoryRepository = categoryRepository;
    }

    /**
     * Get dynamic filters based on currently selected filter criteria
     * Implements faceted search: filters narrow down the product pool based on all
     * selections
     * 
     * @param categoryId Optional category ID
     * @param category   Optional category name
     * @param brand      Optional brand filter (can be called multiple times for
     *                   multiple brands)
     * @param type       Optional type filter (can be called multiple times for
     *                   multiple types)
     * @param minPrice   Optional minimum price filter
     * @param maxPrice   Optional maximum price filter
     * @return List of filter options with counts reflecting all other selected
     *         filters
     */
    @GetMapping
    public ResponseEntity<List<FilterDTO>> getFilters(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String subcategory,
            @RequestParam(required = false) List<String> brand,
            @RequestParam(required = false) List<String> type,
            @RequestParam(required = false) Double minPrice,
            @RequestParam(required = false) Double maxPrice) {

        // Resolve category name from ID or use provided category
        String filterCategory = category;
        if (categoryId != null) {
            ProductCategory cat = categoryRepository.findById(categoryId).orElse(null);
            if (cat != null) {
                filterCategory = cat.getName();
            }
        }

        List<FilterDTO> filters = filterService.getAvailableFilters(filterCategory, brand, type, minPrice, maxPrice);
        return ResponseEntity.ok(filters);
    }
}
