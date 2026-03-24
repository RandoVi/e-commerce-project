package kood.eshop.product.dto;

import java.util.List;

public class ProductSuggestionDTO {
    private Long id;
    private String name;
    private String brand;
    private String category; // display name
    private String categorySlug; // slug for navigation
    private List<String> types;
    private String matchType; // "product", "brand", "category", "type"

    public ProductSuggestionDTO(Long id, String name, String brand, String category, String categorySlug,
            List<String> types,
            String matchType) {
        this.id = id;
        this.name = name;
        this.brand = brand;
        this.category = category;
        this.categorySlug = categorySlug;
        this.types = types;
        this.matchType = matchType;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getBrand() {
        return brand;
    }

    public String getCategory() {
        return category;
    }

    public String getCategorySlug() {
        return categorySlug;
    }

    public List<String> getTypes() {
        return types;
    }

    public String getMatchType() {
        return matchType;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public void setCategorySlug(String categorySlug) {
        this.categorySlug = categorySlug;
    }

    public void setTypes(List<String> types) {
        this.types = types;
    }

    public void setMatchType(String matchType) {
        this.matchType = matchType;
    }
}
