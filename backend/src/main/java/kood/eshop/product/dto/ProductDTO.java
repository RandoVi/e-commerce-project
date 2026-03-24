package kood.eshop.product.dto;

import java.time.Instant;
import java.util.Set;

public class ProductDTO {
    private Long id;
    private String name;
    private Instant createdAt;
    private Long productBrandId;
    private Long productCategoryId;
    private Set<Long> productTypeIds;

    public ProductDTO() {
    }

    public ProductDTO(Long id, String name, Instant createdAt) {
        this.id = id;
        this.name = name;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Long getProductBrandId() {
        return productBrandId;
    }

    public void setProductBrandId(Long productBrandId) {
        this.productBrandId = productBrandId;
    }

    public Long getProductCategoryId() {
        return productCategoryId;
    }

    public void setProductCategoryId(Long productCategoryId) {
        this.productCategoryId = productCategoryId;
    }

    public Set<Long> getProductTypeIds() {
        return productTypeIds;
    }

    public void setProductTypeIds(Set<Long> productTypeIds) {
        this.productTypeIds = productTypeIds;
    }
}
