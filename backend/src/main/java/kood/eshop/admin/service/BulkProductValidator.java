package kood.eshop.admin.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import kood.eshop.admin.dto.uploading.BulkProductUploadRow;

/**
 * Utility class for validating bulk product upload rows
 */
public class BulkProductValidator {

    /**
     * Validate a single product row and return error messages
     */
    public static List<String> validate(BulkProductUploadRow row, int rowNumber) {
        List<String> errors = new ArrayList<>();

        // Validate name
        if (row.getName() == null || row.getName().trim().isEmpty()) {
            errors.add("Row " + rowNumber + ": Product name is required");
        } else if (row.getName().length() > 255) {
            errors.add("Row " + rowNumber + ": Product name must not exceed 255 characters");
        }

        // Validate description
        if (row.getDescription() == null || row.getDescription().trim().isEmpty()) {
            errors.add("Row " + rowNumber + ": Product description is required");
        }

        // Validate price
        if (row.getPrice() == null) {
            errors.add("Row " + rowNumber + ": Price is required");
        } else if (row.getPrice().compareTo(BigDecimal.ZERO) < 0) {
            errors.add("Row " + rowNumber + ": Price cannot be negative");
        } else if (row.getPrice().scale() > 2) {
            errors.add("Row " + rowNumber + ": Price cannot have more than 2 decimal places");
        }

        // Validate quantity
        if (row.getQuantity() == null) {
            errors.add("Row " + rowNumber + ": Quantity is required");
        } else if (row.getQuantity() < 0) {
            errors.add("Row " + rowNumber + ": Quantity cannot be negative");
        }

        // Validate SKU
        if (row.getSku() == null || row.getSku().trim().isEmpty()) {
            errors.add("Row " + rowNumber + ": SKU is required");
        } else if (row.getSku().length() > 50) {
            errors.add("Row " + rowNumber + ": SKU must not exceed 50 characters");
        }

        // Validate category ID if provided
        if (row.getCategoryId() != null && row.getCategoryId() <= 0) {
            errors.add("Row " + rowNumber + ": Category ID must be a positive number");
        }

        // Validate brand if provided
        if (row.getBrand() != null && row.getBrand().length() > 100) {
            errors.add("Row " + rowNumber + ": Brand name must not exceed 100 characters");
        }

        // Validate dimensions and weight
        if (row.getLengthMm() <= 0 || row.getWidthMm() <= 0 || row.getHeightMm() <= 0) {
            errors.add("Row " + rowNumber + ": Length, width, and height must be positive integers");
        }
        if (row.getWeightGrams() <= 0) {
            errors.add("Row " + rowNumber + ": Weight must be a positive integer");
        }

        return errors;
    }

    /**
     * Check if a row has any validation errors
     */
    public static boolean isValid(BulkProductUploadRow row, int rowNumber) {
        return validate(row, rowNumber).isEmpty();
    }
}
