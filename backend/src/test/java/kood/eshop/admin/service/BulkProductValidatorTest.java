package kood.eshop.admin.service;

import org.junit.jupiter.api.Test;

import kood.eshop.admin.dto.uploading.BulkProductUploadRow;

import org.junit.jupiter.api.DisplayName;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("BulkProductValidator Tests")
public class BulkProductValidatorTest {

    @Test
    @DisplayName("Should validate a valid product row without errors")
    void testValidProductRow() {
        BulkProductUploadRow row = new BulkProductUploadRow(
                "Test Product", "Test Description", new BigDecimal("29.99"),
                100, "SKU001", 1L, "TestBrand", null,
                100, 50, 30, 2000);

        List<String> errors = BulkProductValidator.validate(row, 1);

        assertTrue(errors.isEmpty(), "Valid row should have no errors");
        assertTrue(BulkProductValidator.isValid(row, 1));
    }

    @Test
    @DisplayName("Should fail validation if name is missing")
    void testMissingName() {
        BulkProductUploadRow row = new BulkProductUploadRow(
                null, "Test Description", new BigDecimal("29.99"),
                100, "SKU001", 1L, "TestBrand", null,
                100, 50, 30, 2000);

        List<String> errors = BulkProductValidator.validate(row, 1);

        assertFalse(errors.isEmpty());
        assertTrue(errors.stream().anyMatch(e -> e.contains("name is required")));
    }

    @Test
    @DisplayName("Should fail validation if name exceeds 255 characters")
    void testNameTooLong() {
        String longName = "a".repeat(256);
        BulkProductUploadRow row = new BulkProductUploadRow(
                longName, "Test Description", new BigDecimal("29.99"),
                100, "SKU001", 1L, "TestBrand", null,
                100, 50, 30, 2000);

        List<String> errors = BulkProductValidator.validate(row, 1);

        assertFalse(errors.isEmpty());
        assertTrue(errors.stream().anyMatch(e -> e.contains("must not exceed 255 characters")));
    }

    @Test
    @DisplayName("Should fail validation if price is negative")
    void testNegativePrice() {
        BulkProductUploadRow row = new BulkProductUploadRow(
                "Test Product", "Test Description", new BigDecimal("-10.00"),
                100, "SKU001", 1L, "TestBrand", null,
                100, 50, 30, 2000);

        List<String> errors = BulkProductValidator.validate(row, 1);

        assertFalse(errors.isEmpty());
        assertTrue(errors.stream().anyMatch(e -> e.contains("Price cannot be negative")));
    }

    @Test
    @DisplayName("Should fail validation if price has more than 2 decimal places")
    void testPriceTooManyDecimals() {
        BulkProductUploadRow row = new BulkProductUploadRow(
                "Test Product", "Test Description", new BigDecimal("29.999"),
                100, "SKU001", 1L, "TestBrand", null,
                100, 50, 30, 2000);

        List<String> errors = BulkProductValidator.validate(row, 1);

        assertFalse(errors.isEmpty());
        assertTrue(errors.stream().anyMatch(e -> e.contains("cannot have more than 2 decimal places")));
    }

    @Test
    @DisplayName("Should fail validation if quantity is negative")
    void testNegativeQuantity() {
        BulkProductUploadRow row = new BulkProductUploadRow(
                "Test Product", "Test Description", new BigDecimal("29.99"),
                -10, "SKU001", 1L, "TestBrand", null,
                100, 50, 30, 2000);

        List<String> errors = BulkProductValidator.validate(row, 1);

        assertFalse(errors.isEmpty());
        assertTrue(errors.stream().anyMatch(e -> e.contains("Quantity cannot be negative")));
    }

    @Test
    @DisplayName("Should fail validation if SKU is missing")
    void testMissingSku() {
        BulkProductUploadRow row = new BulkProductUploadRow(
                "Test Product", "Test Description", new BigDecimal("29.99"),
                100, "", 1L, "TestBrand", null,
                100, 50, 30, 2000);

        List<String> errors = BulkProductValidator.validate(row, 1);

        assertFalse(errors.isEmpty());
        assertTrue(errors.stream().anyMatch(e -> e.contains("SKU is required")));
    }

    @Test
    @DisplayName("Should fail validation if description is missing")
    void testMissingDescription() {
        BulkProductUploadRow row = new BulkProductUploadRow(
                "Test Product", "", new BigDecimal("29.99"),
                100, "SKU001", 1L, "TestBrand", null,
                100, 50, 30, 2000);

        List<String> errors = BulkProductValidator.validate(row, 1);

        assertFalse(errors.isEmpty());
        assertTrue(errors.stream().anyMatch(e -> e.contains("description is required")));
    }

    @Test
    @DisplayName("Should validate with optional fields empty")
    void testOptionalFieldsEmpty() {
        BulkProductUploadRow row = new BulkProductUploadRow(
                "Test Product", "Test Description", new BigDecimal("29.99"),
                100, "SKU001", null, null, null,
                100, 50, 30, 2000);

        List<String> errors = BulkProductValidator.validate(row, 1);

        assertTrue(errors.isEmpty(), "Row with only required fields should be valid");
    }

    @Test
    @DisplayName("Should fail if categoryId is invalid")
    void testInvalidCategoryId() {
        BulkProductUploadRow row = new BulkProductUploadRow(
                "Test Product", "Test Description", new BigDecimal("29.99"),
                100, "SKU001", -1L, "TestBrand", null,
                100, 50, 30, 2000);

        List<String> errors = BulkProductValidator.validate(row, 1);

        assertFalse(errors.isEmpty());
        assertTrue(errors.stream().anyMatch(e -> e.contains("Category ID must be a positive number")));
    }
}
