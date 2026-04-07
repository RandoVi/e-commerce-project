package kood.eshop.product.dto;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import kood.eshop.product.entity.Product;
import kood.eshop.product.entity.ProductImage;
import kood.eshop.product.entity.ProductType;

public class FetchProductDTO {
    private Long id;
    private String name;
    private Integer quantity;
    private String sku;
    private String brandName;
    private String categoryName;
    private List<String> productTypeNames;
    private BigDecimal price;
    private List<ProductImageDTO> images;
    private String description;
    private Double rating;
    private Integer reviewCount;
    private Boolean inStock;
    private WeightDTO weight;
    private DimensionsDTO dimensions;

    public FetchProductDTO() {
    }

    public FetchProductDTO(Product p) {
        this.id = p.getId();
        this.name = p.getName();
        this.quantity = p.getQuantity();
        this.sku = p.getSku();
        this.brandName = p.getProductBrand() != null ? p.getProductBrand().getName() : null;
        this.categoryName = p.getProductCategory() != null ? p.getProductCategory().getName() : null;
        this.productTypeNames = p.getProductTypes() != null
                ? p.getProductTypes().stream().map(ProductType::getName).collect(Collectors.toList())
                : Collections.emptyList();
        this.price = p.getPrice();
        this.images = p.getImages() != null
                ? p.getImages().stream()
                        .filter(Objects::nonNull)
                        .filter(image -> image.getImageUrl() != null && !image.getImageUrl().trim().isEmpty())
                        .sorted(Comparator.comparing(
                                image -> image.getDisplayOrder() == null ? Integer.MAX_VALUE
                                        : image.getDisplayOrder()))
                        .collect(Collectors.collectingAndThen(
                                Collectors.toMap(
                                        image -> image.getImageUrl().trim(),
                                        ProductImageDTO::new,
                                        (existing, ignored) -> existing,
                                        java.util.LinkedHashMap::new),
                                map -> map.values().stream().toList()))
                : Collections.emptyList();
        this.description = p.getDescription();
        this.rating = p.getRating();
        this.reviewCount = p.getReviewCount();
        this.inStock = p.getQuantity() != null && p.getQuantity() > 0;
        this.weight = p.getWeight() != null ? new WeightDTO(p.getWeight()) : null;
        this.dimensions = p.getDimensions() != null ? new DimensionsDTO(p.getDimensions()) : null;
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

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public String getBrandName() {
        return brandName;
    }

    public void setBrandName(String brandName) {
        this.brandName = brandName;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public List<String> getProductTypeNames() {
        return productTypeNames;
    }

    public void setProductTypeNames(List<String> productTypeNames) {
        this.productTypeNames = productTypeNames;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public List<ProductImageDTO> getImages() {
        return images;
    }

    public void setImages(List<ProductImageDTO> images) {
        this.images = images;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Double getRating() {
        return rating;
    }

    public void setRating(Double rating) {
        this.rating = rating;
    }

    public Integer getReviewCount() {
        return reviewCount;
    }

    public void setReviewCount(Integer reviewCount) {
        this.reviewCount = reviewCount;
    }

    public Boolean getInStock() {
        return inStock;
    }

    public void setInStock(Boolean inStock) {
        this.inStock = inStock;
    }

    public WeightDTO getWeight() {
        return weight;
    }

    public void setWeight(WeightDTO weight) {
        this.weight = weight;
    }

    public DimensionsDTO getDimensions() {
        return dimensions;
    }

    public void setDimensions(DimensionsDTO dimensions) {
        this.dimensions = dimensions;
    }

    // Nested DTO for ProductImage
    public static class ProductImageDTO {
        private Long id;
        private String imageUrl;
        private Integer displayOrder;
        private Boolean isPrimary;

        public ProductImageDTO() {
        }

        public ProductImageDTO(ProductImage image) {
            this.id = image.getId();
            this.imageUrl = image.getImageUrl();
            this.displayOrder = image.getDisplayOrder();
            this.isPrimary = image.getIsPrimary();
        }

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getImageUrl() {
            return imageUrl;
        }

        public void setImageUrl(String imageUrl) {
            this.imageUrl = imageUrl;
        }

        public Integer getDisplayOrder() {
            return displayOrder;
        }

        public void setDisplayOrder(Integer displayOrder) {
            this.displayOrder = displayOrder;
        }

        public Boolean getIsPrimary() {
            return isPrimary;
        }

        public void setIsPrimary(Boolean isPrimary) {
            this.isPrimary = isPrimary;
        }
    }

    // Nested DTO for Weight - provides both metric and imperial
    public static class WeightDTO {
        private Integer grams;
        private Double kilograms;
        private Double pounds;
        private Double ounces;

        public WeightDTO() {
        }

        public WeightDTO(kood.eshop.product.entity.Weight weight) {
            this.grams = weight.getGrams();
            this.kilograms = weight.getKilograms();
            this.pounds = weight.getPounds();
            this.ounces = weight.getOunces();
        }

        public Integer getGrams() {
            return grams;
        }

        public void setGrams(Integer grams) {
            this.grams = grams;
        }

        public Double getKilograms() {
            return kilograms;
        }

        public void setKilograms(Double kilograms) {
            this.kilograms = kilograms;
        }

        public Double getPounds() {
            return pounds;
        }

        public void setPounds(Double pounds) {
            this.pounds = pounds;
        }

        public Double getOunces() {
            return ounces;
        }

        public void setOunces(Double ounces) {
            this.ounces = ounces;
        }
    }

    // Nested DTO for Dimensions - provides both metric and imperial
    public static class DimensionsDTO {
        private Integer lengthMm;
        private Integer widthMm;
        private Integer heightMm;
        private Double lengthCm;
        private Double widthCm;
        private Double heightCm;
        private Double lengthInches;
        private Double widthInches;
        private Double heightInches;

        public DimensionsDTO() {
        }

        public DimensionsDTO(kood.eshop.product.entity.Dimensions dimensions) {
            this.lengthMm = dimensions.getLengthMm();
            this.widthMm = dimensions.getWidthMm();
            this.heightMm = dimensions.getHeightMm();
            this.lengthCm = dimensions.getLengthCm();
            this.widthCm = dimensions.getWidthCm();
            this.heightCm = dimensions.getHeightCm();
            this.lengthInches = dimensions.getLengthInches();
            this.widthInches = dimensions.getWidthInches();
            this.heightInches = dimensions.getHeightInches();
        }

        public Integer getLengthMm() {
            return lengthMm;
        }

        public void setLengthMm(Integer lengthMm) {
            this.lengthMm = lengthMm;
        }

        public Integer getWidthMm() {
            return widthMm;
        }

        public void setWidthMm(Integer widthMm) {
            this.widthMm = widthMm;
        }

        public Integer getHeightMm() {
            return heightMm;
        }

        public void setHeightMm(Integer heightMm) {
            this.heightMm = heightMm;
        }

        public Double getLengthCm() {
            return lengthCm;
        }

        public void setLengthCm(Double lengthCm) {
            this.lengthCm = lengthCm;
        }

        public Double getWidthCm() {
            return widthCm;
        }

        public void setWidthCm(Double widthCm) {
            this.widthCm = widthCm;
        }

        public Double getHeightCm() {
            return heightCm;
        }

        public void setHeightCm(Double heightCm) {
            this.heightCm = heightCm;
        }

        public Double getLengthInches() {
            return lengthInches;
        }

        public void setLengthInches(Double lengthInches) {
            this.lengthInches = lengthInches;
        }

        public Double getWidthInches() {
            return widthInches;
        }

        public void setWidthInches(Double widthInches) {
            this.widthInches = widthInches;
        }

        public Double getHeightInches() {
            return heightInches;
        }

        public void setHeightInches(Double heightInches) {
            this.heightInches = heightInches;
        }
    }
}
