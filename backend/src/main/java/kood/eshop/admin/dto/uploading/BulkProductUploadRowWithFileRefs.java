package kood.eshop.admin.dto.uploading;

import java.util.List;

/**
 * Enhanced Product Row with Image File Mapping
 * 
 * Supports referencing uploaded image files by filename instead of just URLs
 * The system will map filenames to actual uploaded file URLs
 */
public class BulkProductUploadRowWithFileRefs {
    private String name;
    private String description;
    private String price;
    private String quantity;
    private String sku;
    private String categoryId;
    private String brand;
    private List<String> imageFilenames; // References to uploaded filenames

    // Constructors
    public BulkProductUploadRowWithFileRefs() {
    }

    // Getters and Setters
    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getPrice() {
        return price;
    }

    public void setPrice(String price) {
        this.price = price;
    }

    public String getQuantity() {
        return quantity;
    }

    public void setQuantity(String quantity) {
        this.quantity = quantity;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public String getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(String categoryId) {
        this.categoryId = categoryId;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public List<String> getImageFilenames() {
        return imageFilenames;
    }

    public void setImageFilenames(List<String> imageFilenames) {
        this.imageFilenames = imageFilenames;
    }
}
