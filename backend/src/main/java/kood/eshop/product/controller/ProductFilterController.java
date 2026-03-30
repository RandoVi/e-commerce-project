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
import kood.eshop.product.repository.ProductBrandRepository;
import kood.eshop.product.repository.ProductTypeRepository;
import kood.eshop.product.entity.ProductCategory;

@RestController
@RequestMapping("/api/filters")
public class ProductFilterController {

    private final FilterService filterService;
    private final ProductCategoryRepository categoryRepository;
    private final ProductBrandRepository brandRepository;
    private final ProductTypeRepository typeRepository;

    public ProductFilterController(FilterService filterService, ProductCategoryRepository categoryRepository,
            ProductBrandRepository brandRepository, ProductTypeRepository typeRepository) {
        this.filterService = filterService;
        this.categoryRepository = categoryRepository;
        this.brandRepository = brandRepository;
        this.typeRepository = typeRepository;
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
            @RequestParam(required = false, name = "brandId") List<Long> brandIds,
            @RequestParam(required = false) List<String> type,
            @RequestParam(required = false, name = "typeIds") List<Long> typeIds,
            @RequestParam(required = false) Double minPrice,
            @RequestParam(required = false) Double maxPrice,
            @RequestParam(required = false) Double minDimension,
            @RequestParam(required = false) Double maxDimension,
            @RequestParam(required = false) String dimensionUnit,
            @RequestParam(required = false) Integer minWeight,
            @RequestParam(required = false) Integer maxWeight,
            @RequestParam(required = false) Boolean inStock) {

        // Resolve category name from ID or use provided category
        String filterCategory = category;
        if (categoryId != null) {
            ProductCategory cat = categoryRepository.findById(categoryId).orElse(null);
            if (cat != null) {
                filterCategory = cat.getName();
            }
        }

        // Resolve brand/type IDs to names if provided so FilterService can build
        // faceted filters
        List<String> resolvedBrands = brand;
        if ((resolvedBrands == null || resolvedBrands.isEmpty()) && brandIds != null && !brandIds.isEmpty()) {
            resolvedBrands = brandIds.stream()
                    .map(id -> brandRepository.findById(id).map(b -> b.getName()).orElse(null))
                    .filter(bn -> bn != null).toList();
        }

        List<String> resolvedTypes = type;
        if ((resolvedTypes == null || resolvedTypes.isEmpty()) && typeIds != null && !typeIds.isEmpty()) {
            resolvedTypes = typeIds.stream().map(id -> typeRepository.findById(id).map(t -> t.getName()).orElse(null))
                    .filter(tn -> tn != null).toList();
        }

        List<FilterDTO> filters = filterService.getAvailableFilters(filterCategory, resolvedBrands, resolvedTypes,
                minPrice, maxPrice);
        return ResponseEntity.ok(filters);
    }
}
