package kood.eshop.admin.service;

import kood.eshop.admin.dto.uploading.BulkProductUploadRequest;
import kood.eshop.admin.dto.uploading.BulkProductUploadRow;
import kood.eshop.admin.dto.uploading.BulkUploadResult;
import kood.eshop.product.entity.Product;
import kood.eshop.product.entity.ProductCategory;
import kood.eshop.product.repository.ProductRepository;
import kood.eshop.product.repository.ProductCategoryRepository;
import kood.eshop.product.repository.ProductBrandRepository;
import kood.eshop.review.repository.ReviewRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SuppressWarnings("null")
@SpringBootTest
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
@DisplayName("AdminDashboardService Bulk Upload Integration Tests")
public class AdminDashboardServiceBulkUploadTest {

        @Autowired
        private AdminDashboardService adminDashboardService;

        @Autowired
        private ProductRepository productRepository;

        @Autowired
        private ProductCategoryRepository categoryRepository;

        @Autowired
        private ProductBrandRepository brandRepository;

        @Autowired
        private ReviewRepository reviewRepository;

        private ProductCategory testCategory;

        @BeforeEach
        @Transactional
        void setUp() {
                // Clean up test data in proper order to avoid FK violations
                // Reviews must be deleted first since they reference products
                reviewRepository.deleteAll();
                productRepository.deleteAll();
                brandRepository.deleteAll();
                categoryRepository.deleteAll();

                // Create test category
                testCategory = new ProductCategory();
                testCategory.setName("Test Category " + System.currentTimeMillis());
                testCategory.setCreatedAt(Instant.now());
                testCategory = categoryRepository.save(testCategory);
        }

        @AfterEach
        void tearDown() {
                // Clean up is handled by transactions and test isolation
        }

        @Test
        @DisplayName("Should process JSON bulk upload with valid products")
        void testBulkUploadJsonWithValidProducts() {
                // Arrange
                List<BulkProductUploadRow> rows = new ArrayList<>();
                rows.add(new BulkProductUploadRow(
                                "Product 1", "Description 1", new BigDecimal("29.99"),
                                100, "SKU001", testCategory.getId(), "Brand 1",
                                Arrays.asList("https://example.com/image1.jpg"),
                                100, 50, 30, 2000));
                rows.add(new BulkProductUploadRow(
                                "Product 2", "Description 2", new BigDecimal("39.99"),
                                50, "SKU002", testCategory.getId(), "Brand 2", null,
                                120, 60, 40, 2500));

                BulkProductUploadRequest request = new BulkProductUploadRequest(rows);

                // Act
                BulkUploadResult result = adminDashboardService.bulkUploadProductsJson(request);

                // Assert
                assertEquals(2, result.getTotalRows());
                assertEquals(2, result.getSuccessCount());
                assertEquals(0, result.getFailureCount());
                assertTrue(result.getResults().stream().allMatch(BulkUploadResult.RowResult::isSuccess));

                // Verify products were saved
                List<Product> products = productRepository.findAll();
                assertEquals(2, products.size());
        }

        @Test
        @DisplayName("Should handle JSON bulk upload with validation errors")
        void testBulkUploadJsonWithValidationErrors() {
                // Arrange
                List<BulkProductUploadRow> rows = new ArrayList<>();
                rows.add(new BulkProductUploadRow(
                                "Valid Product", "Description", new BigDecimal("29.99"),
                                100, "SKU001", testCategory.getId(), null, null,
                                100, 50, 30, 2000));
                rows.add(new BulkProductUploadRow(
                                "", "Description", new BigDecimal("29.99"), // Missing name
                                100, "SKU002", testCategory.getId(), null, null,
                                100, 50, 30, 2000));
                rows.add(new BulkProductUploadRow(
                                "Another Product", "Description", new BigDecimal("-10.00"), // Negative price
                                100, "SKU003", testCategory.getId(), null, null,
                                100, 50, 30, 2000));

                BulkProductUploadRequest request = new BulkProductUploadRequest(rows);

                // Act
                BulkUploadResult result = adminDashboardService.bulkUploadProductsJson(request);

                // Assert
                assertEquals(3, result.getTotalRows());
                assertEquals(1, result.getSuccessCount());
                assertEquals(2, result.getFailureCount());

                // Verify only valid product was saved
                List<Product> products = productRepository.findAll();
                assertEquals(1, products.size());
                assertEquals("Valid Product", products.get(0).getName());
        }

        @Test
        @DisplayName("Should auto-create brands during JSON bulk upload")
        void testBulkUploadJsonAutoCreatesBrands() {
                // Arrange
                List<BulkProductUploadRow> rows = new ArrayList<>();
                rows.add(new BulkProductUploadRow(
                                "Product 1", "Description", new BigDecimal("29.99"),
                                100, "SKU001", testCategory.getId(), "NewBrand1", null,
                                100, 50, 30, 2000));
                rows.add(new BulkProductUploadRow(
                                "Product 2", "Description", new BigDecimal("39.99"),
                                50, "SKU002", testCategory.getId(), "NewBrand1", null,
                                120, 60, 40, 2500));
                rows.add(new BulkProductUploadRow(
                                "Product 3", "Description", new BigDecimal("49.99"),
                                75, "SKU003", testCategory.getId(), "NewBrand2", null,
                                140, 70, 50, 3000));

                BulkProductUploadRequest request = new BulkProductUploadRequest(rows);

                // Act
                BulkUploadResult result = adminDashboardService.bulkUploadProductsJson(request);

                // Assert
                assertEquals(3, result.getSuccessCount());
                assertEquals(2, brandRepository.findAll().size()); // Should have 2 unique brands
        }

        @Test
        @Transactional
        @DisplayName("Should handle JSON bulk upload with multiple images per product")
        void testBulkUploadJsonWithMultipleImages() {
                // Arrange
                List<BulkProductUploadRow> rows = new ArrayList<>();
                rows.add(new BulkProductUploadRow(
                                "Product with Images", "Description", new BigDecimal("29.99"),
                                100, "SKU001", testCategory.getId(), null,
                                Arrays.asList(
                                                "https://example.com/image1.jpg",
                                                "https://example.com/image2.jpg",
                                                "https://example.com/image3.jpg"),
                                100, 50, 30, 2000));

                BulkProductUploadRequest request = new BulkProductUploadRequest(rows);

                // Act
                BulkUploadResult result = adminDashboardService.bulkUploadProductsJson(request);

                // Assert
                assertEquals(1, result.getSuccessCount());

                Product saved = productRepository.findAll().get(0);
                assertEquals(3, saved.getImages().size());
                assertTrue(saved.getImages().get(0).getIsPrimary());
                assertFalse(saved.getImages().get(1).getIsPrimary());
        }

        @Test
        @DisplayName("Should handle empty JSON bulk upload request")
        void testBulkUploadJsonEmpty() {
                // Arrange
                BulkProductUploadRequest request = new BulkProductUploadRequest(new ArrayList<>());

                // Act
                BulkUploadResult result = adminDashboardService.bulkUploadProductsJson(request);

                // Assert
                assertEquals(0, result.getTotalRows());
                assertEquals(0, result.getSuccessCount());
                assertEquals(0, result.getFailureCount());
        }

        @Test
        @DisplayName("Should provide detailed error messages for each failed row in JSON upload")
        void testBulkUploadJsonDetailedErrors() {
                // Arrange
                List<BulkProductUploadRow> rows = new ArrayList<>();
                rows.add(new BulkProductUploadRow(
                                null, "Description", new BigDecimal("29.99"),
                                100, "SKU001", testCategory.getId(), null, null,
                                100, 50, 30, 2000));
                rows.add(new BulkProductUploadRow(
                                "Product", "Description", new BigDecimal("29.999"),
                                100, "SKU002", testCategory.getId(), null, null,
                                100, 50, 30, 2000));

                BulkProductUploadRequest request = new BulkProductUploadRequest(rows);

                // Act
                BulkUploadResult result = adminDashboardService.bulkUploadProductsJson(request);

                // Assert
                assertEquals(2, result.getFailureCount());
                assertFalse(result.getResults().get(0).getErrorMessage().isEmpty());
                assertFalse(result.getResults().get(1).getErrorMessage().isEmpty());
                assertTrue(result.getResults().get(0).getErrorMessage().contains("name is required"));
        }
}
