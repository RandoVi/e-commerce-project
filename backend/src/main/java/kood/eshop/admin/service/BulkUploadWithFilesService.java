package kood.eshop.admin.service;

import java.io.IOException;
import java.io.StringReader;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.fasterxml.jackson.databind.ObjectMapper;

import kood.eshop.admin.dto.uploading.BulkProductUploadRow;
import kood.eshop.admin.dto.uploading.BulkUploadResult;
import kood.eshop.product.entity.Product;
import kood.eshop.product.entity.ProductImage;
import kood.eshop.product.repository.ProductRepository;
import kood.eshop.product.repository.ProductCategoryRepository;
import kood.eshop.product.repository.ProductBrandRepository;
import kood.eshop.upload.service.FileUploadService;

/**
 * Service for handling multipart bulk uploads with image files
 * 
 * Flow:
 * 1. Accept multipart request with product JSON/CSV and image files
 * 2. Upload all image files and collect their URLs
 * 3. Parse product data (JSON or CSV)
 * 4. Map image filenames to product rows
 * 5. Validate products
 * 6. Create products and associate with uploaded images
 * 7. Return detailed results with success/failure info
 */
@Service
public class BulkUploadWithFilesService {

    @Autowired
    private FileUploadService fileUploadService;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductCategoryRepository categoryRepository;

    @Autowired
    private ProductBrandRepository brandRepository;

    private ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Bulk upload with JSON format and image files
     * 
     * @param productsJson JSON string containing BulkProductUploadRequest
     * @param imageFiles   List of image files to upload
     * @return BulkUploadResult with detailed status for each product
     */
    @Transactional
    public BulkUploadResult bulkUploadJsonWithFiles(String productsJson, List<MultipartFile> imageFiles)
            throws IOException {

        // Step 1: Upload all image files
        Map<String, String> filenameToUrlMap = uploadImageFiles(imageFiles);

        // Step 2: Parse JSON product data (lenient per-row parsing)
        List<BulkProductUploadRow> products = parseJsonContent(productsJson);

        if (products == null || products.isEmpty()) {
            return new BulkUploadResult(0, 0, 0, new ArrayList<>());
        }

        // Step 3: Process products with image file references
        return processProductsWithImages(products, filenameToUrlMap);
    }

    /**
     * Leniently parse JSON product payload into rows, handling invalid numbers
     * per-row
     */
    private List<BulkProductUploadRow> parseJsonContent(String productsJson) throws IOException {
        List<BulkProductUploadRow> rows = new ArrayList<>();

        com.fasterxml.jackson.databind.JsonNode root = objectMapper.readTree(productsJson);
        com.fasterxml.jackson.databind.JsonNode productsNode = root.path("products");
        if (!productsNode.isArray()) {
            return rows;
        }

        for (com.fasterxml.jackson.databind.JsonNode node : productsNode) {
            try {
                BulkProductUploadRow row = new BulkProductUploadRow();

                String name = node.path("name").asText(null);
                if (name == null || name.isBlank()) {
                    continue; // skip rows without required name
                }
                row.setName(name);

                row.setDescription(node.path("description").asText(null));

                String priceStr = node.path("price").asText(null);
                try {
                    row.setPrice(priceStr != null ? new BigDecimal(priceStr) : null);
                } catch (NumberFormatException e) {
                    row.setPrice(null);
                }

                String qtyStr = node.path("quantity").asText(null);
                try {
                    row.setQuantity(qtyStr != null ? Integer.parseInt(qtyStr) : null);
                } catch (NumberFormatException e) {
                    row.setQuantity(null);
                }

                row.setSku(node.path("sku").asText(null));

                String catStr = node.path("categoryId").asText(null);
                try {
                    if (catStr != null && !catStr.isBlank()) {
                        row.setCategoryId(Long.parseLong(catStr));
                    }
                } catch (NumberFormatException e) {
                    // ignore invalid category id
                }

                row.setBrand(node.path("brand").asText(null));

                com.fasterxml.jackson.databind.JsonNode imagesNode = node.path("imageFilenames");
                if (imagesNode.isArray()) {
                    List<String> imgs = new ArrayList<>();
                    for (com.fasterxml.jackson.databind.JsonNode img : imagesNode) {
                        imgs.add(img.asText());
                    }
                    row.setImageFilenames(imgs);
                }

                rows.add(row);
            } catch (Exception e) {
                // skip malformed rows
                continue;
            }
        }

        return rows;
    }

    /**
     * Bulk upload with CSV format and image files
     * 
     * @param csvFile    CSV file containing product data
     * @param imageFiles List of image files to upload
     * @return BulkUploadResult with detailed status for each product
     */
    @Transactional
    public BulkUploadResult bulkUploadCsvWithFiles(MultipartFile csvFile, List<MultipartFile> imageFiles)
            throws IOException {

        // Step 1: Upload all image files
        Map<String, String> filenameToUrlMap = uploadImageFiles(imageFiles);

        // Step 2: Parse CSV product data
        String csvContent = new String(csvFile.getBytes());
        List<BulkProductUploadRow> products = parseCsvContent(csvContent);

        if (products == null || products.isEmpty()) {
            return new BulkUploadResult(0, 0, 0, new ArrayList<>());
        }

        // Step 3: Process products with image file references
        return processProductsWithImages(products, filenameToUrlMap);
    }

    /**
     * Upload image files and map filenames to URLs
     */
    private Map<String, String> uploadImageFiles(List<MultipartFile> imageFiles) throws IOException {
        Map<String, String> filenameToUrlMap = new HashMap<>();

        if (imageFiles == null || imageFiles.isEmpty()) {
            return filenameToUrlMap;
        }

        for (MultipartFile imageFile : imageFiles) {
            if (!imageFile.isEmpty()) {
                String originalFilename = imageFile.getOriginalFilename();
                if (originalFilename != null) {
                    String uploadedUrl = fileUploadService.uploadFile(imageFile);
                    filenameToUrlMap.put(originalFilename, uploadedUrl);
                }
            }
        }

        return filenameToUrlMap;
    }

    /**
     * Process products with image file mappings
     * 
     * Flow:
     * 1. For each product row:
     * a. Validate the row
     * b. Create Product entity with image filenames resolved to URLs
     * c. Associate images with product via cascading relationship
     * 2. Save all valid products (images saved via cascade)
     * 3. Return results with per-row success/failure status
     */
    private BulkUploadResult processProductsWithImages(
            List<BulkProductUploadRow> products,
            Map<String, String> filenameToUrlMap) {

        List<BulkUploadResult.RowResult> results = new ArrayList<>();
        List<Product> productsToSave = new ArrayList<>();
        List<BulkProductUploadRow> validOriginalRows = new ArrayList<>();

        int rowNumber = 1;
        for (BulkProductUploadRow row : products) {
            try {
                // Validate the row
                List<String> errors = BulkProductValidator.validate(row, rowNumber);
                if (!errors.isEmpty()) {
                    results.add(BulkUploadResult.RowResult.failure(
                            rowNumber,
                            row.getName(),
                            String.join("; ", errors)));
                    rowNumber++;
                    continue;
                }

                // Create product from validated row
                Product product = createProductFromRow(row);

                // Resolve and attach images for this product
                List<String> resolvedImageUrls = resolveImageFilenames(
                        row.getImageFilenames(),
                        filenameToUrlMap);

                if (resolvedImageUrls != null && !resolvedImageUrls.isEmpty()) {
                    List<ProductImage> productImages = new ArrayList<>();
                    for (int imgIndex = 0; imgIndex < resolvedImageUrls.size(); imgIndex++) {
                        ProductImage img = new ProductImage();
                        img.setImageUrl(resolvedImageUrls.get(imgIndex));
                        img.setProduct(product);
                        img.setIsPrimary(imgIndex == 0); // First image is primary
                        productImages.add(img);
                    }
                    // Attach images to product - will be saved via cascade when product is saved
                    product.setImages(productImages);
                }

                productsToSave.add(product);
                validOriginalRows.add(row);

            } catch (Exception e) {
                results.add(BulkUploadResult.RowResult.failure(
                        rowNumber,
                        row.getName(),
                        "Error processing row: " + e.getMessage()));
            }
            rowNumber++;
        }

        // Save all valid products (images will be saved via cascading)
        List<Product> savedProducts = new ArrayList<>();
        if (!productsToSave.isEmpty()) {
            // Debug: log counts to help diagnose test issues
            System.out.println("DEBUG parse: totalRows=" + products.size() + " validToSave=" + productsToSave.size());
            savedProducts = productRepository.saveAll(productsToSave);

            // Build success results for saved products using corresponding original rows
            for (int i = 0; i < savedProducts.size(); i++) {
                Product savedProduct = savedProducts.get(i);
                BulkProductUploadRow originalRow = validOriginalRows.get(i);

                results.add(BulkUploadResult.RowResult.success(
                        i + 1,
                        savedProduct.getId(),
                        originalRow.getName()));
            }
        }

        long successCount = savedProducts.size();
        long failureCount = results.stream()
                .filter(r -> !r.isSuccess())
                .count();
        int totalRows = rowNumber - 1;

        return new BulkUploadResult(
                totalRows,
                (int) successCount,
                (int) failureCount,
                results);
    }

    /**
     * Resolve image filenames to actual uploaded URLs
     */
    private List<String> resolveImageFilenames(List<String> filenames, Map<String, String> filenameToUrlMap) {
        if (filenames == null || filenames.isEmpty()) {
            return new ArrayList<>();
        }

        return filenames.stream()
                .filter(filename -> filename != null && !filename.isBlank())
                .map(filename -> {
                    // First try exact match
                    if (filenameToUrlMap.containsKey(filename)) {
                        return filenameToUrlMap.get(filename);
                    }

                    // Try case-insensitive match
                    return filenameToUrlMap.entrySet().stream()
                            .filter(e -> e.getKey().equalsIgnoreCase(filename))
                            .map(Map.Entry::getValue)
                            .findFirst()
                            .orElse(filename); // Return original filename if not found (will be validated later)
                })
                .collect(Collectors.toList());
    }

    /**
     * Parse CSV content and return list of product rows
     */
    private List<BulkProductUploadRow> parseCsvContent(String csvContent) throws IOException {
        List<BulkProductUploadRow> rows = new ArrayList<>();

        CSVFormat csvFormat = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setIgnoreHeaderCase(true)
                .setTrim(true)
                .build();

        try (StringReader reader = new StringReader(csvContent);
                CSVParser parser = new CSVParser(reader, csvFormat)) {

            for (CSVRecord record : parser) {
                try {
                    BulkProductUploadRow row = new BulkProductUploadRow();

                    // Get values with safe fallback to null if column doesn't exist
                    String name = getSafeValue(record, "name");
                    if (name == null || name.isBlank()) {
                        continue; // Skip rows without required name field
                    }
                    row.setName(name);

                    row.setDescription(getSafeValue(record, "description"));

                    // Parse price from string
                    try {
                        String priceStr = getSafeValue(record, "price");
                        row.setPrice(priceStr != null ? new BigDecimal(priceStr) : null);
                    } catch (NumberFormatException e) {
                        row.setPrice(null);
                    }

                    // Parse quantity from string
                    try {
                        String qtStr = getSafeValue(record, "quantity");
                        row.setQuantity(qtStr != null ? Integer.parseInt(qtStr) : null);
                    } catch (NumberFormatException e) {
                        row.setQuantity(null);
                    }

                    row.setSku(getSafeValue(record, "sku"));

                    // Parse category_id from string
                    try {
                        String catIdStr = getSafeValue(record, "category_id");
                        if (catIdStr != null && !catIdStr.isBlank()) {
                            row.setCategoryId(Long.parseLong(catIdStr));
                        }
                    } catch (NumberFormatException e) {
                        // Skip invalid category ID
                    }

                    String brand = getSafeValue(record, "brand");
                    if (brand != null && !brand.isBlank()) {
                        row.setBrand(brand);
                    }

                    // Parse image filenames (comma-separated in CSV)
                    String imageStr = getSafeValue(record, "image_filenames");
                    if (imageStr != null && !imageStr.isBlank()) {
                        List<String> imageFilenames = List.of(imageStr.split(",\\s*"));
                        row.setImageFilenames(imageFilenames);
                    }

                    rows.add(row);
                } catch (Exception e) {
                    // Skip rows with critical parsing errors
                    continue;
                }
            }
        }

        return rows;
    }

    /**
     * Safely get a value from CSV record, returning null if column doesn't exist
     */
    private String getSafeValue(CSVRecord record, String columnName) {
        try {
            Map<String, Integer> headerMap = record.getParser().getHeaderMap();
            if (headerMap != null && headerMap.containsKey(columnName)) {
                return record.get(columnName);
            }
        } catch (Exception e) {
            // Column doesn't exist or error reading
        }
        return null;
    }

    /**
     * Create product entity from row data
     */
    private Product createProductFromRow(BulkProductUploadRow row) {
        Product product = new Product();
        product.setName(row.getName());
        product.setDescription(row.getDescription());
        product.setPrice(row.getPrice());
        product.setQuantity(row.getQuantity());
        product.setSku(row.getSku());
        product.setCreatedAt(Instant.now());

        // Handle category
        if (row.getCategoryId() != null) {
            try {
                categoryRepository.findById(Objects.requireNonNull(row.getCategoryId()))
                        .ifPresent(product::setProductCategory);
            } catch (Exception e) {
                // Category not found, continue without it
            }
        }

        // Handle brand (auto-create if doesn't exist)
        if (row.getBrand() != null && !row.getBrand().isBlank()) {
            kood.eshop.product.entity.ProductBrand brand = brandRepository.findByName(row.getBrand())
                    .orElseGet(() -> {
                        kood.eshop.product.entity.ProductBrand newBrand = new kood.eshop.product.entity.ProductBrand();
                        newBrand.setName(row.getBrand());
                        newBrand.setCreatedAt(Instant.now());
                        return brandRepository.save(newBrand);
                    });
            product.setProductBrand(brand);
        }

        return product;
    }
}
