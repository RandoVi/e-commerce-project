package kood.eshop.product.service;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.LinkedHashMap;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;

import kood.eshop.product.dto.ProductCategoryDTO;
import kood.eshop.product.entity.ProductCategory;
import kood.eshop.product.repository.ProductCategoryRepository;

@Service
public class ProductCategoryService {

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProductCategoryRepository productCategoryRepository;

    private ProductCategory dtoToEntity(ProductCategoryDTO dto) {
        ProductCategory entity = new ProductCategory();
        entity.setId(dto.getId());
        entity.setName(dto.getName());
        entity.setCreatedAt(Instant.now());
        return entity;
    }

    // Entity to DTO conversion
    private ProductCategoryDTO entityToDto(ProductCategory entity) {
        return new ProductCategoryDTO(
                entity.getId(),
                entity.getName(),
                entity.getSlug(),
                entity.getcreatedAt());
    }

    // Create
    @CacheEvict(value = { "categories", "category", "category-slug" }, allEntries = true)
    public ProductCategoryDTO createProductCategory(ProductCategoryDTO productCategoryDTO) {
        ProductCategory entity = dtoToEntity(productCategoryDTO);
        ProductCategory savedEntity = productCategoryRepository.save(Objects.requireNonNull(entity));
        return entityToDto(savedEntity);
    }

    // Get all
    @Cacheable(value = "categories", key = "'all'", unless = "#result == null || #result.isEmpty()")
    public List<ProductCategoryDTO> getAllProductCategories() {
        List<?> result = productCategoryRepository.findAll().stream()
                .map(this::entityToDto)
                .collect(Collectors.toList());
        if (!result.isEmpty() && result.get(0) instanceof LinkedHashMap) {
            return result.stream()
                    .map(item -> objectMapper.convertValue(item, ProductCategoryDTO.class))
                    .collect(Collectors.toList());
        } else {
            @SuppressWarnings("unchecked")
            List<ProductCategoryDTO> safe = (List<ProductCategoryDTO>) result;
            return safe;
        }
    }

    // Get by ID
    @Cacheable(value = "category", key = "#id", unless = "#result == null")
    public Optional<ProductCategoryDTO> getProductCategoryById(Long id) {
        return productCategoryRepository.findById(Objects.requireNonNull(id))
                .map(this::entityToDto);
    }

    // Get by slug
    @Cacheable(value = "category-slug", key = "#slug", unless = "#result == null")
    public Optional<ProductCategoryDTO> getProductCategoryBySlug(String slug) {
        return productCategoryRepository.findBySlug(slug)
                .map(this::entityToDto);
    }

    // Update
    @CacheEvict(value = { "categories", "category", "category-slug" }, allEntries = true)
    public ProductCategoryDTO updateProductCategory(Long id, ProductCategoryDTO productCategoryDetails) {
        if (productCategoryDetails == null) {
            throw new IllegalArgumentException("ProductCategoryDTO cannot be null");
        }
        if (productCategoryDetails.getName() == null || productCategoryDetails.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("ProductCategory name cannot be null or empty");
        }

        return productCategoryRepository.findById(Objects.requireNonNull(id))
                .map(productCategory -> {
                    productCategory.setName(productCategoryDetails.getName());
                    if (productCategoryDetails.getCreatedAt() != null) {
                        productCategory.setCreatedAt(productCategoryDetails.getCreatedAt());
                    }
                    ProductCategory updated = Objects.requireNonNull(productCategoryRepository.save(productCategory));
                    return entityToDto(updated);
                })
                .orElseThrow(() -> new RuntimeException("ProductCategory not found with id: " + id));
    }

    // Delete
    @CacheEvict(value = { "categories", "category", "category-slug" }, allEntries = true)
    public void deleteProductCategory(Long id) {
        productCategoryRepository.deleteById(Objects.requireNonNull(id));
    }
}