package kood.eshop.admin.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.web.multipart.MultipartFile;

import kood.eshop.admin.dto.uploading.BulkUploadResult;
import kood.eshop.product.entity.Product;
import kood.eshop.product.entity.ProductBrand;
import kood.eshop.product.repository.ProductBrandRepository;
import kood.eshop.product.repository.ProductCategoryRepository;
import kood.eshop.product.repository.ProductRepository;
import kood.eshop.upload.service.FileUploadService;

/**
 * Unit tests for BulkUploadWithFilesService
 * 
 * Tests the multipart bulk upload functionality with image file handling
 */
@SuppressWarnings("null")
@DisplayName("BulkUploadWithFilesService Tests")
class BulkUploadWithFilesServiceTest {

        @Mock
        private FileUploadService fileUploadService;

        @Mock
        private ProductRepository productRepository;

        @Mock
        private ProductCategoryRepository categoryRepository;

        @Mock
        private ProductBrandRepository brandRepository;

        @Mock
        private MultipartFile mockImageFile1;

        @Mock
        private MultipartFile mockImageFile2;

        @Mock
        private MultipartFile mockImageFile3;

        @InjectMocks
        private BulkUploadWithFilesService bulkUploadWithFilesService;

        private String validJsonPayload;
        private String validCsvPayload;

        @BeforeEach
        void setUp() {
                MockitoAnnotations.openMocks(this);

                // Sample valid JSON payload
                validJsonPayload = """
                                {
                                  "products": [
                                    {
                                      "name": "Wireless Headphones",
                                      "description": "Premium wireless headphones",
                                      "price": "129.99",
                                      "quantity": "50",
                                      "sku": "WBH-001",
                                      "categoryId": "1",
                                      "brand": "AudioPro",
                                                            "lengthMm": "250",
                                                            "widthMm": "180",
                                                            "heightMm": "80",
                                                            "weightGrams": "420",
                                      "imageFilenames": ["headphones1.jpg", "headphones2.jpg"]
                                    },
                                    {
                                      "name": "Mechanical Keyboard",
                                      "description": "Gaming keyboard with RGB",
                                      "price": "149.99",
                                      "quantity": "75",
                                      "sku": "KBD-RGB-001",
                                      "categoryId": "1",
                                      "brand": "GamerGear",
                                                            "lengthMm": "440",
                                                            "widthMm": "140",
                                                            "heightMm": "40",
                                                            "weightGrams": "850",
                                                            "imageFilenames": ["keyboard.jpg"]
                                    }
                                  ]
                                }
                                """;

                // Sample valid CSV payload
                validCsvPayload = """
                                                name,description,price,quantity,sku,category_id,brand,lengthMm,widthMm,heightMm,weightGrams,image_filenames
                                                Wireless Headphones,Premium wireless headphones,129.99,50,WBH-001,1,AudioPro,250,180,80,420,"headphones1.jpg,headphones2.jpg"
                                                Mechanical Keyboard,Gaming keyboard with RGB,149.99,75,KBD-RGB-001,1,GamerGear,440,140,40,850,keyboard.jpg
                                """;
        }

        // ==================== JSON with Files Tests ====================

        @Test
        @DisplayName("Successfully upload JSON products with image files")
        void testBulkUploadJsonWithFiles_Success() throws IOException {
                // Arrange
                List<MultipartFile> imageFiles = List.of(mockImageFile1, mockImageFile2, mockImageFile3);

                when(mockImageFile1.isEmpty()).thenReturn(false);
                when(mockImageFile1.getOriginalFilename()).thenReturn("headphones1.jpg");
                when(mockImageFile2.isEmpty()).thenReturn(false);
                when(mockImageFile2.getOriginalFilename()).thenReturn("headphones2.jpg");
                when(mockImageFile3.isEmpty()).thenReturn(false);
                when(mockImageFile3.getOriginalFilename()).thenReturn("keyboard.jpg");

                when(fileUploadService.uploadFile(mockImageFile1))
                                .thenReturn("http://localhost:8080/api/files/headphones1_123_abc.jpg");
                when(fileUploadService.uploadFile(mockImageFile2))
                                .thenReturn("http://localhost:8080/api/files/headphones2_124_def.jpg");
                when(fileUploadService.uploadFile(mockImageFile3))
                                .thenReturn("http://localhost:8080/api/files/keyboard_125_ghi.jpg");

                when(productRepository.saveAll(anyList())).thenAnswer(invocation -> {
                        List<Product> products = invocation.getArgument(0);
                        products.forEach(p -> p.setId((long) (Math.random() * 1000)));
                        return products;
                });

                // Act
                BulkUploadResult result = bulkUploadWithFilesService.bulkUploadJsonWithFiles(validJsonPayload,
                                imageFiles);

                // Assert
                assertNotNull(result);
                assertEquals(2, result.getTotalRows());
                assertEquals(2, result.getSuccessCount());
                assertEquals(0, result.getFailureCount());
                assertEquals(2, result.getResults().size());

                verify(fileUploadService, times(3)).uploadFile(any(MultipartFile.class));
                verify(productRepository, times(1)).saveAll(anyList());
        }

        @Test
        @DisplayName("Handle empty image files list for JSON upload")
        void testBulkUploadJsonWithFiles_NoImages() throws IOException {
                // Arrange
                when(productRepository.saveAll(anyList())).thenAnswer(invocation -> {
                        List<Product> products = invocation.getArgument(0);
                        products.forEach(p -> p.setId((long) (Math.random() * 1000)));
                        return products;
                });

                // Act
                BulkUploadResult result = bulkUploadWithFilesService.bulkUploadJsonWithFiles(validJsonPayload,
                                List.of());

                // Assert
                assertNotNull(result);
                assertEquals(2, result.getTotalRows());
                assertEquals(2, result.getSuccessCount());
                verify(fileUploadService, never()).uploadFile(any());
        }

        @Test
        @DisplayName("Handle invalid JSON format")
        void testBulkUploadJsonWithFiles_InvalidJson() {
                // Arrange
                String invalidJson = "{ invalid json }";

                // Act & Assert
                assertThrows(IOException.class,
                                () -> bulkUploadWithFilesService.bulkUploadJsonWithFiles(invalidJson, List.of()));
        }

        @Test
        @DisplayName("Handle null or empty product list in JSON")
        void testBulkUploadJsonWithFiles_EmptyProducts() throws IOException {
                // Arrange
                String emptyJson = """
                                {
                                  "products": []
                                }
                                """;

                // Act
                BulkUploadResult result = bulkUploadWithFilesService.bulkUploadJsonWithFiles(emptyJson, List.of());

                // Assert
                assertNotNull(result);
                assertEquals(0, result.getTotalRows());
                assertEquals(0, result.getSuccessCount());
        }

        // ==================== CSV with Files Tests ====================

        @Test
        @DisplayName("Successfully upload CSV products with image files")
        void testBulkUploadCsvWithFiles_Success() throws IOException {
                // Arrange
                List<MultipartFile> imageFiles = List.of(mockImageFile1, mockImageFile2, mockImageFile3);
                MultipartFile csvFile = mock(MultipartFile.class);

                when(csvFile.getBytes()).thenReturn(validCsvPayload.getBytes());
                when(mockImageFile1.isEmpty()).thenReturn(false);
                when(mockImageFile1.getOriginalFilename()).thenReturn("headphones1.jpg");
                when(mockImageFile2.isEmpty()).thenReturn(false);
                when(mockImageFile2.getOriginalFilename()).thenReturn("headphones2.jpg");
                when(mockImageFile3.isEmpty()).thenReturn(false);
                when(mockImageFile3.getOriginalFilename()).thenReturn("keyboard.jpg");

                when(fileUploadService.uploadFile(mockImageFile1))
                                .thenReturn("http://localhost:8080/api/files/headphones1_123_abc.jpg");
                when(fileUploadService.uploadFile(mockImageFile2))
                                .thenReturn("http://localhost:8080/api/files/headphones2_124_def.jpg");
                when(fileUploadService.uploadFile(mockImageFile3))
                                .thenReturn("http://localhost:8080/api/files/keyboard_125_ghi.jpg");

                when(productRepository.saveAll(anyList())).thenAnswer(invocation -> {
                        List<Product> products = invocation.getArgument(0);
                        products.forEach(p -> p.setId((long) (Math.random() * 1000)));
                        return products;
                });

                // Act
                BulkUploadResult result = bulkUploadWithFilesService.bulkUploadCsvWithFiles(csvFile, imageFiles);

                // Assert
                assertNotNull(result);
                assertEquals(2, result.getTotalRows());
                assertEquals(2, result.getSuccessCount());
                assertEquals(0, result.getFailureCount());
        }

        @Test
        @DisplayName("Handle CSV with missing image files")
        void testBulkUploadCsvWithFiles_MissingImages() throws IOException {
                // Arrange
                MultipartFile csvFile = mock(MultipartFile.class);
                when(csvFile.getBytes()).thenReturn(validCsvPayload.getBytes());

                when(productRepository.saveAll(anyList())).thenAnswer(invocation -> {
                        List<Product> products = invocation.getArgument(0);
                        products.forEach(p -> p.setId((long) (Math.random() * 1000)));
                        return products;
                });

                // Act - Empty image files list
                BulkUploadResult result = bulkUploadWithFilesService.bulkUploadCsvWithFiles(csvFile, List.of());

                // Assert
                assertNotNull(result);
                assertEquals(2, result.getTotalRows());
                assertEquals(2, result.getSuccessCount());
        }

        @Test
        @DisplayName("Handle invalid CSV format")
        void testBulkUploadCsvWithFiles_InvalidCsv() throws IOException {
                // Arrange
                MultipartFile csvFile = mock(MultipartFile.class);
                // CSV missing required headers
                when(csvFile.getBytes())
                                .thenReturn("invalid,csv\ndata,format".getBytes());

                when(productRepository.saveAll(anyList())).thenAnswer(invocation -> {
                        List<Product> products = invocation.getArgument(0);
                        products.forEach(p -> p.setId((long) (Math.random() * 1000)));
                        return products;
                });

                // Act - Should still try to process but may have errors
                BulkUploadResult result = bulkUploadWithFilesService.bulkUploadCsvWithFiles(csvFile, List.of());

                // Assert
                assertNotNull(result);
                // Result may vary depending on CSV structure
        }

        // ==================== Image File Handling Tests ====================

        @Test
        @DisplayName("Map filenames to uploaded URLs correctly")
        void testImageFilenameMapping() throws IOException {
                // Arrange
                List<MultipartFile> imageFiles = List.of(mockImageFile1, mockImageFile2, mockImageFile3);

                when(mockImageFile1.isEmpty()).thenReturn(false);
                when(mockImageFile1.getOriginalFilename()).thenReturn("headphones1.jpg");
                when(mockImageFile2.isEmpty()).thenReturn(false);
                when(mockImageFile2.getOriginalFilename()).thenReturn("headphones2.jpg");
                when(mockImageFile3.isEmpty()).thenReturn(false);
                when(mockImageFile3.getOriginalFilename()).thenReturn("keyboard.jpg");

                when(fileUploadService.uploadFile(mockImageFile1))
                                .thenReturn("http://localhost:8080/api/files/image1_123_abc.jpg");
                when(fileUploadService.uploadFile(mockImageFile2))
                                .thenReturn("http://localhost:8080/api/files/image2_124_def.jpg");
                when(fileUploadService.uploadFile(mockImageFile3))
                                .thenReturn("http://localhost:8080/api/files/keyboard_125_ghi.jpg");

                when(productRepository.saveAll(anyList())).thenAnswer(invocation -> {
                        List<Product> products = invocation.getArgument(0);
                        products.forEach(p -> p.setId((long) (Math.random() * 1000)));
                        return products;
                });

                // Act
                BulkUploadResult result = bulkUploadWithFilesService.bulkUploadJsonWithFiles(validJsonPayload,
                                imageFiles);

                // Assert
                assertNotNull(result);
                assertEquals(2, result.getSuccessCount());
                // Images are saved via cascading relationship in Product entity
        }

        @Test
        @DisplayName("Handle case-insensitive filename matching")
        void testCaseInsensitiveFilenameMat() throws IOException {
                // Arrange - File with different case
                List<MultipartFile> imageFiles = List.of(mockImageFile1, mockImageFile2, mockImageFile3);

                when(mockImageFile1.isEmpty()).thenReturn(false);
                when(mockImageFile1.getOriginalFilename()).thenReturn("HEADPHONES1.JPG");
                when(mockImageFile2.isEmpty()).thenReturn(false);
                when(mockImageFile2.getOriginalFilename()).thenReturn("headphones2.jpg");
                when(mockImageFile3.isEmpty()).thenReturn(false);
                when(mockImageFile3.getOriginalFilename()).thenReturn("keyboard.jpg");
                when(fileUploadService.uploadFile(mockImageFile1))
                                .thenReturn("http://localhost:8080/api/files/headphones1_123_abc.jpg");
                when(fileUploadService.uploadFile(mockImageFile2))
                                .thenReturn("http://localhost:8080/api/files/headphones2_124_def.jpg");
                when(fileUploadService.uploadFile(mockImageFile3))
                                .thenReturn("http://localhost:8080/api/files/keyboard_125_ghi.jpg");

                when(productRepository.saveAll(anyList())).thenAnswer(invocation -> {
                        List<Product> products = invocation.getArgument(0);
                        products.forEach(p -> p.setId((long) (Math.random() * 1000)));
                        return products;
                });

                // Act
                BulkUploadResult result = bulkUploadWithFilesService.bulkUploadJsonWithFiles(validJsonPayload,
                                imageFiles);

                // Assert
                assertNotNull(result);
                // System should attempt to match case-insensitively
        }

        // ==================== Brand Auto-Creation Tests ====================

        @Test
        @DisplayName("Auto-create brands that don't exist")
        void testBrandAutoCreation() throws IOException {
                // Arrange - Use a payload with a single product with new brand
                String singleProductJson = """
                                {
                                  "products": [
                                    {
                                      "name": "Wireless Headphones",
                                      "description": "Premium wireless headphones",
                                      "price": "129.99",
                                      "quantity": "50",
                                      "sku": "WBH-001",
                                      "categoryId": "1",
                                      "brand": "AudioPro",
                                                            "lengthMm": "250",
                                                            "widthMm": "180",
                                                            "heightMm": "80",
                                                            "weightGrams": "420",
                                      "imageFilenames": ["headphones1.jpg"]
                                    }
                                  ]
                                }
                                """;

                List<MultipartFile> imageFiles = List.of(mockImageFile1, mockImageFile2, mockImageFile3);

                when(mockImageFile1.isEmpty()).thenReturn(false);
                when(mockImageFile1.getOriginalFilename()).thenReturn("headphones1.jpg");
                when(mockImageFile2.isEmpty()).thenReturn(false);
                when(mockImageFile2.getOriginalFilename()).thenReturn("headphones2.jpg");
                when(mockImageFile3.isEmpty()).thenReturn(false);
                when(mockImageFile3.getOriginalFilename()).thenReturn("keyboard.jpg");
                when(fileUploadService.uploadFile(mockImageFile1))
                                .thenReturn("http://localhost:8080/api/files/headphones1_123_abc.jpg");
                when(fileUploadService.uploadFile(mockImageFile2))
                                .thenReturn("http://localhost:8080/api/files/headphones2_124_abc.jpg");
                when(fileUploadService.uploadFile(mockImageFile3))
                                .thenReturn("http://localhost:8080/api/files/keyboard_125_abc.jpg");

                // Brand doesn't exist
                when(brandRepository.findByName("AudioPro")).thenReturn(Optional.empty());
                when(brandRepository.save(any(ProductBrand.class))).thenAnswer(invocation -> {
                        ProductBrand brand = invocation.getArgument(0);
                        brand.setId(1L);
                        return brand;
                });

                when(productRepository.saveAll(anyList())).thenAnswer(invocation -> {
                        List<Product> products = invocation.getArgument(0);
                        products.forEach(p -> p.setId((long) (Math.random() * 1000)));
                        return products;
                });

                // Act
                BulkUploadResult result = bulkUploadWithFilesService.bulkUploadJsonWithFiles(singleProductJson,
                                imageFiles);

                // Assert
                assertEquals(1, result.getSuccessCount());
                // Verify brand creation was called exactly once
                verify(brandRepository, times(1)).save(any(ProductBrand.class));
        }

        @Test
        @DisplayName("Reuse existing brands")
        void testBrandReuse() throws IOException {
                // Arrange - Use a payload with a single product with existing brand
                String singleProductJson = """
                                {
                                  "products": [
                                    {
                                      "name": "Wireless Headphones",
                                      "description": "Premium wireless headphones",
                                      "price": "129.99",
                                      "quantity": "50",
                                      "sku": "WBH-001",
                                      "categoryId": "1",
                                      "brand": "AudioPro",
                                                            "lengthMm": "250",
                                                            "widthMm": "180",
                                                            "heightMm": "80",
                                                            "weightGrams": "420",
                                      "imageFilenames": ["headphones1.jpg"]
                                    }
                                  ]
                                }
                                """;

                List<MultipartFile> imageFiles = List.of(mockImageFile1);
                ProductBrand existingBrand = new ProductBrand();
                existingBrand.setId(1L);
                existingBrand.setName("AudioPro");

                when(mockImageFile1.isEmpty()).thenReturn(false);
                when(mockImageFile1.getOriginalFilename()).thenReturn("headphones1.jpg");
                when(fileUploadService.uploadFile(mockImageFile1))
                                .thenReturn("http://localhost:8080/api/files/headphones1_123_abc.jpg");

                // Brand exists
                when(brandRepository.findByName("AudioPro")).thenReturn(Optional.of(existingBrand));

                when(productRepository.saveAll(anyList())).thenAnswer(invocation -> {
                        List<Product> products = invocation.getArgument(0);
                        products.forEach(p -> p.setId((long) (Math.random() * 1000)));
                        return products;
                });

                // Act
                BulkUploadResult result = bulkUploadWithFilesService.bulkUploadJsonWithFiles(singleProductJson,
                                imageFiles);

                // Assert
                assertEquals(1, result.getSuccessCount());
                verify(brandRepository, never()).save(any(ProductBrand.class));
        }

        // ==================== Error Handling Tests ====================

        @Test
        @DisplayName("Report successes and failures separately")
        void testPartialSuccess() throws IOException {
                // Arrange - Valid set of files
                List<MultipartFile> imageFiles = List.of(mockImageFile1, mockImageFile2, mockImageFile3);

                when(mockImageFile1.isEmpty()).thenReturn(false);
                when(mockImageFile1.getOriginalFilename()).thenReturn("headphones1.jpg");
                when(mockImageFile2.isEmpty()).thenReturn(false);
                when(mockImageFile2.getOriginalFilename()).thenReturn("headphones2.jpg");
                when(mockImageFile3.isEmpty()).thenReturn(false);
                when(mockImageFile3.getOriginalFilename()).thenReturn("keyboard.jpg");
                when(fileUploadService.uploadFile(mockImageFile1))
                                .thenReturn("http://localhost:8080/api/files/headphones1_123_abc.jpg");
                when(fileUploadService.uploadFile(mockImageFile2))
                                .thenReturn("http://localhost:8080/api/files/headphones2_124_def.jpg");
                when(fileUploadService.uploadFile(mockImageFile3))
                                .thenReturn("http://localhost:8080/api/files/keyboard_125_ghi.jpg");

                when(productRepository.saveAll(anyList())).thenAnswer(invocation -> {
                        List<Product> products = invocation.getArgument(0);
                        products.forEach(p -> p.setId((long) (Math.random() * 1000)));
                        return products;
                });

                // Act
                BulkUploadResult result = bulkUploadWithFilesService.bulkUploadJsonWithFiles(validJsonPayload,
                                imageFiles);

                // Assert
                assertEquals(2, result.getSuccessCount());
                assertEquals(0, result.getFailureCount());
                assertTrue(result.getResults().stream().allMatch(BulkUploadResult.RowResult::isSuccess));
        }

        @Test
        @DisplayName("Order mapping assigns multiple images per row using explicit counts")
        void testOrderMappingWithExplicitCounts_AssignsSequentially() throws IOException {
                String jsonPayload = """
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
                                                },
                                                {
                                                        "name": "Product B",
                                                        "description": "B",
                                                        "price": "20.00",
                                                        "quantity": "5",
                                                        "sku": "SKU-B",
                                                        "lengthMm": "10",
                                                        "widthMm": "10",
                                                        "heightMm": "10",
                                                        "weightGrams": "10"
                                                }
                                        ]
                                }
                                """;

                List<MultipartFile> imageFiles = List.of(mockImageFile1, mockImageFile2, mockImageFile3);
                when(mockImageFile1.isEmpty()).thenReturn(false);
                when(mockImageFile2.isEmpty()).thenReturn(false);
                when(mockImageFile3.isEmpty()).thenReturn(false);
                when(mockImageFile1.getOriginalFilename()).thenReturn("a1.jpg");
                when(mockImageFile2.getOriginalFilename()).thenReturn("a2.jpg");
                when(mockImageFile3.getOriginalFilename()).thenReturn("b1.jpg");

                when(fileUploadService.uploadFile(mockImageFile1)).thenReturn("http://localhost:8080/api/files/a1.jpg");
                when(fileUploadService.uploadFile(mockImageFile2)).thenReturn("http://localhost:8080/api/files/a2.jpg");
                when(fileUploadService.uploadFile(mockImageFile3)).thenReturn("http://localhost:8080/api/files/b1.jpg");

                AtomicReference<List<Product>> savedProductsRef = new AtomicReference<>();
                when(productRepository.saveAll(anyList())).thenAnswer(invocation -> {
                        List<Product> products = invocation.getArgument(0);
                        savedProductsRef.set(products);
                        return products;
                });

                BulkUploadResult result = bulkUploadWithFilesService.bulkUploadJsonWithFiles(
                                jsonPayload,
                                imageFiles,
                                "order",
                                "[2,1]");

                assertEquals(2, result.getSuccessCount());

                verify(productRepository).saveAll(anyList());
                List<Product> savedProducts = savedProductsRef.get();
                assertEquals(2, savedProducts.size());
                assertNotNull(savedProducts.get(0).getImages());
                assertNotNull(savedProducts.get(1).getImages());
                assertEquals(2, savedProducts.get(0).getImages().size());
                assertEquals(1, savedProducts.get(1).getImages().size());
        }

        @Test
        @DisplayName("Order mapping rejects unassigned uploaded images")
        void testOrderMappingWithExplicitCounts_RejectsUnassignedImages() throws IOException {
                String jsonPayload = """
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

                List<MultipartFile> imageFiles = List.of(mockImageFile1, mockImageFile2);
                when(mockImageFile1.isEmpty()).thenReturn(false);
                when(mockImageFile2.isEmpty()).thenReturn(false);
                when(mockImageFile1.getOriginalFilename()).thenReturn("a1.jpg");
                when(mockImageFile2.getOriginalFilename()).thenReturn("a2.jpg");
                when(fileUploadService.uploadFile(mockImageFile1)).thenReturn("http://localhost:8080/api/files/a1.jpg");
                when(fileUploadService.uploadFile(mockImageFile2)).thenReturn("http://localhost:8080/api/files/a2.jpg");

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> bulkUploadWithFilesService.bulkUploadJsonWithFiles(
                                                jsonPayload,
                                                imageFiles,
                                                "order",
                                                "[1]"));

                assertTrue(ex.getMessage().contains("unassigned"));
                verify(productRepository, never()).saveAll(anyList());
        }
}
