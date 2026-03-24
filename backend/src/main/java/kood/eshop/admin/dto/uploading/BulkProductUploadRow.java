package kood.eshop.admin.dto.uploading;

import java.math.BigDecimal;
import java.util.List;

/**
 * Represents a single product row in bulk upload
 * Supports both URL-based images (imageUrls) and filename-based references
 * (imageFilenames)
 */
public class BulkProductUploadRow {
    private String name;
    private String description;
    private BigDecimal price;
    private Integer quantity;
    private String sku;
    private Long categoryId;
    private String brand;
    private List<String> imageUrls;

    private List<String> imageFilenames; // For multipart uploads referencing file uploads

    // Dimensions and weight
    private int lengthMm;
    private int widthMm;
    private int heightMm;
    private int weightGrams;

    // Constructors
    public BulkProductUploadRow() {
    }

    public BulkProductUploadRow(String name, String description, BigDecimal price,
            Integer quantity, String sku, Long categoryId, String brand, List<String> imageUrls,
            int lengthMm, int widthMm, int heightMm, int weightGrams) {
        this.name = name;
        this.description = description;
        this.price = price;
        this.quantity = quantity;
        this.sku = sku;
        this.categoryId = categoryId;
        this.brand = brand;
        this.imageUrls = imageUrls;
        this.lengthMm = lengthMm;
        this.widthMm = widthMm;
        this.heightMm = heightMm;
        this.weightGrams = weightGrams;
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

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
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

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public List<String> getImageUrls() {
        return imageUrls;
    }

    public void setImageUrls(List<String> imageUrls) {
        this.imageUrls = imageUrls;
    }

    public List<String> getImageFilenames() {
        return imageFilenames;
    }

    public void setImageFilenames(List<String> imageFilenames) {
        this.imageFilenames = imageFilenames;
    }

    public int getLengthMm() {
        return lengthMm;
    }

    public void setLengthMm(int lengthMm) {
        this.lengthMm = lengthMm;
    }

    public int getWidthMm() {
        return widthMm;
    }

    public void setWidthMm(int widthMm) {
        this.widthMm = widthMm;
    }

    public int getHeightMm() {
        return heightMm;
    }

    public void setHeightMm(int heightMm) {
        this.heightMm = heightMm;
    }

    public int getWeightGrams() {
        return weightGrams;
    }

    public void setWeightGrams(int weightGrams) {
        this.weightGrams = weightGrams;
    }
}
