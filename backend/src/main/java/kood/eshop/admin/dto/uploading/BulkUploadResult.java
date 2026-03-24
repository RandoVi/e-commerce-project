package kood.eshop.admin.dto.uploading;

import java.util.List;

/**
 * Response for bulk product upload with per-row status
 */
public class BulkUploadResult {
    private int totalRows;
    private int successCount;
    private int failureCount;
    private List<RowResult> results;

    public BulkUploadResult(int totalRows, int successCount, int failureCount, List<RowResult> results) {
        this.totalRows = totalRows;
        this.successCount = successCount;
        this.failureCount = failureCount;
        this.results = results;
    }

    // Getters
    public int getTotalRows() {
        return totalRows;
    }

    public int getSuccessCount() {
        return successCount;
    }

    public int getFailureCount() {
        return failureCount;
    }

    public List<RowResult> getResults() {
        return results;
    }

    /**
     * Individual row result with status and error details
     */
    public static class RowResult {
        private int rowNumber;
        private boolean success;
        private Long productId;
        private String productName;
        private String errorMessage;

        public RowResult(int rowNumber, boolean success, Long productId, String productName, String errorMessage) {
            this.rowNumber = rowNumber;
            this.success = success;
            this.productId = productId;
            this.productName = productName;
            this.errorMessage = errorMessage;
        }

        // Static factory methods
        public static RowResult success(int rowNumber, Long productId, String productName) {
            return new RowResult(rowNumber, true, productId, productName, null);
        }

        public static RowResult failure(int rowNumber, String productName, String errorMessage) {
            return new RowResult(rowNumber, false, null, productName, errorMessage);
        }

        // Getters
        public int getRowNumber() {
            return rowNumber;
        }

        public boolean isSuccess() {
            return success;
        }

        public Long getProductId() {
            return productId;
        }

        public String getProductName() {
            return productName;
        }

        public String getErrorMessage() {
            return errorMessage;
        }
    }
}
