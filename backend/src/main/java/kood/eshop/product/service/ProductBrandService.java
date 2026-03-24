package kood.eshop.product.service;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;

import kood.eshop.product.dto.ProductBrandDTO;
import kood.eshop.product.entity.ProductBrand;
import kood.eshop.product.repository.ProductBrandRepository;

@Service
public class ProductBrandService {

    @Autowired
    private ProductBrandRepository productBrandRepository;

    private ProductBrand dtoToEntity(ProductBrandDTO dto) {
        ProductBrand entity = new ProductBrand();
        entity.setId(dto.getId());
        entity.setName(dto.getName());
        entity.setCreatedAt(Instant.now());
        return entity;
    }

    private ProductBrandDTO entityToDto(ProductBrand entity) {
        return new ProductBrandDTO(
                entity.getId(),
                entity.getName(),
                entity.getCreatedAt());
    }

    @CacheEvict(value = { "brands", "brand" }, allEntries = true)
    public ProductBrandDTO createProductBrand(ProductBrandDTO productBrandDTO) {
        ProductBrand entity = dtoToEntity(productBrandDTO);
        ProductBrand savedEntity = productBrandRepository.save(Objects.requireNonNull(entity));
        return entityToDto(savedEntity);
    }

    @Cacheable(value = "brands", key = "'all'", unless = "#result == null || #result.isEmpty()")
    public List<ProductBrandDTO> getAllProductBrands() {
        return productBrandRepository.findAll().stream()
                .map(this::entityToDto)
                .collect(Collectors.toList());
    }

    @Cacheable(value = "brand", key = "#id", unless = "#result == null || !#result.isPresent()")
    public Optional<ProductBrandDTO> getProductBrandById(Long id) {
        return productBrandRepository.findById(Objects.requireNonNull(id))
                .map(this::entityToDto);
    }

    @CacheEvict(value = { "brands", "brand" }, allEntries = true)
    public ProductBrandDTO updateProductBrand(Long id, ProductBrandDTO productBrandDetails) {
        if (productBrandDetails == null) {
            throw new IllegalArgumentException("ProductBrandDTO cannot be null");
        }
        if (productBrandDetails.getName() == null || productBrandDetails.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("ProductBrand name cannot be null or empty");
        }
        
        return productBrandRepository.findById(Objects.requireNonNull(id))
                .map(productBrand -> {
                    productBrand.setName(productBrandDetails.getName());
                    if (productBrandDetails.getCreatedAt() != null) {
                        productBrand.setCreatedAt(productBrandDetails.getCreatedAt());
                    }
                    ProductBrand updated = Objects.requireNonNull(productBrandRepository.save(productBrand));
                    return entityToDto(updated);
                })
                .orElseThrow(() -> new RuntimeException("ProductBrand not found with id: " + id));
    }

    @CacheEvict(value = { "brands", "brand" }, allEntries = true)
    public void deleteProductBrand(Long id) {
        productBrandRepository.deleteById(Objects.requireNonNull(id));
    }
}
