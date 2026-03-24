package kood.eshop.admin.dto.uploading;

import java.util.List;
import java.util.Map;

/**
 * Multipart Bulk Upload Request with File Support
 * 
 * Allows uploading both product data (JSON/CSV) and image files together
 * Maps image filenames to products for proper association
 */
public class BulkUploadWithFilesRequest {
    private String format; // "json" or "csv"
    private List<BulkProductUploadRow> products; // For JSON or parsed CSV
    private String csvContent; // Raw CSV content if provided
    private Map<String, String> filenameToProductMap; // Maps image filenames to product SKUs

    // Constructors
    public BulkUploadWithFilesRequest() {
    }

    public BulkUploadWithFilesRequest(String format, List<BulkProductUploadRow> products) {
        this.format = format;
        this.products = products;
    }

    public BulkUploadWithFilesRequest(String format, String csvContent) {
        this.format = format;
        this.csvContent = csvContent;
    }

    // Getters and Setters
    public String getFormat() {
        return format;
    }

    public void setFormat(String format) {
        this.format = format;
    }

    public List<BulkProductUploadRow> getProducts() {
        return products;
    }

    public void setProducts(List<BulkProductUploadRow> products) {
        this.products = products;
    }

    public String getCsvContent() {
        return csvContent;
    }

    public void setCsvContent(String csvContent) {
        this.csvContent = csvContent;
    }

    public Map<String, String> getFilenameToProductMap() {
        return filenameToProductMap;
    }

    public void setFilenameToProductMap(Map<String, String> filenameToProductMap) {
        this.filenameToProductMap = filenameToProductMap;
    }
}
