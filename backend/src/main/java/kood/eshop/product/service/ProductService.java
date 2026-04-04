package kood.eshop.product.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.beans.factory.annotation.Value;

import kood.eshop.product.dto.FetchProductDTO;
import kood.eshop.product.dto.ProductDTO;
import kood.eshop.product.dto.ProductSuggestionDTO;
import kood.eshop.product.entity.Product;
import kood.eshop.product.entity.ProductBrand;
import kood.eshop.product.entity.ProductCategory;
import kood.eshop.product.entity.ProductSpecifications;
import kood.eshop.product.entity.ProductType;
import kood.eshop.product.repository.ProductBrandRepository;
import kood.eshop.product.repository.ProductCategoryRepository;
import kood.eshop.product.repository.ProductRepository;
import kood.eshop.product.repository.ProductTypeRepository;
import kood.eshop.product.search.ProductSearchEngine;
import kood.exceptions.ValidationException;
import kood.security.util.InputSanitizer;

@Service
public class ProductService {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductBrandRepository productBrandRepository;

    @Autowired
    private ProductCategoryRepository productCategoryRepository;

    @Autowired
    private ProductTypeRepository productTypeRepository;

    private final ProductSearchEngine productSearchEngine;

    @Value("${app.search.engine:database}")
    private String searchEngine;

    public ProductService(ProductSearchEngine productSearchEngine) {
        this.productSearchEngine = productSearchEngine;
    }

    @Transactional
    @Cacheable(value = "products", key = "'all-products'", unless = "#result == null || #result.isEmpty()")
    public List<FetchProductDTO> getAllProducts() {
        // Fetch all products from repository with eager loading and map to DTO
        return productRepository.findAllWithDetails().stream()
                .map(FetchProductDTO::new)
                .toList();
    }

    @Transactional
    @Cacheable(value = "featured-products", key = "'featured'", unless = "#result == null || #result.isEmpty()")
    public List<FetchProductDTO> getFeaturedProducts() {
        // Get best-selling products with recency as tiebreaker
        // Returns 6 featured products ordered by total quantity sold, then by creation
        // date
        List<Product> featuredProducts = productRepository.findFeaturedProducts();
        // Fetch detailed information for each product (brand, category, types, images)
        return featuredProducts.stream()
                .map(p -> productRepository.findByIdWithAllDetails(p.getId()).orElse(p))
                .map(FetchProductDTO::new)
                .toList();
    }

    // Autocomplete while searching
    public List<ProductSuggestionDTO> getSuggestions(String query) {
        if (query == null || query.length() < 1) {
            return List.of();
        }
        String sanitized = InputSanitizer.sanitizeSearchQuery(query).toLowerCase();
        // Use fetch join to avoid lazy initialization issues
        List<Product> products = productRepository.findAllWithDetails().stream()
                .filter(p -> {
                    boolean matchesName = p.getName() != null && p.getName().toLowerCase().contains(sanitized);
                    boolean matchesBrand = p.getProductBrand() != null && p.getProductBrand().getName() != null
                            && p.getProductBrand().getName().toLowerCase().contains(sanitized);
                    boolean matchesCategory = p.getProductCategory() != null && p.getProductCategory().getName() != null
                            && p.getProductCategory().getName().toLowerCase().contains(sanitized);
                    boolean matchesType = p.getProductTypes() != null && p.getProductTypes().stream()
                            .anyMatch(t -> t.getName() != null && t.getName().toLowerCase().contains(sanitized));
                    return matchesName || matchesBrand || matchesCategory || matchesType;
                })
                .limit(5)
                .toList();
        return products.stream().map(p -> {
            String matchType = "product";
            if (p.getProductBrand() != null && p.getProductBrand().getName() != null
                    && p.getProductBrand().getName().toLowerCase().contains(sanitized)) {
                matchType = "brand";
            } else if (p.getProductCategory() != null && p.getProductCategory().getName() != null
                    && p.getProductCategory().getName().toLowerCase().contains(sanitized)) {
                matchType = "category";
            } else if (p.getProductTypes() != null && p.getProductTypes().stream()
                    .anyMatch(t -> t.getName() != null && t.getName().toLowerCase().contains(sanitized))) {
                matchType = "type";
            } else if (p.getName() != null && p.getName().toLowerCase().contains(sanitized)) {
                matchType = "product";
            }

            return new ProductSuggestionDTO(
                    p.getId(),
                    p.getName(),
                    p.getProductBrand() != null ? p.getProductBrand().getName() : null,
                    p.getProductCategory() != null ? p.getProductCategory().getName() : null,
                    p.getProductCategory() != null && p.getProductCategory().getSlug() != null
                            ? p.getProductCategory().getSlug()
                            : null,
                    p.getProductTypes() != null
                            ? p.getProductTypes().stream().map(ProductType::getName).collect(Collectors.toList())
                            : List.of(),
                    matchType);
        }).toList();
    }

    private Product dtoToEntity(ProductDTO dto) {
        Product entity = new Product();
        entity.setId(dto.getId());
        entity.setName(dto.getName());
        entity.setCreatedAt(Instant.now());

        if (dto.getProductBrandId() != null) {
            ProductBrand brand = productBrandRepository.findById(Objects.requireNonNull(dto.getProductBrandId()))
                    .orElseThrow(
                            () -> new RuntimeException("ProductBrand not found with id: " + dto.getProductBrandId()));
            entity.setProductBrand(brand);
        }

        if (dto.getProductCategoryId() != null) {
            ProductCategory category = productCategoryRepository
                    .findById(Objects.requireNonNull(dto.getProductCategoryId()))
                    .orElseThrow(() -> new RuntimeException(
                            "ProductCategory not found with id: " + dto.getProductCategoryId()));
            entity.setProductCategory(category);
        }

        if (dto.getProductTypeIds() != null && !dto.getProductTypeIds().isEmpty()) {
            Set<ProductType> productTypes = new HashSet<>();
            for (Long typeId : dto.getProductTypeIds()) {
                ProductType type = productTypeRepository.findById(Objects.requireNonNull(typeId))
                        .orElseThrow(() -> new RuntimeException("ProductType not found with id: " + typeId));
                productTypes.add(type);
            }
            entity.setProductTypes(productTypes);
        }

        return entity;
    }

    // Entity to DTO conversion
    private ProductDTO entityToDto(Product entity) {
        ProductDTO dto = new ProductDTO(
                entity.getId(),
                entity.getName(),
                entity.getCreatedAt());

        // ✅ Convert related entities to IDs
        if (entity.getProductBrand() != null) {
            dto.setProductBrandId(entity.getProductBrand().getId());
        }

        if (entity.getProductCategory() != null) {
            dto.setProductCategoryId(entity.getProductCategory().getId());
        }

        if (entity.getProductTypes() != null && !entity.getProductTypes().isEmpty()) {
            dto.setProductTypeIds(
                    entity.getProductTypes().stream()
                            .map(ProductType::getId)
                            .collect(Collectors.toSet()));
        }

        return dto;
    }

    // Create
    @CacheEvict(value = { "products", "product-search" }, allEntries = true)
    public ProductDTO createProduct(ProductDTO productDTO) {

        Map<String, List<String>> errors = new HashMap<>();

        if (productDTO.getName() == null || productDTO.getName().trim().isEmpty()) {
            errors.put("name", List.of("Product name is required"));
        }

        if (productDTO.getProductBrandId() == null) {
            errors.put("productBrandId", List.of("Product brand is required"));
        } else if (!productBrandRepository.existsById(Objects.requireNonNull(productDTO.getProductBrandId()))) {
            errors.put("productBrandId", List.of("ProductBrand not found with id: " + productDTO.getProductBrandId()));
        }

        if (productDTO.getProductCategoryId() == null) {
            errors.put("productCategoryId", List.of("Product category is required"));
        } else if (!productCategoryRepository.existsById(Objects.requireNonNull(productDTO.getProductCategoryId()))) {
            errors.put("productCategoryId",
                    List.of("ProductCategory not found with id: " + productDTO.getProductCategoryId()));
        }

        if (productDTO.getProductTypeIds() == null || productDTO.getProductTypeIds().isEmpty()) {
            errors.put("productTypeIds", List.of("At least one product type is required"));
        } else {
            for (Long typeId : productDTO.getProductTypeIds()) {
                if (!productTypeRepository.existsById(Objects.requireNonNull(typeId))) {
                    errors.put("productTypeIds", List.of("ProductType not found with id: " + typeId));
                }
            }
        }

        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        Product entity = dtoToEntity(productDTO);
        Product savedEntity = productRepository.save(Objects.requireNonNull(entity));
        productSearchEngine.indexProductById(savedEntity.getId());
        return entityToDto(savedEntity);
    }

    @Transactional(readOnly = true)
    public Page<FetchProductDTO> findProducts(String search,
            Long categoryId,
            List<String> brand,
            List<Long> brandIds,
            List<String> type,
            List<Long> typeIds,
            Double minPrice,
            Double maxPrice,
            Integer minWeight,
            Integer maxWeight,
            Double minDimension,
            Double maxDimension,
            String dimensionUnit,
            Boolean inStock,
            Integer page,
            Integer pageSize,
            String sort) {

        // Get cached search results (all matching criteria)
        List<FetchProductDTO> allResults = findProductsInternal(search, categoryId, brand, brandIds, type, typeIds,
                minPrice, maxPrice, minWeight, maxWeight, minDimension, maxDimension, dimensionUnit, inStock, sort);

        // Apply pagination on the cached results
        int pageVal = (page != null) ? page : 0;
        int pageSizeVal = (pageSize != null) ? pageSize : 12;

        int start = pageVal * pageSizeVal;
        int end = Math.min(start + pageSizeVal, allResults.size());

        List<FetchProductDTO> pageContent = (start < allResults.size())
                ? new ArrayList<>(allResults.subList(start, end))
                : new ArrayList<>();

        // Create a custom Page implementation from the results
        return new PageImpl<>(
                pageContent,
                PageRequest.of(pageVal, pageSizeVal),
                allResults.size());
    }

    /**
     * Internal cached method that returns all matching products as a list
     * Results are cached in Redis for efficiency
     */
    @Cacheable(value = "product-search", key = "T(String).format('search:%s:%s:%s:%s:%s:%s:%s:%s:%s:%s:%s:%s:%s:%s:%s', #search ?: '', #categoryId ?: '', #brand ?: '', #brandIds ?: '', #type ?: '', #typeIds ?: '', #minPrice ?: '', #maxPrice ?: '', #minWeight ?: '', #maxWeight ?: '', #minDimension ?: '', #maxDimension ?: '', #dimensionUnit ?: '', #inStock ?: '', #sort ?: '')", unless = "#result == null || #result.isEmpty()")
    @Transactional(readOnly = true)
    private List<FetchProductDTO> findProductsInternal(String search,
            Long categoryId,
            List<String> brand,
            List<Long> brandIds,
            List<String> type,
            List<Long> typeIds,
            Double minPrice,
            Double maxPrice,
            Integer minWeight,
            Integer maxWeight,
            Double minDimension,
            Double maxDimension,
            String dimensionUnit,
            Boolean inStock,
            String sort) {

        // Search using PostgreSQL with specifications
        Specification<Product> spec = null;

        boolean useElasticForQuery = "elasticsearch".equalsIgnoreCase(searchEngine)
                && search != null
                && !search.isBlank();

        List<Long> elasticOrderedIds = null;
        if (useElasticForQuery) {
            Optional<List<Long>> maybeElasticIds = productSearchEngine.searchProductIds(search);
            if (maybeElasticIds.isPresent()) {
                elasticOrderedIds = maybeElasticIds.get();
                if (elasticOrderedIds.isEmpty()) {
                    return List.of();
                }
                spec = ProductSpecifications.hasIdIn(elasticOrderedIds);
            }
        }

        // Search by name AND description for better results
        if ((elasticOrderedIds == null) && search != null && !search.isBlank())
            spec = ProductSpecifications.searchByKeyword(search);

        if (categoryId != null)
            spec = (spec == null) ? ProductSpecifications.hasCategory(categoryId)
                    : spec.and(ProductSpecifications.hasCategory(categoryId));

        // Brand filters: support both brand names and numeric brand IDs from frontend
        if (brand != null && !brand.isEmpty())
            spec = (spec == null) ? ProductSpecifications.hasBrandNameIn(brand)
                    : spec.and(ProductSpecifications.hasBrandNameIn(brand));

        if (brandIds != null && !brandIds.isEmpty())
            spec = (spec == null) ? ProductSpecifications.hasBrandIdIn(brandIds)
                    : spec.and(ProductSpecifications.hasBrandIdIn(brandIds));

        // Type filters: support both type names and numeric type IDs
        if (type != null && !type.isEmpty())
            spec = (spec == null) ? ProductSpecifications.hasAnyTypeName(type)
                    : spec.and(ProductSpecifications.hasAnyTypeName(type));

        if (typeIds != null && !typeIds.isEmpty())
            spec = (spec == null) ? ProductSpecifications.hasAnyType(typeIds)
                    : spec.and(ProductSpecifications.hasAnyType(typeIds));

        // Price filters
        if (minPrice != null)
            spec = (spec == null) ? ProductSpecifications.priceGreaterThanOrEqual(minPrice)
                    : spec.and(ProductSpecifications.priceGreaterThanOrEqual(minPrice));

        if (maxPrice != null)
            spec = (spec == null) ? ProductSpecifications.priceLessThanOrEqual(maxPrice)
                    : spec.and(ProductSpecifications.priceLessThanOrEqual(maxPrice));

        // Stock filter
        if (inStock != null && inStock)
            spec = (spec == null) ? ProductSpecifications.isInStock(true)
                    : spec.and(ProductSpecifications.isInStock(true));

        // Weight filters (expect grams)
        if (minWeight != null)
            spec = (spec == null) ? ProductSpecifications.weightGreaterThanOrEqual(minWeight)
                    : spec.and(ProductSpecifications.weightGreaterThanOrEqual(minWeight));

        if (maxWeight != null)
            spec = (spec == null) ? ProductSpecifications.weightLessThanOrEqual(maxWeight)
                    : spec.and(ProductSpecifications.weightLessThanOrEqual(maxWeight));

        // Dimension filters - convert provided unit to millimeters when needed
        if (minDimension != null) {
            int minMm = convertDimensionToMm(minDimension, dimensionUnit);
            spec = (spec == null) ? ProductSpecifications.dimensionAnyGreaterThanOrEqual(minMm)
                    : spec.and(ProductSpecifications.dimensionAnyGreaterThanOrEqual(minMm));
        }

        if (maxDimension != null) {
            int maxMm = convertDimensionToMm(maxDimension, dimensionUnit);
            spec = (spec == null) ? ProductSpecifications.dimensionAnyLessThanOrEqual(maxMm)
                    : spec.and(ProductSpecifications.dimensionAnyLessThanOrEqual(maxMm));
        }

        // Parse sort parameter (format: "field,direction" e.g. "price,asc")
        Sort sorting = Sort.unsorted();
        String sortField = "";
        boolean sortDesc = false;
        if (sort != null && !sort.isBlank()) {
            String[] sortParts = sort.split(",");
            String field = sortParts[0];
            Sort.Direction direction = (sortParts.length > 1 && sortParts[1].equalsIgnoreCase("desc"))
                    ? Sort.Direction.DESC
                    : Sort.Direction.ASC;
            sortDesc = direction == Sort.Direction.DESC;

            // Map frontend field names to entity field names
            switch (field) {
                case "price":
                    field = "price";
                    break;
                case "name":
                    field = "name";
                    break;
                case "createdAt":
                    field = "createdAt";
                    break;
                case "rating":
                    field = "rating";
                    break;
                default:
                    field = "createdAt";
            }
            sortField = field;
            sorting = Sort.by(direction, field);
        }

        // Fetch all matching results (without pagination at DB level)
        List<Product> allProducts = productRepository.findAll(spec, sorting);

        // If relevance came from Elasticsearch and no explicit sort is set, keep ES
        // rank
        if (elasticOrderedIds != null && (sort == null || sort.isBlank())) {
            Map<Long, Integer> ranking = new HashMap<>();
            for (int i = 0; i < elasticOrderedIds.size(); i++) {
                ranking.put(elasticOrderedIds.get(i), i);
            }
            allProducts = allProducts.stream()
                    .sorted(Comparator.comparingInt(p -> ranking.getOrDefault(p.getId(), Integer.MAX_VALUE)))
                    .toList();
        }

        // For explicit sort with ES query mode, apply deterministic in-memory sorting
        // after
        // filtering to avoid relevance leakage.
        if (elasticOrderedIds != null && sort != null && !sort.isBlank()) {
            Comparator<Product> comparator = buildProductComparator(sortField, sortDesc);
            allProducts = allProducts.stream().sorted(comparator).toList();
        }

        // Convert to DTOs for caching
        List<FetchProductDTO> result = allProducts.stream()
                .map(FetchProductDTO::new)
                .toList();
        return result != null ? result : new ArrayList<>();
    }

    @Cacheable(value = "product", key = "#id", unless = "#result == null")
    public Optional<FetchProductDTO> getProductById(Long id) {
        return productRepository.findByIdWithAllDetails(id)
                .map(FetchProductDTO::new);
    }

    // Update
    @CacheEvict(value = { "products", "product" }, key = "#id", beforeInvocation = false)
    public ProductDTO updateProduct(Long id, ProductDTO productDetails) {
        return productRepository.findById(Objects.requireNonNull(id))
                .map(product -> {
                    product.setName(productDetails.getName());
                    product.setCreatedAt(productDetails.getCreatedAt());
                    Product updated = Objects.requireNonNull(productRepository.save(product));
                    productSearchEngine.indexProductById(updated.getId());
                    return entityToDto(updated);
                })
                .orElseThrow(() -> new RuntimeException("Product not found with id: " + id));
    }

    // Delete
    @CacheEvict(value = { "products", "product" }, key = "#id", beforeInvocation = true)
    public void deleteProduct(Long id) {
        productRepository.deleteById(Objects.requireNonNull(id));
        productSearchEngine.deleteProductById(id);
    }

    private Comparator<Product> buildProductComparator(String sortField, boolean desc) {
        Comparator<Product> comparator;
        switch (sortField) {
            case "price":
                comparator = Comparator.comparing(Product::getPrice,
                        Comparator.nullsLast(Comparator.naturalOrder()));
                break;
            case "name":
                comparator = Comparator.comparing(Product::getName,
                        Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));
                break;
            case "rating":
                comparator = Comparator.comparing(Product::getRating,
                        Comparator.nullsLast(Comparator.naturalOrder()));
                break;
            case "createdAt":
            default:
                comparator = Comparator.comparing(Product::getCreatedAt,
                        Comparator.nullsLast(Comparator.naturalOrder()));
                break;
        }
        return desc ? comparator.reversed() : comparator;
    }

    /**
     * Convert provided dimension value to millimeters using the provided unit.
     * Defaults to centimeters when unit is null or unrecognized.
     */
    private int convertDimensionToMm(Double value, String unit) {
        if (value == null)
            return 0;
        String u = (unit == null) ? "cm" : unit.toLowerCase();
        switch (u) {
            case "mm":
                return (int) Math.round(value);
            case "cm":
                return (int) Math.round(value * 10.0);
            case "in":
            case "inch":
            case "inches":
                return (int) Math.round(value * 25.4);
            default:
                return (int) Math.round(value * 10.0);
        }
    }
}