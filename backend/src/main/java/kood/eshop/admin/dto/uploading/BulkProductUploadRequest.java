package kood.eshop.admin.dto.uploading;

import java.util.List;

/**
 * Request for bulk uploading products via JSON
 */
public class BulkProductUploadRequest {
    private List<BulkProductUploadRow> products;

    public BulkProductUploadRequest() {
    }

    public BulkProductUploadRequest(List<BulkProductUploadRow> products) {
        this.products = products;
    }

    public List<BulkProductUploadRow> getProducts() {
        return products;
    }

    public void setProducts(List<BulkProductUploadRow> products) {
        this.products = products;
    }
}
