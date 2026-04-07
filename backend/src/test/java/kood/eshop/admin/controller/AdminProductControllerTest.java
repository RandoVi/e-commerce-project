package kood.eshop.admin.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.web.multipart.MultipartFile;

import kood.eshop.admin.dto.AdminProductDTO;
import kood.eshop.admin.dto.CreateProductRequest;
import kood.eshop.common.dto.PaginatedResponse;
import kood.eshop.admin.dto.UpdateProductRequest;
import kood.eshop.admin.dto.uploading.BulkProductUploadRequest;
import kood.eshop.admin.dto.uploading.BulkUploadResult;
import kood.eshop.admin.service.AdminDashboardService;
import kood.eshop.admin.service.BulkUploadWithFilesService;
import kood.eshop.upload.service.FileUploadService;

/**
 * Unit tests for AdminProductController
 * Tests all product management endpoints with various scenarios
 */
@SuppressWarnings("null")
@DisplayName("Admin Product Controller Tests")
class AdminProductControllerTest {

        @Mock
        private AdminDashboardService adminService;

        @Mock
        private FileUploadService fileUploadService;

        @Mock
        private BulkUploadWithFilesService bulkUploadWithFilesService;

        @InjectMocks
        private AdminProductController controller;

        private AdminProductDTO testProduct;
        private CreateProductRequest createRequest;
        private UpdateProductRequest updateRequest;
        private Instant now;

        @BeforeEach
        void setUp() {
                MockitoAnnotations.openMocks(this);

                now = Instant.now();

                // Create test product DTO
                testProduct = new AdminProductDTO(
                                1L,
                                "Test Product",
                                "Test Description",
                                BigDecimal.valueOf(99.99),
                                10,
                                "SKU-001",
                                1L,
                                "Electronics",
                                2L,
                                "Test Brand",
                                List.of(11L),
                                List.of("Standard"),
                                List.of("https://example.com/image1.jpg"),
                                true,
                                now,
                                now);

                // Create test request
                createRequest = new CreateProductRequest(
                                "Test Product",
                                "Test Description",
                                BigDecimal.valueOf(99.99),
                                10,
                                "SKU-001",
                                1L,
                                List.of(11L),
                                "Test Brand",
                                new ArrayList<>(),
                                100,
                                50,
                                30,
                                2000);

                updateRequest = new UpdateProductRequest(
                                "Updated Product",
                                "Updated Description",
                                BigDecimal.valueOf(149.99),
                                20,
                                "SKU-001-UPDATED",
                                "Test Brand",
                                1L,
                                List.of(11L),
                                List.of("https://example.com/image1.jpg"),
                                true,
                                100,
                                50,
                                30,
                                2000);
        }

        // ==================== GET PRODUCTS ====================

        @Test
        @DisplayName("GET /api/admin/products - Should return list of products with pagination")
        @WithMockUser(roles = "ADMIN")
        void getAllProducts_Success() {
                // Arrange
                List<AdminProductDTO> products = List.of(testProduct);
                PaginatedResponse<AdminProductDTO> response = new PaginatedResponse<>(
                                products, 0, 10, 1, 1, true, true);
                when(adminService.getAllProducts(0, 10, null, null))
                                .thenReturn(response);

                // Act
                ResponseEntity<PaginatedResponse<AdminProductDTO>> result = controller.getAllProducts(0, 10, null,
                                null);

                // Assert
                assertEquals(HttpStatus.OK, result.getStatusCode());
                assertNotNull(result.getBody());
                assertEquals(1, result.getBody().content().size());
                assertEquals("Test Product", result.getBody().content().get(0).name());
                verify(adminService).getAllProducts(0, 10, null, null);
        }

        @Test
        @DisplayName("GET /api/admin/products - Should filter by search term")
        @WithMockUser(roles = "ADMIN")
        void getAllProducts_WithSearch() {
                // Arrange
                List<AdminProductDTO> products = List.of(testProduct);
                PaginatedResponse<AdminProductDTO> response = new PaginatedResponse<>(
                                products, 0, 10, 1, 1, true, true);
                when(adminService.getAllProducts(0, 10, "Test", null))
                                .thenReturn(response);

                // Act
                ResponseEntity<PaginatedResponse<AdminProductDTO>> result = controller.getAllProducts(0, 10, "Test",
                                null);

                // Assert
                assertEquals(HttpStatus.OK, result.getStatusCode());
                assertNotNull(result.getBody());
                verify(adminService).getAllProducts(0, 10, "Test", null);
        }

        @Test
        @DisplayName("GET /api/admin/products - Should filter by category")
        @WithMockUser(roles = "ADMIN")
        void getAllProducts_WithCategoryFilter() {
                // Arrange
                List<AdminProductDTO> products = List.of(testProduct);
                PaginatedResponse<AdminProductDTO> response = new PaginatedResponse<>(
                                products, 0, 10, 1, 1, true, true);
                when(adminService.getAllProducts(0, 10, null, 1L))
                                .thenReturn(response);

                // Act
                ResponseEntity<PaginatedResponse<AdminProductDTO>> result = controller.getAllProducts(0, 10, null, 1L);

                // Assert
                assertEquals(HttpStatus.OK, result.getStatusCode());
                assertNotNull(result.getBody());
                assertEquals(1, result.getBody().content().size());
                verify(adminService).getAllProducts(0, 10, null, 1L);
        }

        @Test
        @DisplayName("GET /api/admin/products - Should return empty list when no products")
        @WithMockUser(roles = "ADMIN")
        void getAllProducts_EmptyList() {
                // Arrange
                PaginatedResponse<AdminProductDTO> response = new PaginatedResponse<>(
                                Collections.emptyList(), 0, 10, 0, 0, true, true);
                when(adminService.getAllProducts(0, 10, null, null))
                                .thenReturn(response);

                // Act
                ResponseEntity<PaginatedResponse<AdminProductDTO>> result = controller.getAllProducts(0, 10, null,
                                null);

                // Assert
                assertEquals(HttpStatus.OK, result.getStatusCode());
                assertNotNull(result.getBody());
                assertTrue(result.getBody().content().isEmpty());
        }

        // ==================== CREATE PRODUCT ====================

        @Test
        @DisplayName("POST /api/admin/products - Should create product from JSON request")
        @WithMockUser(roles = "ADMIN")
        void createProduct_Success() {
                // Arrange
                when(adminService.createProduct(any(CreateProductRequest.class)))
                                .thenReturn(testProduct);

                // Act
                ResponseEntity<AdminProductDTO> result = controller.createProduct(createRequest);

                // Assert
                assertEquals(HttpStatus.OK, result.getStatusCode());
                assertNotNull(result.getBody());
                assertEquals("Test Product", result.getBody().name());
                assertEquals(BigDecimal.valueOf(99.99), result.getBody().price());
                verify(adminService).createProduct(any(CreateProductRequest.class));
        }

        @Test
        @DisplayName("POST /api/admin/products/with-images - Should create product with image upload")
        @WithMockUser(roles = "ADMIN")
        void createProductWithImages_Success() throws Exception {
                // Arrange
                MultipartFile mockFile = mock(MultipartFile.class);
                List<MultipartFile> files = List.of(mockFile);
                List<String> uploadedUrls = List.of("https://example.com/uploaded-image.jpg");

                when(fileUploadService.uploadFiles(files)).thenReturn(uploadedUrls);
                when(adminService.createProduct(any(CreateProductRequest.class)))
                                .thenReturn(testProduct);

                // Act
                ResponseEntity<?> result = controller.createProductWithImages(
                                "Test Product",
                                "Test Description",
                                BigDecimal.valueOf(99.99),
                                10,
                                "SKU-001",
                                1L,
                                List.of(11L),
                                "Test Brand",
                                100,
                                50,
                                30,
                                2000,
                                files);

                // Assert
                assertEquals(HttpStatus.OK, result.getStatusCode());
                assertNotNull(result.getBody());
                verify(fileUploadService).uploadFiles(files);
                verify(adminService).createProduct(any(CreateProductRequest.class));
        }

        @Test
        @DisplayName("POST /api/admin/products/with-images - Should handle empty image list")
        @WithMockUser(roles = "ADMIN")
        void createProductWithImages_NoImages() throws Exception {
                // Arrange
                when(adminService.createProduct(any(CreateProductRequest.class)))
                                .thenReturn(testProduct);

                // Act
                ResponseEntity<?> result = controller.createProductWithImages(
                                "Test Product",
                                "Test Description",
                                BigDecimal.valueOf(99.99),
                                10,
                                "SKU-001",
                                1L,
                                List.of(11L),
                                "Test Brand",
                                100,
                                50,
                                30,
                                2000,
                                Collections.emptyList());

                // Assert
                assertEquals(HttpStatus.OK, result.getStatusCode());
                verify(fileUploadService, never()).uploadFiles(anyList());
                verify(adminService).createProduct(any(CreateProductRequest.class));
        }

        @Test
        @DisplayName("POST /api/admin/products/with-images - Should handle image upload failure")
        @WithMockUser(roles = "ADMIN")
        void createProductWithImages_UploadFails() throws Exception {
                // Arrange
                MultipartFile mockFile = mock(MultipartFile.class);
                List<MultipartFile> files = List.of(mockFile);

                when(fileUploadService.uploadFiles(files))
                                .thenThrow(new RuntimeException("Upload failed"));

                // Act
                ResponseEntity<?> result = controller.createProductWithImages(
                                "Test Product",
                                "Test Description",
                                BigDecimal.valueOf(99.99),
                                10,
                                "SKU-001",
                                1L,
                                List.of(11L),
                                "Test Brand",
                                100,
                                50,
                                30,
                                2000,
                                files);

                // Assert
                assertEquals(HttpStatus.BAD_REQUEST, result.getStatusCode());
                assertTrue(result.getBody().toString().contains("Product creation failed"));
        }

        // ==================== UPDATE PRODUCT ====================

        @Test
        @DisplayName("PUT /api/admin/products/{id} - Should update product")
        @WithMockUser(roles = "ADMIN")
        void updateProduct_Success() {
                // Arrange
                AdminProductDTO updatedProduct = new AdminProductDTO(
                                1L,
                                "Updated Product",
                                "Updated Description",
                                BigDecimal.valueOf(149.99),
                                20,
                                "SKU-001-UPDATED",
                                1L,
                                "Electronics",
                                2L,
                                "Test Brand",
                                List.of(11L),
                                List.of("Standard"),
                                testProduct.imageUrls(),
                                true,
                                now,
                                now);

                when(adminService.updateProduct(1L, updateRequest))
                                .thenReturn(updatedProduct);

                // Act
                ResponseEntity<AdminProductDTO> result = controller.updateProduct(1L, updateRequest);

                // Assert
                assertEquals(HttpStatus.OK, result.getStatusCode());
                assertNotNull(result.getBody());
                assertEquals("Updated Product", result.getBody().name());
                assertEquals(BigDecimal.valueOf(149.99), result.getBody().price());
                verify(adminService).updateProduct(1L, updateRequest);
        }

        @Test
        @DisplayName("PUT /api/admin/products/{id}/with-images - Should update product with images")
        @WithMockUser(roles = "ADMIN")
        void updateProductWithImages_Success() throws Exception {
                // Arrange
                MultipartFile mockFile = mock(MultipartFile.class);
                List<MultipartFile> newImages = List.of(mockFile);
                List<String> existingUrls = List.of("https://example.com/existing.jpg");
                List<String> uploadedUrls = List.of("https://example.com/new-image.jpg");

                when(fileUploadService.uploadFiles(newImages)).thenReturn(uploadedUrls);

                AdminProductDTO updatedProduct = new AdminProductDTO(
                                1L,
                                "Updated Product",
                                "Updated Description",
                                BigDecimal.valueOf(149.99),
                                20,
                                "SKU-001-UPDATED",
                                1L,
                                "Electronics",
                                2L,
                                "Test Brand",
                                List.of(11L),
                                List.of("Standard"),
                                List.of("https://example.com/existing.jpg", "https://example.com/new-image.jpg"),
                                true,
                                now,
                                now);

                when(adminService.updateProduct(eq(1L), any(UpdateProductRequest.class)))
                                .thenReturn(updatedProduct);

                // Act
                ResponseEntity<?> result = controller.updateProductWithImages(
                                1L,
                                "Updated Product",
                                "Updated Description",
                                BigDecimal.valueOf(149.99),
                                20,
                                "SKU-001-UPDATED",
                                1L,
                                List.of(11L),
                                "Test Brand",
                                true,
                                100,
                                50,
                                30,
                                2000,
                                existingUrls,
                                newImages);

                // Assert
                assertEquals(HttpStatus.OK, result.getStatusCode());
                assertNotNull(result.getBody());
                verify(fileUploadService).uploadFiles(newImages);
                verify(adminService).updateProduct(eq(1L), any(UpdateProductRequest.class));
        }

        @Test
        @DisplayName("PUT /api/admin/products/{id}/with-images - Should handle only existing images")
        @WithMockUser(roles = "ADMIN")
        void updateProductWithImages_OnlyExisting() throws Exception {
                // Arrange
                List<String> existingUrls = List.of("https://example.com/existing.jpg");

                AdminProductDTO updatedProduct = new AdminProductDTO(
                                1L,
                                "Updated Product",
                                "Updated Description",
                                BigDecimal.valueOf(149.99),
                                20,
                                "SKU-001-UPDATED",
                                1L,
                                "Electronics",
                                2L,
                                "Test Brand",
                                List.of(11L),
                                List.of("Standard"),
                                existingUrls,
                                true,
                                now,
                                now);

                when(adminService.updateProduct(eq(1L), any(UpdateProductRequest.class)))
                                .thenReturn(updatedProduct);

                // Act
                ResponseEntity<?> result = controller.updateProductWithImages(
                                1L,
                                "Updated Product",
                                "Updated Description",
                                BigDecimal.valueOf(149.99),
                                20,
                                "SKU-001-UPDATED",
                                1L,
                                List.of(11L),
                                "Test Brand",
                                true,
                                100,
                                50,
                                30,
                                2000,
                                existingUrls,
                                null);

                // Assert
                assertEquals(HttpStatus.OK, result.getStatusCode());
                verify(fileUploadService, never()).uploadFiles(anyList());
        }

        @Test
        @DisplayName("PUT /api/admin/products/{id}/with-images - Should handle update failure")
        @WithMockUser(roles = "ADMIN")
        void updateProductWithImages_UpdateFails() throws Exception {
                // Arrange
                when(adminService.updateProduct(eq(1L), any(UpdateProductRequest.class)))
                                .thenThrow(new RuntimeException("Product not found"));

                // Act
                ResponseEntity<?> result = controller.updateProductWithImages(
                                1L,
                                "Updated Product",
                                "Updated Description",
                                BigDecimal.valueOf(149.99),
                                20,
                                "SKU-001-UPDATED",
                                1L,
                                List.of(11L),
                                "Test Brand",
                                true,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null);

                // Assert
                assertEquals(HttpStatus.BAD_REQUEST, result.getStatusCode());
                assertTrue(result.getBody().toString().contains("Product update failed"));
        }

        // ==================== DELETE PRODUCT ====================

        @Test
        @DisplayName("DELETE /api/admin/products/{id} - Should delete product")
        @WithMockUser(roles = "ADMIN")
        void deleteProduct_Success() {
                // Arrange
                doNothing().when(adminService).deleteProduct(1L);

                // Act
                ResponseEntity<?> result = controller.deleteProduct(1L);

                // Assert
                assertEquals(HttpStatus.OK, result.getStatusCode());
                verify(adminService).deleteProduct(1L);
        }

        @Test
        @DisplayName("DELETE /api/admin/products/{id} - Should handle delete failure")
        @WithMockUser(roles = "ADMIN")
        void deleteProduct_NotFound() {
                // Arrange
                doThrow(new RuntimeException("Product not found"))
                                .when(adminService).deleteProduct(999L);

                // Act
                ResponseEntity<?> response = controller.deleteProduct(999L);

                // Assert
                assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
                verify(adminService).deleteProduct(999L);
        }

        // ==================== BULK UPLOAD ====================

        @Test
        @DisplayName("POST /api/admin/products/bulk-upload-csv - Should upload CSV file")
        @WithMockUser(roles = "ADMIN")
        void bulkUploadCsv_Success() throws Exception {
                // Arrange
                MultipartFile csvFile = mock(MultipartFile.class);
                when(csvFile.isEmpty()).thenReturn(false);
                when(csvFile.getOriginalFilename()).thenReturn("products.csv");
                List<BulkUploadResult.RowResult> rowResults = List.of(
                                BulkUploadResult.RowResult.success(1, 1L, "Product 1"),
                                BulkUploadResult.RowResult.success(2, 2L, "Product 2"),
                                BulkUploadResult.RowResult.success(3, 3L, "Product 3"),
                                BulkUploadResult.RowResult.success(4, 4L, "Product 4"),
                                BulkUploadResult.RowResult.success(5, 5L, "Product 5"));
                BulkUploadResult result = new BulkUploadResult(
                                5, 5, 0, rowResults);

                when(adminService.bulkUploadProductsCsv(csvFile)).thenReturn(result);

                // Act
                ResponseEntity<BulkUploadResult> response = controller.bulkUploadCsv(csvFile);

                // Assert
                assertEquals(HttpStatus.OK, response.getStatusCode());
                assertNotNull(response.getBody());
                assertEquals(5, response.getBody().getSuccessCount());
                assertEquals(0, response.getBody().getFailureCount());
                verify(adminService).bulkUploadProductsCsv(csvFile);
        }

        @Test
        @DisplayName("POST /api/admin/products/bulk-upload-csv - Should handle CSV with errors")
        @WithMockUser(roles = "ADMIN")
        void bulkUploadCsv_WithErrors() throws Exception {
                // Arrange
                MultipartFile csvFile = mock(MultipartFile.class);
                when(csvFile.isEmpty()).thenReturn(false);
                when(csvFile.getOriginalFilename()).thenReturn("products.csv");
                List<BulkUploadResult.RowResult> rowResults = List.of(
                                BulkUploadResult.RowResult.success(1, 1L, "Product 1"),
                                BulkUploadResult.RowResult.success(2, 2L, "Product 2"),
                                BulkUploadResult.RowResult.success(4, 4L, "Product 4"),
                                BulkUploadResult.RowResult.success(5, 5L, "Product 5"),
                                BulkUploadResult.RowResult.failure(3, "Product 3", "Invalid price"));
                BulkUploadResult result = new BulkUploadResult(
                                5, 4, 1, rowResults);

                when(adminService.bulkUploadProductsCsv(csvFile)).thenReturn(result);

                // Act
                ResponseEntity<BulkUploadResult> response = controller.bulkUploadCsv(csvFile);

                // Assert
                assertEquals(HttpStatus.OK, response.getStatusCode());
                assertNotNull(response.getBody());
                assertEquals(4, response.getBody().getSuccessCount());
                assertEquals(1, response.getBody().getFailureCount());
                assertEquals(5, response.getBody().getResults().size());
        }

        @Test
        @DisplayName("POST /api/admin/products/bulk-upload-csv - Should handle upload exception")
        @WithMockUser(roles = "ADMIN")
        void bulkUploadCsv_Exception() throws Exception {
                // Arrange
                MultipartFile csvFile = mock(MultipartFile.class);
                when(csvFile.isEmpty()).thenReturn(false);
                when(csvFile.getOriginalFilename()).thenReturn("products.csv");
                when(adminService.bulkUploadProductsCsv(csvFile))
                                .thenThrow(new RuntimeException("File read error"));

                // Act
                ResponseEntity<BulkUploadResult> response = controller.bulkUploadCsv(csvFile);

                // Assert
                assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
                assertNull(response.getBody());
        }

        @Test
        @DisplayName("POST /api/admin/products/bulk-upload-json - Should upload JSON products")
        @WithMockUser(roles = "ADMIN")
        void bulkUploadJson_Success() {
                // Arrange
                BulkProductUploadRequest request = mock(BulkProductUploadRequest.class);
                List<BulkUploadResult.RowResult> rowResults = new ArrayList<>();
                for (int i = 1; i <= 10; i++) {
                        rowResults.add(BulkUploadResult.RowResult.success(i, (long) i, "Product " + i));
                }
                BulkUploadResult result = new BulkUploadResult(
                                10, 10, 0, rowResults);

                when(adminService.bulkUploadProductsJson(request)).thenReturn(result);

                // Act
                ResponseEntity<BulkUploadResult> response = controller.bulkUploadJson(request);

                // Assert
                assertEquals(HttpStatus.OK, response.getStatusCode());
                assertNotNull(response.getBody());
                assertEquals(10, response.getBody().getSuccessCount());
                assertEquals(0, response.getBody().getFailureCount());
                verify(adminService).bulkUploadProductsJson(request);
        }

        @Test
        @DisplayName("POST /api/admin/products/bulk-upload-json - Should handle JSON with validation errors")
        @WithMockUser(roles = "ADMIN")
        void bulkUploadJson_ValidationErrors() {
                // Arrange
                BulkProductUploadRequest request = mock(BulkProductUploadRequest.class);
                List<BulkUploadResult.RowResult> rowResults = new ArrayList<>();
                for (int i = 1; i <= 8; i++) {
                        rowResults.add(BulkUploadResult.RowResult.success(i, (long) i, "Product " + i));
                }
                rowResults.add(BulkUploadResult.RowResult.failure(9, "Product 9", "Missing required field 'name'"));
                rowResults.add(BulkUploadResult.RowResult.failure(10, "Product 10", "Price must be positive"));

                BulkUploadResult result = new BulkUploadResult(
                                10, 8, 2, rowResults);

                when(adminService.bulkUploadProductsJson(request)).thenReturn(result);

                // Act
                ResponseEntity<BulkUploadResult> response = controller.bulkUploadJson(request);

                // Assert
                assertEquals(HttpStatus.OK, response.getStatusCode());
                assertNotNull(response.getBody());
                assertEquals(8, response.getBody().getSuccessCount());
                assertEquals(2, response.getBody().getFailureCount());
                assertEquals(10, response.getBody().getResults().size());
        }

        @Test
        @DisplayName("POST /api/admin/products/bulk-upload-json - Should handle JSON parsing exception")
        @WithMockUser(roles = "ADMIN")
        void bulkUploadJson_Exception() {
                // Arrange
                BulkProductUploadRequest request = mock(BulkProductUploadRequest.class);
                when(adminService.bulkUploadProductsJson(request))
                                .thenThrow(new RuntimeException("Invalid JSON format"));

                // Act
                ResponseEntity<BulkUploadResult> response = controller.bulkUploadJson(request);

                // Assert
                assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
                assertNull(response.getBody());
        }

        @Test
        @DisplayName("POST /api/admin/products/bulk-upload - Should upload via legacy endpoint")
        @WithMockUser(roles = "ADMIN")
        void bulkUpload_Success() throws Exception {
                // Arrange
                MultipartFile csvFile = mock(MultipartFile.class);
                List<BulkUploadResult.RowResult> rowResults = List.of(
                                BulkUploadResult.RowResult.success(1, 1L, "Product 1"),
                                BulkUploadResult.RowResult.success(2, 2L, "Product 2"),
                                BulkUploadResult.RowResult.success(3, 3L, "Product 3"),
                                BulkUploadResult.RowResult.success(4, 4L, "Product 4"),
                                BulkUploadResult.RowResult.success(5, 5L, "Product 5"));
                BulkUploadResult result = new BulkUploadResult(
                                5, 5, 0, rowResults);

                when(adminService.bulkUploadProductsCsv(csvFile)).thenReturn(result);

                // Act
                ResponseEntity<?> response = controller.bulkUpload(csvFile);

                // Assert
                assertEquals(HttpStatus.OK, response.getStatusCode());
                assertNotNull(response.getBody());
                verify(adminService).bulkUploadProductsCsv(csvFile);
        }

        // ==================== BULK UPLOAD WITH FILES (MULTIPART) ====================

        @Test
        @DisplayName("POST /api/admin/products/bulk-upload-json-with-files - Should upload JSON with image files")
        @WithMockUser(roles = "ADMIN")
        void bulkUploadJsonWithFiles_Success() throws Exception {
                // Arrange
                MultipartFile imageFile1 = mock(MultipartFile.class);
                MultipartFile imageFile2 = mock(MultipartFile.class);
                List<MultipartFile> imageFiles = List.of(imageFile1, imageFile2);

                String productsJson = """
                                {
                                  "products": [
                                    {
                                      "name": "Wireless Headphones",
                                      "description": "Premium headphones",
                                      "price": "129.99",
                                      "quantity": "50",
                                      "sku": "WBH-001",
                                      "categoryId": "1",
                                      "brand": "AudioPro",
                                      "imageFilenames": ["headphones1.jpg", "headphones2.jpg"]
                                    },
                                    {
                                      "name": "Gaming Mouse",
                                      "description": "Precision gaming mouse",
                                      "price": "59.99",
                                      "quantity": "100",
                                      "sku": "MOU-GAM-001",
                                      "categoryId": "1",
                                      "brand": "LogiTech",
                                      "imageFilenames": ["mouse.jpg"]
                                    }
                                  ]
                                }
                                """;

                List<BulkUploadResult.RowResult> rowResults = List.of(
                                BulkUploadResult.RowResult.success(1, 1L, "Wireless Headphones"),
                                BulkUploadResult.RowResult.success(2, 2L, "Gaming Mouse"));
                BulkUploadResult result = new BulkUploadResult(
                                2, 2, 0, rowResults);

                when(bulkUploadWithFilesService.bulkUploadJsonWithFiles(eq(productsJson), anyList()))
                                .thenReturn(result);

                // Act
                ResponseEntity<?> response = controller.bulkUploadJsonWithFiles(productsJson, imageFiles);

                // Assert
                assertEquals(HttpStatus.OK, response.getStatusCode());
                assertNotNull(response.getBody());
                verify(bulkUploadWithFilesService).bulkUploadJsonWithFiles(eq(productsJson), anyList());
        }

        @Test
        @DisplayName("POST /api/admin/products/bulk-upload-json-with-files - Should handle empty image list")
        @WithMockUser(roles = "ADMIN")
        void bulkUploadJsonWithFiles_NoImages() throws Exception {
                // Arrange
                String productsJson = """
                                {
                                  "products": [
                                    {
                                      "name": "Wireless Headphones",
                                      "description": "Premium headphones",
                                      "price": "129.99",
                                      "quantity": "50",
                                      "sku": "WBH-001",
                                      "categoryId": "1",
                                      "brand": "AudioPro",
                                      "imageFilenames": []
                                    }
                                  ]
                                }
                                """;

                List<BulkUploadResult.RowResult> rowResults = List.of(
                                BulkUploadResult.RowResult.success(1, 1L, "Wireless Headphones"));
                BulkUploadResult result = new BulkUploadResult(1, 1, 0, rowResults);

                when(bulkUploadWithFilesService.bulkUploadJsonWithFiles(eq(productsJson), anyList()))
                                .thenReturn(result);

                // Act
                ResponseEntity<?> response = controller.bulkUploadJsonWithFiles(productsJson, Collections.emptyList());

                // Assert
                assertEquals(HttpStatus.OK, response.getStatusCode());
                assertNotNull(response.getBody());
                verify(bulkUploadWithFilesService).bulkUploadJsonWithFiles(eq(productsJson), anyList());
        }

        @Test
        @DisplayName("POST /api/admin/products/bulk-upload-json-with-files - Should handle invalid JSON")
        @WithMockUser(roles = "ADMIN")
        void bulkUploadJsonWithFiles_InvalidJson() throws Exception {
                // Arrange
                String invalidJson = "{ invalid json }";
                List<MultipartFile> imageFiles = List.of(mock(MultipartFile.class));

                when(bulkUploadWithFilesService.bulkUploadJsonWithFiles(eq(invalidJson), anyList()))
                                .thenThrow(new IllegalArgumentException("Invalid JSON format"));

                // Act
                ResponseEntity<?> response = controller.bulkUploadJsonWithFiles(invalidJson, imageFiles);

                // Assert
                assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
                verify(bulkUploadWithFilesService).bulkUploadJsonWithFiles(eq(invalidJson), anyList());
        }

        @Test
        @DisplayName("POST /api/admin/products/bulk-upload-json-with-files - Should handle missing required fields")
        @WithMockUser(roles = "ADMIN")
        void bulkUploadJsonWithFiles_MissingFields() throws Exception {
                // Arrange
                String productsJson = """
                                {
                                  "products": [
                                    {
                                      "description": "No name field",
                                      "price": "129.99",
                                      "quantity": "50"
                                    }
                                  ]
                                }
                                """;

                List<BulkUploadResult.RowResult> rowResults = List.of(
                                BulkUploadResult.RowResult.failure(1, "Unknown", "Missing required field 'name'"));
                BulkUploadResult result = new BulkUploadResult(1, 0, 1, rowResults);

                when(bulkUploadWithFilesService.bulkUploadJsonWithFiles(eq(productsJson), anyList()))
                                .thenReturn(result);

                // Act
                ResponseEntity<?> response = controller.bulkUploadJsonWithFiles(productsJson, Collections.emptyList());

                // Assert
                assertEquals(HttpStatus.OK, response.getStatusCode());
                assertNotNull(response.getBody());
                verify(bulkUploadWithFilesService).bulkUploadJsonWithFiles(eq(productsJson), anyList());
        }

        @Test
        @DisplayName("POST /api/admin/products/bulk-upload-json-with-files - Should handle multiple images per product")
        @WithMockUser(roles = "ADMIN")
        void bulkUploadJsonWithFiles_MultipleImages() throws Exception {
                // Arrange
                List<MultipartFile> imageFiles = List.of(
                                mock(MultipartFile.class),
                                mock(MultipartFile.class),
                                mock(MultipartFile.class));

                String productsJson = """
                                {
                                  "products": [
                                    {
                                      "name": "Product with many images",
                                      "description": "Has 3 images",
                                      "price": "199.99",
                                      "quantity": "25",
                                      "sku": "MULTI-IMG-001",
                                      "categoryId": "1",
                                      "brand": "TestBrand",
                                      "imageFilenames": ["image1.jpg", "image2.jpg", "image3.jpg"]
                                    }
                                  ]
                                }
                                """;

                List<BulkUploadResult.RowResult> rowResults = List.of(
                                BulkUploadResult.RowResult.success(1, 1L, "Product with many images"));
                BulkUploadResult result = new BulkUploadResult(1, 1, 0, rowResults);

                when(bulkUploadWithFilesService.bulkUploadJsonWithFiles(eq(productsJson), anyList()))
                                .thenReturn(result);

                // Act
                ResponseEntity<?> response = controller.bulkUploadJsonWithFiles(productsJson, imageFiles);

                // Assert
                assertEquals(HttpStatus.OK, response.getStatusCode());
                assertNotNull(response.getBody());
                verify(bulkUploadWithFilesService).bulkUploadJsonWithFiles(eq(productsJson), anyList());
        }

        @Test
        @DisplayName("POST /api/admin/products/bulk-upload-csv-with-files - Should upload CSV with image files")
        @WithMockUser(roles = "ADMIN")
        void bulkUploadCsvWithFiles_Success() throws Exception {
                // Arrange
                MultipartFile csvFile = mock(MultipartFile.class);
                when(csvFile.isEmpty()).thenReturn(false);
                when(csvFile.getOriginalFilename()).thenReturn("products.csv");
                MultipartFile imageFile1 = mock(MultipartFile.class);
                MultipartFile imageFile2 = mock(MultipartFile.class);
                List<MultipartFile> imageFiles = List.of(imageFile1, imageFile2);

                List<BulkUploadResult.RowResult> rowResults = List.of(
                                BulkUploadResult.RowResult.success(1, 1L, "Wireless Headphones"),
                                BulkUploadResult.RowResult.success(2, 2L, "Gaming Mouse"),
                                BulkUploadResult.RowResult.success(3, 3L, "Mechanical Keyboard"));
                BulkUploadResult result = new BulkUploadResult(
                                3, 3, 0, rowResults);

                when(bulkUploadWithFilesService.bulkUploadCsvWithFiles(eq(csvFile), anyList()))
                                .thenReturn(result);

                // Act
                ResponseEntity<?> response = controller.bulkUploadCsvWithFiles(csvFile, imageFiles);

                // Assert
                assertEquals(HttpStatus.OK, response.getStatusCode());
                assertNotNull(response.getBody());
                verify(bulkUploadWithFilesService).bulkUploadCsvWithFiles(eq(csvFile), anyList());
        }

        @Test
        @DisplayName("POST /api/admin/products/bulk-upload-csv-with-files - Should handle missing image files")
        @WithMockUser(roles = "ADMIN")
        void bulkUploadCsvWithFiles_MissingImages() throws Exception {
                // Arrange
                MultipartFile csvFile = mock(MultipartFile.class);
                when(csvFile.isEmpty()).thenReturn(false);
                when(csvFile.getOriginalFilename()).thenReturn("products.csv");

                // CSV references images that aren't in the file list
                List<BulkUploadResult.RowResult> rowResults = List.of(
                                BulkUploadResult.RowResult.success(1, 1L, "Product 1"));
                BulkUploadResult result = new BulkUploadResult(
                                1, 1, 0, rowResults);

                when(bulkUploadWithFilesService.bulkUploadCsvWithFiles(eq(csvFile), anyList()))
                                .thenReturn(result);

                // Act
                ResponseEntity<?> response = controller.bulkUploadCsvWithFiles(csvFile, Collections.emptyList());

                // Assert
                assertEquals(HttpStatus.OK, response.getStatusCode());
                assertNotNull(response.getBody());
                verify(bulkUploadWithFilesService).bulkUploadCsvWithFiles(eq(csvFile), anyList());
        }

        @Test
        @DisplayName("POST /api/admin/products/bulk-upload-csv-with-files - Should handle invalid CSV format")
        @WithMockUser(roles = "ADMIN")
        void bulkUploadCsvWithFiles_InvalidFormat() throws Exception {
                // Arrange
                MultipartFile csvFile = mock(MultipartFile.class);
                when(csvFile.isEmpty()).thenReturn(false);
                when(csvFile.getOriginalFilename()).thenReturn("invalid.txt");

                // Act
                ResponseEntity<?> response = controller.bulkUploadCsvWithFiles(csvFile, Collections.emptyList());

                // Assert
                assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
                verify(bulkUploadWithFilesService, never()).bulkUploadCsvWithFiles(any(), anyList());
        }

        @Test
        @DisplayName("POST /api/admin/products/bulk-upload-csv-with-files - Should handle partial success")
        @WithMockUser(roles = "ADMIN")
        void bulkUploadCsvWithFiles_PartialSuccess() throws Exception {
                // Arrange
                MultipartFile csvFile = mock(MultipartFile.class);
                when(csvFile.isEmpty()).thenReturn(false);
                when(csvFile.getOriginalFilename()).thenReturn("products.csv");
                List<MultipartFile> imageFiles = List.of(mock(MultipartFile.class));

                List<BulkUploadResult.RowResult> rowResults = List.of(
                                BulkUploadResult.RowResult.success(1, 1L, "Product 1"),
                                BulkUploadResult.RowResult.failure(2, "Product 2", "Invalid price"),
                                BulkUploadResult.RowResult.success(3, 3L, "Product 3"),
                                BulkUploadResult.RowResult.failure(4, "Product 4", "Missing category"));
                BulkUploadResult result = new BulkUploadResult(
                                4, 2, 2, rowResults);

                when(bulkUploadWithFilesService.bulkUploadCsvWithFiles(eq(csvFile), anyList()))
                                .thenReturn(result);

                // Act
                ResponseEntity<?> response = controller.bulkUploadCsvWithFiles(csvFile, imageFiles);

                // Assert
                assertEquals(HttpStatus.OK, response.getStatusCode());
                assertNotNull(response.getBody());
                verify(bulkUploadWithFilesService).bulkUploadCsvWithFiles(eq(csvFile), anyList());
        }

        @Test
        @DisplayName("POST /api/admin/products/bulk-upload-csv-with-files - Should handle upload exception")
        @WithMockUser(roles = "ADMIN")
        void bulkUploadCsvWithFiles_Exception() throws Exception {
                // Arrange
                MultipartFile csvFile = mock(MultipartFile.class);
                when(csvFile.isEmpty()).thenReturn(false);
                when(csvFile.getOriginalFilename()).thenReturn("products.csv");
                List<MultipartFile> imageFiles = Collections.emptyList();

                when(bulkUploadWithFilesService.bulkUploadCsvWithFiles(eq(csvFile), anyList()))
                                .thenThrow(new RuntimeException("File processing error"));

                // Act
                ResponseEntity<?> response = controller.bulkUploadCsvWithFiles(csvFile, imageFiles);

                // Assert
                assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
                verify(bulkUploadWithFilesService).bulkUploadCsvWithFiles(eq(csvFile), anyList());
        }

        @Test
        @DisplayName("POST /api/admin/products/bulk-upload-json-with-files - Should forward order mapping counts")
        @WithMockUser(roles = "ADMIN")
        void bulkUploadJsonWithFiles_ForwardsOrderImageCounts() throws Exception {
                String productsJson = """
                                {
                                        "products": [
                                                {
                                                        "name": "Product A",
                                                        "description": "A",
                                                        "price": "10.00",
                                                        "quantity": "5",
                                                        "sku": "SKU-A",
                                                        "lengthMm": "10",
                                                        "widthMm": "10",
                                                        "heightMm": "10",
                                                        "weightGrams": "10"
                                                }
                                        ]
                                }
                                """;
                String orderImageCounts = "[2]";
                List<MultipartFile> imageFiles = List.of(mock(MultipartFile.class), mock(MultipartFile.class));
                BulkUploadResult result = new BulkUploadResult(1, 1, 0,
                                List.of(BulkUploadResult.RowResult.success(1, 1L, "Product A")));

                when(bulkUploadWithFilesService.bulkUploadJsonWithFiles(productsJson, imageFiles, "order",
                                orderImageCounts))
                                .thenReturn(result);

                ResponseEntity<?> response = controller.bulkUploadJsonWithFiles(
                                productsJson,
                                "order",
                                orderImageCounts,
                                imageFiles);

                assertEquals(HttpStatus.OK, response.getStatusCode());
                verify(bulkUploadWithFilesService).bulkUploadJsonWithFiles(productsJson, imageFiles, "order",
                                orderImageCounts);
        }

        @Test
        @DisplayName("POST /api/admin/products/bulk-upload-csv-with-files - Should forward order mapping counts")
        @WithMockUser(roles = "ADMIN")
        void bulkUploadCsvWithFiles_ForwardsOrderImageCounts() throws Exception {
                MultipartFile csvFile = mock(MultipartFile.class);
                when(csvFile.isEmpty()).thenReturn(false);
                when(csvFile.getOriginalFilename()).thenReturn("products.csv");

                String orderImageCounts = "[2,0,1]";
                List<MultipartFile> imageFiles = List.of(mock(MultipartFile.class), mock(MultipartFile.class),
                                mock(MultipartFile.class));
                BulkUploadResult result = new BulkUploadResult(3, 3, 0,
                                List.of(
                                                BulkUploadResult.RowResult.success(1, 1L, "Product A"),
                                                BulkUploadResult.RowResult.success(2, 2L, "Product B"),
                                                BulkUploadResult.RowResult.success(3, 3L, "Product C")));

                when(bulkUploadWithFilesService.bulkUploadCsvWithFiles(csvFile, imageFiles, "order", orderImageCounts))
                                .thenReturn(result);

                ResponseEntity<?> response = controller.bulkUploadCsvWithFiles(
                                csvFile,
                                "order",
                                orderImageCounts,
                                imageFiles);

                assertEquals(HttpStatus.OK, response.getStatusCode());
                verify(bulkUploadWithFilesService).bulkUploadCsvWithFiles(csvFile, imageFiles, "order",
                                orderImageCounts);
        }
}
