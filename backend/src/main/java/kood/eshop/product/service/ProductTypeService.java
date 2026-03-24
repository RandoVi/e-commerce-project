package kood.eshop.product.service;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;

import kood.eshop.product.dto.ProductTypeDTO;
import kood.eshop.product.entity.ProductType;
import kood.eshop.product.repository.ProductTypeRepository;
import kood.exceptions.ValidationException;

@Service
public class ProductTypeService {

    @Autowired
    private ProductTypeRepository productTypeRepository;

    // Entity to DTO conversion
    private ProductTypeDTO entityToDto(ProductType entity) {
        return new ProductTypeDTO(
                entity.getId(),
                entity.getName(),
                entity.getCreatedAt());
    }

    @CacheEvict(value = { "types", "type" }, allEntries = true)
    public ProductTypeDTO createProductType(ProductTypeDTO typeDTO) {
        if (typeDTO.getName() == null || typeDTO.getName().trim().isEmpty()) {
            throw new ValidationException(
                    Map.of("name", List.of("ProductType name is required")));
        }

        ProductType type = new ProductType(typeDTO.getName(), Instant.now());
        ProductType saved = productTypeRepository.save(type);

        return new ProductTypeDTO(saved.getId(), saved.getName(), saved.getCreatedAt());
    }

    // Get all
    @Cacheable(value = "types", key = "'all'", unless = "#result == null || #result.isEmpty()")
    public List<ProductTypeDTO> getAllProductTypes() {
        return productTypeRepository.findAll().stream()
                .map(this::entityToDto)
                .collect(Collectors.toList());
    }

    // Get by ID
    @Cacheable(value = "type", key = "#id", unless = "#result == null || !#result.isPresent()")
    public Optional<ProductTypeDTO> getProductTypeById(Long id) {
        return productTypeRepository.findById(Objects.requireNonNull(id))
                .map(this::entityToDto);
    }

    // Update
    @CacheEvict(value = { "types", "type" }, allEntries = true)
    public ProductTypeDTO updateProductType(Long id, ProductTypeDTO productTypeDetails) {
        if (productTypeDetails == null) {
            throw new IllegalArgumentException("ProductTypeDTO cannot be null");
        }
        if (productTypeDetails.getName() == null || productTypeDetails.getName().trim().isEmpty()) {
            throw new ValidationException(
                    Map.of("name", List.of("ProductType name is required")));
        }
        
        return productTypeRepository.findById(Objects.requireNonNull(id))
                .map(productType -> {
                    productType.setName(productTypeDetails.getName());
                    if (productTypeDetails.getCreatedAt() != null) {
                        productType.setCreatedAt(productTypeDetails.getCreatedAt());
                    }
                    ProductType updated = Objects.requireNonNull(productTypeRepository.save(productType));
                    return entityToDto(updated);
                })
                .orElseThrow(() -> new RuntimeException("ProductType not found with id: " + id));
    }

    // Delete
    @CacheEvict(value = { "types", "type" }, allEntries = true)
    public void deleteProductType(Long id) {
        productTypeRepository.deleteById(Objects.requireNonNull(id));
    }
}