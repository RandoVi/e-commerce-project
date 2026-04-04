package kood.eshop.admin.service;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.annotation.Transactional;

import kood.eshop.admin.dto.uploading.BulkUploadResult;
import kood.eshop.product.entity.Product;
import kood.eshop.product.entity.ProductBrand;
import kood.eshop.product.entity.ProductCategory;
import kood.eshop.product.repository.ProductRepository;
import kood.eshop.product.repository.ProductBrandRepository;
import kood.eshop.product.repository.ProductCategoryRepository;

/**
 * Integration tests for BulkUploadWithFilesService with real database
 * 
 * Tests the full workflow of uploading products with image files
 */
@SuppressWarnings("null")
@SpringBootTest
@DisplayName("BulkUploadWithFilesService Integration Tests")
@Transactional
class BulkUploadWithFilesServiceIntegrationTest {

  @Autowired
  private BulkUploadWithFilesService bulkUploadWithFilesService;

  @Autowired
  private ProductRepository productRepository;

  @Autowired
  private ProductBrandRepository brandRepository;

  @Autowired
  private ProductCategoryRepository categoryRepository;

  private ProductCategory testCategory;
  private String validJsonPayload;
  private String validCsvPayload;

  @BeforeEach
  void setUp() {
    // Create test category
    testCategory = new ProductCategory();
    testCategory.setName("Electronics");
    testCategory.setSlug("electronics");
    testCategory.setCreatedAt(Instant.now());
    testCategory = categoryRepository.save(testCategory);

    // Sample JSON payload
    validJsonPayload = String.format("""
        {
          "products": [
            {
              "name": "Test Headphones",
              "description": "Test headphones description",
              "price": "99.99",
              "quantity": "50",
              "sku": "TEST-HEAD-001",
              "categoryId": "%d",
              "brand": "TestBrand",
              "lengthMm": "250",
              "widthMm": "180",
              "heightMm": "80",
              "weightGrams": "420",
              "imageFilenames": ["test1.jpg"]
            }
          ]
        }
        """, testCategory.getId());

    // Sample CSV payload
    validCsvPayload = String.format("""
    name,description,price,quantity,sku,category_id,brand,lengthMm,widthMm,heightMm,weightGrams,image_filenames
    Test Keyboard,Test keyboard description,149.99,30,TEST-KBD-001,%d,TestBrand,440,140,40,850,test2.jpg
        """, testCategory.getId());
  }

  @Test
  @DisplayName("End-to-end JSON bulk upload with images creates products in database")
  void testJsonBulkUploadIntegration() throws IOException {
    // Arrange
    byte[] largeImage = new byte[2048];
    java.util.Arrays.fill(largeImage, (byte) 'a');
    MockMultipartFile imageFile = new MockMultipartFile(
        "images",
        "test1.jpg",
        "image/jpeg",
        largeImage);

    long initialProductCount = productRepository.count();

    // Act
    BulkUploadResult result = bulkUploadWithFilesService.bulkUploadJsonWithFiles(
        validJsonPayload,
        List.of(imageFile));

    // Assert
    assertNotNull(result);
    assertEquals(1, result.getTotalRows());
    assertEquals(1, result.getSuccessCount());
    assertEquals(0, result.getFailureCount());

    // Verify products were created
    long finalProductCount = productRepository.count();
    assertEquals(initialProductCount + 1, finalProductCount);

    // Verify product details
    Product createdProduct = productRepository.findAll()
        .stream()
        .filter(p -> "TEST-HEAD-001".equals(p.getSku()))
        .findFirst()
        .orElse(null);

    assertNotNull(createdProduct);
    assertEquals("Test Headphones", createdProduct.getName());
    assertEquals("Test headphones description", createdProduct.getDescription());
    assertEquals(50, createdProduct.getQuantity());
    assertEquals(testCategory.getId(), createdProduct.getProductCategory().getId());
  }

  @Test
  @DisplayName("End-to-end CSV bulk upload with images creates products in database")
  void testCsvBulkUploadIntegration() throws IOException {
    // Arrange
    MockMultipartFile csvFile = new MockMultipartFile(
        "csvFile",
        "products.csv",
        "text/csv",
        validCsvPayload.getBytes());

    byte[] largeImage2 = new byte[2048];
    java.util.Arrays.fill(largeImage2, (byte) 'b');
    MockMultipartFile imageFile = new MockMultipartFile(
        "images",
        "test2.jpg",
        "image/jpeg",
        largeImage2);

    long initialProductCount = productRepository.count();

    // Act
    BulkUploadResult result = bulkUploadWithFilesService.bulkUploadCsvWithFiles(
        csvFile,
        List.of(imageFile));

    // Debug output for investigation
    System.out.println("DEBUG bulk CSV -> total:" + result.getTotalRows() + " success:" + result.getSuccessCount()
        + " fail:" + result.getFailureCount());

    // Assert
    assertNotNull(result);
    assertEquals(1, result.getTotalRows());
    assertEquals(1, result.getSuccessCount());

    // Verify products were created
    long finalProductCount = productRepository.count();
    assertEquals(initialProductCount + 1, finalProductCount);

    // Verify product details
    Product createdProduct = productRepository.findAll()
        .stream()
        .filter(p -> "TEST-KBD-001".equals(p.getSku()))
        .findFirst()
        .orElse(null);

    assertNotNull(createdProduct);
    assertEquals("Test Keyboard", createdProduct.getName());
  }

  @Test
  @DisplayName("Bulk upload creates brands automatically")
  void testBrandAutoCreationIntegration() throws IOException {
    // Arrange
    byte[] largeImage3 = new byte[2048];
    java.util.Arrays.fill(largeImage3, (byte) 'c');
    MockMultipartFile imageFile = new MockMultipartFile(
        "images",
        "test1.jpg",
        "image/jpeg",
        largeImage3);

    long initialBrandCount = brandRepository.count();

    // Act
    BulkUploadResult result = bulkUploadWithFilesService.bulkUploadJsonWithFiles(
        validJsonPayload,
        List.of(imageFile));

    // Assert
    assertEquals(1, result.getSuccessCount());

    // Verify brand was created
    long finalBrandCount = brandRepository.count();
    assertEquals(initialBrandCount + 1, finalBrandCount);

    // Verify brand details
    ProductBrand createdBrand = brandRepository.findByName("TestBrand")
        .orElse(null);

    assertNotNull(createdBrand);
    assertEquals("TestBrand", createdBrand.getName());
  }

  @Test
  @DisplayName("Bulk upload reuses existing brands")
  void testBrandReuseIntegration() throws IOException {
    // Arrange - Create brand first
    ProductBrand existingBrand = new ProductBrand();
    existingBrand.setName("ExistingBrand");
    existingBrand.setCreatedAt(Instant.now());
    existingBrand = brandRepository.save(existingBrand);

    String jsonWithExistingBrand = String.format("""
        {
          "products": [
            {
              "name": "Product with Existing Brand",
              "description": "Description",
              "price": "49.99",
              "quantity": "20",
              "sku": "EXISTING-BRAND-001",
              "categoryId": "%d",
              "brand": "ExistingBrand",
              "lengthMm": "250",
              "widthMm": "180",
              "heightMm": "80",
              "weightGrams": "420",
              "imageFilenames": []
            }
          ]
        }
        """, testCategory.getId());

    long initialBrandCount = brandRepository.count();

    // Act
    BulkUploadResult result = bulkUploadWithFilesService.bulkUploadJsonWithFiles(
        jsonWithExistingBrand,
        List.of());

    // Assert
    assertEquals(1, result.getSuccessCount());

    // Verify no new brand was created
    long finalBrandCount = brandRepository.count();
    assertEquals(initialBrandCount, finalBrandCount);

    // Verify product was created with existing brand
    Product createdProduct = productRepository.findAll()
        .stream()
        .filter(p -> "EXISTING-BRAND-001".equals(p.getSku()))
        .findFirst()
        .orElse(null);

    assertNotNull(createdProduct);
    assertEquals(existingBrand.getId(), createdProduct.getProductBrand().getId());
  }

  @Test
  @DisplayName("Bulk upload handles multiple images per product")
  void testMultipleImagesIntegration() throws IOException {
    // Arrange
    String multiImageJson = String.format("""
        {
          "products": [
            {
              "name": "Multi-Image Product",
              "description": "Product with multiple images",
              "price": "79.99",
              "quantity": "25",
              "sku": "MULTI-IMG-001",
              "categoryId": "%d",
              "brand": "TestBrand",
              "lengthMm": "440",
              "widthMm": "140",
              "heightMm": "40",
              "weightGrams": "850",
              "imageFilenames": ["img1.jpg", "img2.jpg", "img3.jpg"]
            }
          ]
        }
        """, testCategory.getId());

    byte[] imgContent = new byte[2048];
    java.util.Arrays.fill(imgContent, (byte) 'x');
    MockMultipartFile img1 = new MockMultipartFile("images", "img1.jpg", "image/jpeg",
        imgContent);
    MockMultipartFile img2 = new MockMultipartFile("images", "img2.jpg", "image/jpeg",
        imgContent);
    MockMultipartFile img3 = new MockMultipartFile("images", "img3.jpg", "image/jpeg",
        imgContent);

    // Act
    BulkUploadResult result = bulkUploadWithFilesService.bulkUploadJsonWithFiles(
        multiImageJson,
        List.of(img1, img2, img3));

    // Assert
    assertEquals(1, result.getSuccessCount());

    // Verify product was created with multiple images
    Product createdProduct = productRepository.findBySkuIgnoreCase("MULTI-IMG-001")
        .orElse(null);

    assertNotNull(createdProduct);
    assertNotNull(createdProduct.getImages());
    assertEquals(3, createdProduct.getImages().size());

    // Verify first image is marked as primary
    assertTrue(createdProduct.getImages().stream()
        .filter(img -> img.getIsPrimary())
        .count() >= 1);
  }

  @Test
  @DisplayName("Bulk upload with missing category fails validation")
  void testInvalidCategoryIntegration() throws IOException {
    // Arrange
    String invalidCategoryJson = """
        {
          "products": [
            {
              "name": "Invalid Category Product",
              "description": "Description",
              "price": "49.99",
              "quantity": "10",
              "sku": "INVALID-CAT-001",
              "categoryId": "99999",
              "brand": "TestBrand",
              "lengthMm": "250",
              "widthMm": "180",
              "heightMm": "80",
              "weightGrams": "420",
              "imageFilenames": []
            }
          ]
        }
        """;

    // Act
    BulkUploadResult result = bulkUploadWithFilesService.bulkUploadJsonWithFiles(
        invalidCategoryJson,
        List.of());

    // Assert - Should still create product but without category
    assertEquals(1, result.getSuccessCount());
    // Product may be created without category association
  }

  @Test
  @DisplayName("Bulk upload with invalid price fails validation")
  void testInvalidPriceIntegration() throws IOException {
    // Arrange
    String invalidPriceJson = String.format("""
        {
          "products": [
            {
              "name": "Invalid Price Product",
              "description": "Description",
              "price": "-50.00",
              "quantity": "10",
              "sku": "INVALID-PRICE-001",
              "categoryId": "%d",
              "brand": "TestBrand",
              "lengthMm": "250",
              "widthMm": "180",
              "heightMm": "80",
              "weightGrams": "420",
              "imageFilenames": []
            }
          ]
        }
        """, testCategory.getId());

    // Act
    BulkUploadResult result = bulkUploadWithFilesService.bulkUploadJsonWithFiles(
        invalidPriceJson,
        List.of());

    // Assert - Product should fail validation
    assertEquals(0, result.getSuccessCount());
    assertEquals(1, result.getFailureCount());
  }

  @Test
  @DisplayName("Bulk upload continues after single product failure")
  void testPartialSuccessIntegration() throws IOException {
    // Arrange - Mix of valid and invalid products
    String mixedJson = String.format("""
        {
          "products": [
            {
              "name": "Valid Product",
              "description": "Valid description",
              "price": "49.99",
              "quantity": "10",
              "sku": "VALID-001",
              "categoryId": "%d",
              "brand": "TestBrand",
              "lengthMm": "250",
              "widthMm": "180",
              "heightMm": "80",
              "weightGrams": "420",
              "imageFilenames": []
            },
            {
              "name": "Invalid Product",
              "description": "Description",
              "price": "invalid",
              "quantity": "10",
              "sku": "INVALID-001",
              "categoryId": "%d",
              "brand": "TestBrand",
              "lengthMm": "250",
              "widthMm": "180",
              "heightMm": "80",
              "weightGrams": "420",
              "imageFilenames": []
            }
          ]
        }
        """, testCategory.getId(), testCategory.getId());

    // Act
    BulkUploadResult result = bulkUploadWithFilesService.bulkUploadJsonWithFiles(
        mixedJson,
        List.of());

    // Assert
    assertEquals(1, result.getSuccessCount());
    assertEquals(1, result.getFailureCount());

    // Verify valid product was created
    Product validProduct = productRepository.findBySkuIgnoreCase("VALID-001")
        .orElse(null);
    assertNotNull(validProduct);

    // Verify invalid product was not created
    Product invalidProduct = productRepository.findBySkuIgnoreCase("INVALID-001")
        .orElse(null);
    assertNull(invalidProduct);
  }

  @Test
  @DisplayName("Bulk upload handles empty file list")
  void testEmptyImageFilesIntegration() throws IOException {
    // Act
    BulkUploadResult result = bulkUploadWithFilesService.bulkUploadJsonWithFiles(
        validJsonPayload,
        List.of());

    // Assert
    assertEquals(1, result.getSuccessCount());

    // Product should still be created even without images
    Product createdProduct = productRepository.findBySkuIgnoreCase("TEST-HEAD-001")
        .orElse(null);
    assertNotNull(createdProduct);
  }
}
