package kood.eshop.admin.service;

import java.io.IOException;
import java.io.StringReader;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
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

    private enum ImageMappingMode {
        FILENAME,
        ORDER
    }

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
    @CacheEvict(value = { "admin-products", "products", "product", "product-search",
            "featured-products" }, allEntries = true)
    public BulkUploadResult bulkUploadJsonWithFiles(String productsJson, List<MultipartFile> imageFiles)
            throws IOException {
        return bulkUploadJsonWithFiles(productsJson, imageFiles, "filename", null);
    }

    @Transactional
    @CacheEvict(value = { "admin-products", "products", "product", "product-search",
            "featured-products" }, allEntries = true)
    public BulkUploadResult bulkUploadJsonWithFiles(String productsJson, List<MultipartFile> imageFiles,
            String imageMappingMode)
            throws IOException {
        return bulkUploadJsonWithFiles(productsJson, imageFiles, imageMappingMode, null);
    }

    @Transactional
    @CacheEvict(value = { "admin-products", "products", "product", "product-search",
            "featured-products" }, allEntries = true)
    public BulkUploadResult bulkUploadJsonWithFiles(String productsJson, List<MultipartFile> imageFiles,
            String imageMappingMode, String orderImageCounts)
            throws IOException {
        Map<String, String> filenameToUrlMap = new HashMap<>();
        ImageMappingMode mappingMode = parseMappingMode(imageMappingMode);

        try {
            // Step 1: Upload all image files
            filenameToUrlMap = uploadImageFiles(imageFiles);

            // Step 2: Parse JSON product data (lenient per-row parsing)
            List<BulkProductUploadRow> products = parseJsonContent(productsJson);

            if (mappingMode == ImageMappingMode.ORDER && imageFiles != null && !imageFiles.isEmpty()) {
                List<Integer> imageCounts = parseOrderImageCounts(orderImageCounts);
                applyOrderImageMapping(products, imageFiles, imageCounts);
            }

            if (products == null || products.isEmpty()) {
                return new BulkUploadResult(0, 0, 0, new ArrayList<>());
            }

            // Step 3: Process products with image file references
            return processProductsWithImages(products, filenameToUrlMap);
        } catch (Exception e) {
            rollbackUploadedFiles(filenameToUrlMap.values());
            if (e instanceof IOException ioException) {
                throw ioException;
            }
            if (e instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw new IOException("Bulk upload with files failed", e);
        }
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

                parseRequiredPositiveInt(node, "lengthMm").ifPresent(value -> row.setLengthMm(value.intValue()));
                parseRequiredPositiveInt(node, "widthMm").ifPresent(value -> row.setWidthMm(value.intValue()));
                parseRequiredPositiveInt(node, "heightMm").ifPresent(value -> row.setHeightMm(value.intValue()));
                parseRequiredPositiveInt(node, "weightGrams").ifPresent(value -> row.setWeightGrams(value.intValue()));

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
    @CacheEvict(value = { "admin-products", "products", "product", "product-search",
            "featured-products" }, allEntries = true)
    public BulkUploadResult bulkUploadCsvWithFiles(MultipartFile csvFile, List<MultipartFile> imageFiles)
            throws IOException {
        return bulkUploadCsvWithFiles(csvFile, imageFiles, "filename", null);
    }

    @Transactional
    @CacheEvict(value = { "admin-products", "products", "product", "product-search",
            "featured-products" }, allEntries = true)
    public BulkUploadResult bulkUploadCsvWithFiles(MultipartFile csvFile, List<MultipartFile> imageFiles,
            String imageMappingMode)
            throws IOException {
        return bulkUploadCsvWithFiles(csvFile, imageFiles, imageMappingMode, null);
    }

    @Transactional
    @CacheEvict(value = { "admin-products", "products", "product", "product-search",
            "featured-products" }, allEntries = true)
    public BulkUploadResult bulkUploadCsvWithFiles(MultipartFile csvFile, List<MultipartFile> imageFiles,
            String imageMappingMode, String orderImageCounts)
            throws IOException {
        Map<String, String> filenameToUrlMap = new HashMap<>();
        ImageMappingMode mappingMode = parseMappingMode(imageMappingMode);

        try {
            // Step 1: Upload all image files
            filenameToUrlMap = uploadImageFiles(imageFiles);

            // Step 2: Parse CSV product data
            String csvContent = new String(csvFile.getBytes());
            List<BulkProductUploadRow> products = parseCsvContent(csvContent);

            if (mappingMode == ImageMappingMode.ORDER && imageFiles != null && !imageFiles.isEmpty()) {
                List<Integer> imageCounts = parseOrderImageCounts(orderImageCounts);
                applyOrderImageMapping(products, imageFiles, imageCounts);
            }

            if (products == null || products.isEmpty()) {
                return new BulkUploadResult(0, 0, 0, new ArrayList<>());
            }

            // Step 3: Process products with image file references
            return processProductsWithImages(products, filenameToUrlMap);
        } catch (Exception e) {
            rollbackUploadedFiles(filenameToUrlMap.values());
            if (e instanceof IOException ioException) {
                throw ioException;
            }
            if (e instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw new IOException("Bulk upload with files failed", e);
        }
    }

    /**
     * Upload image files and map filenames to URLs
     */
    private Map<String, String> uploadImageFiles(List<MultipartFile> imageFiles) throws IOException {
        Map<String, String> filenameToUrlMap = new LinkedHashMap<>();
        List<String> uploadedUrls = new ArrayList<>();

        if (imageFiles == null || imageFiles.isEmpty()) {
            return filenameToUrlMap;
        }

        try {
            for (MultipartFile imageFile : imageFiles) {
                if (!imageFile.isEmpty()) {
                    String originalFilename = imageFile.getOriginalFilename();
                    if (originalFilename != null) {
                        String uploadedUrl = fileUploadService.uploadFile(imageFile);
                        uploadedUrls.add(uploadedUrl);
                        filenameToUrlMap.put(originalFilename, uploadedUrl);
                    }
                }
            }

            return filenameToUrlMap;
        } catch (IOException | RuntimeException e) {
            rollbackUploadedFiles(uploadedUrls);
            throw e;
        }
    }

    private ImageMappingMode parseMappingMode(String value) {
        if (value == null || value.isBlank()) {
            return ImageMappingMode.FILENAME;
        }
        if ("order".equalsIgnoreCase(value.trim())) {
            return ImageMappingMode.ORDER;
        }
        if ("filename".equalsIgnoreCase(value.trim())) {
            return ImageMappingMode.FILENAME;
        }
        throw new IllegalArgumentException("Unsupported imageMappingMode: " + value);
    }

    private List<Integer> parseOrderImageCounts(String orderImageCounts) throws IOException {
        if (orderImageCounts == null || orderImageCounts.isBlank()) {
            return List.of();
        }

        com.fasterxml.jackson.databind.JsonNode parsed = objectMapper.readTree(orderImageCounts);
        if (!parsed.isArray()) {
            throw new IllegalArgumentException("orderImageCounts must be a JSON array of integers");
        }

        List<Integer> counts = new ArrayList<>();
        for (com.fasterxml.jackson.databind.JsonNode node : parsed) {
            if (!node.canConvertToInt()) {
                throw new IllegalArgumentException("orderImageCounts must contain integers only");
            }
            int value = node.asInt();
            if (value < 0) {
                throw new IllegalArgumentException("orderImageCounts values must be zero or positive");
            }
            counts.add(value);
        }

        return counts;
    }

    private void applyOrderImageMapping(List<BulkProductUploadRow> products, List<MultipartFile> imageFiles,
            List<Integer> orderImageCounts) {
        if (products == null || products.isEmpty()) {
            return;
        }
        if (imageFiles == null || imageFiles.isEmpty()) {
            return;
        }

        if (orderImageCounts == null || orderImageCounts.isEmpty()) {
            int max = Math.min(products.size(), imageFiles.size());
            for (int index = 0; index < max; index++) {
                MultipartFile imageFile = imageFiles.get(index);
                String filename = imageFile.getOriginalFilename();
                if (filename == null || filename.isBlank()) {
                    continue;
                }
                products.get(index).setImageFilenames(List.of(filename));
            }
            return;
        }

        if (orderImageCounts.size() > products.size()) {
            throw new IllegalArgumentException("orderImageCounts has more entries than product rows");
        }

        int requestedTotal = orderImageCounts.stream().mapToInt(Integer::intValue).sum();
        if (requestedTotal > imageFiles.size()) {
            throw new IllegalArgumentException("orderImageCounts requests more images than uploaded files");
        }
        if (requestedTotal < imageFiles.size()) {
            throw new IllegalArgumentException("Some uploaded images are unassigned; adjust orderImageCounts");
        }

        int imagePointer = 0;
        for (int rowIndex = 0; rowIndex < products.size(); rowIndex++) {
            int countForRow = rowIndex < orderImageCounts.size() ? orderImageCounts.get(rowIndex) : 0;
            List<String> filenames = new ArrayList<>();
            for (int imageIndex = 0; imageIndex < countForRow && imagePointer < imageFiles.size(); imageIndex++) {
                String filename = imageFiles.get(imagePointer).getOriginalFilename();
                imagePointer++;
                if (filename != null && !filename.isBlank()) {
                    filenames.add(filename);
                }
            }
            products.get(rowIndex).setImageFilenames(filenames);
        }
    }

    /**
     * Roll back uploaded files by deleting their URLs. Best-effort cleanup only.
     */
    private void rollbackUploadedFiles(Iterable<String> uploadedUrls) {
        if (uploadedUrls == null) {
            return;
        }

        for (String uploadedUrl : uploadedUrls) {
            if (uploadedUrl == null || uploadedUrl.isBlank()) {
                continue;
            }

            try {
                fileUploadService.deleteFile(uploadedUrl);
            } catch (Exception ignored) {
                // Best-effort rollback only.
            }
        }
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
        List<Integer> validRowNumbers = new ArrayList<>();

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
                ResolutionResult resolution = resolveImageFilenames(
                        row.getImageFilenames(),
                        filenameToUrlMap);

                if (!filenameToUrlMap.isEmpty() && !resolution.getMissingFilenames().isEmpty()) {
                    results.add(BulkUploadResult.RowResult.failure(
                            rowNumber,
                            row.getName(),
                            "Missing uploaded image files: " + String.join(", ", resolution.getMissingFilenames())));
                    rowNumber++;
                    continue;
                }

                List<String> resolvedImageUrls = resolution.getResolvedUrls();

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
                validRowNumbers.add(rowNumber);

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
            savedProducts = productRepository.saveAll(productsToSave);

            // Build success results for saved products using corresponding original rows
            for (int i = 0; i < savedProducts.size(); i++) {
                Product savedProduct = savedProducts.get(i);
                BulkProductUploadRow originalRow = validOriginalRows.get(i);

                results.add(BulkUploadResult.RowResult.success(
                        validRowNumbers.get(i),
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
    /**
     * Result object for filename resolution
     */
    private static class ResolutionResult {
        private final List<String> resolvedUrls;
        private final List<String> missingFilenames;

        ResolutionResult(List<String> resolvedUrls, List<String> missingFilenames) {
            this.resolvedUrls = resolvedUrls;
            this.missingFilenames = missingFilenames;
        }

        List<String> getResolvedUrls() {
            return resolvedUrls;
        }

        List<String> getMissingFilenames() {
            return missingFilenames;
        }
    }

    /**
     * Resolve image filenames to actual uploaded URLs and collect missing names
     */
    private ResolutionResult resolveImageFilenames(List<String> filenames, Map<String, String> filenameToUrlMap) {
        List<String> resolved = new ArrayList<>();
        List<String> missing = new ArrayList<>();

        if (filenames == null || filenames.isEmpty()) {
            return new ResolutionResult(resolved, missing);
        }

        for (String filename : filenames) {
            if (filename == null || filename.isBlank())
                continue;

            // Exact match
            if (filenameToUrlMap.containsKey(filename)) {
                resolved.add(filenameToUrlMap.get(filename));
                continue;
            }

            // Case-insensitive match
            String found = filenameToUrlMap.entrySet().stream()
                    .filter(e -> e.getKey().equalsIgnoreCase(filename))
                    .map(Map.Entry::getValue)
                    .findFirst()
                    .orElse(null);

            if (found != null) {
                resolved.add(found);
            } else {
                missing.add(filename);
            }
        }

        return new ResolutionResult(resolved, missing);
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

                    parseRequiredPositiveInt(record, "lengthMm").ifPresent(value -> row.setLengthMm(value.intValue()));
                    parseRequiredPositiveInt(record, "widthMm").ifPresent(value -> row.setWidthMm(value.intValue()));
                    parseRequiredPositiveInt(record, "heightMm").ifPresent(value -> row.setHeightMm(value.intValue()));
                    parseRequiredPositiveInt(record, "weightGrams")
                            .ifPresent(value -> row.setWeightGrams(value.intValue()));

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
                        List<String> imageFilenames = java.util.Arrays.stream(imageStr.split(",\\s*"))
                                .filter(s -> s != null && !s.isBlank())
                                .map(String::trim)
                                .toList();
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
        if (row.getPrice() == null || row.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Price is required and must be greater than 0");
        }
        product.setPrice(row.getPrice());
        product.setQuantity(row.getQuantity());
        product.setSku(row.getSku());
        product.setCreatedAt(Instant.now());

        if (row.getLengthMm() <= 0 || row.getWidthMm() <= 0 || row.getHeightMm() <= 0 || row.getWeightGrams() <= 0) {
            throw new IllegalArgumentException(
                    "All dimensions and weight are required and must be positive integers for each product");
        }

        product.setDimensions(new kood.eshop.product.entity.Dimensions(
                row.getLengthMm(), row.getWidthMm(), row.getHeightMm()));
        product.setWeight(new kood.eshop.product.entity.Weight(row.getWeightGrams()));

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

    private java.util.Optional<Integer> parseRequiredPositiveInt(CSVRecord record, String columnName) {
        String value = getSafeValue(record, columnName);
        if (value == null || value.isBlank()) {
            return java.util.Optional.empty();
        }

        try {
            int parsed = Integer.parseInt(value.trim());
            if (parsed > 0) {
                return java.util.Optional.of(parsed);
            }
        } catch (NumberFormatException ignored) {
        }

        return java.util.Optional.empty();
    }

    private java.util.Optional<Integer> parseRequiredPositiveInt(com.fasterxml.jackson.databind.JsonNode node,
            String fieldName) {
        if (node == null || !node.has(fieldName) || node.get(fieldName).isNull()) {
            return java.util.Optional.empty();
        }

        try {
            int parsed = node.get(fieldName).asInt(Integer.MIN_VALUE);
            if (parsed > 0) {
                return java.util.Optional.of(parsed);
            }
        } catch (Exception ignored) {
        }

        return java.util.Optional.empty();
    }
}
