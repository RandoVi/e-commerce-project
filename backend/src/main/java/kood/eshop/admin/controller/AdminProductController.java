package kood.eshop.admin.controller;

import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import kood.eshop.admin.dto.AdminProductDTO;
import kood.eshop.admin.dto.CreateProductRequest;
import kood.eshop.admin.dto.UpdateProductRequest;
import kood.eshop.admin.dto.uploading.BulkProductUploadRequest;
import kood.eshop.admin.dto.uploading.BulkUploadResult;
import kood.eshop.admin.service.AdminDashboardService;
import kood.eshop.admin.service.BulkUploadWithFilesService;
import kood.eshop.common.dto.PaginatedResponse;
import kood.eshop.upload.service.FileUploadService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * Admin Product Management
 * Requires ADMIN role and 2FA
 */
@RestController
@RequestMapping("/api/admin/products")
@PreAuthorize("hasRole('ADMIN')")
public class AdminProductController {

	@Autowired
	private AdminDashboardService adminService;

	@Autowired
	private FileUploadService fileUploadService;

	@Autowired
	private BulkUploadWithFilesService bulkUploadWithFilesService;

	@GetMapping
	public ResponseEntity<PaginatedResponse<AdminProductDTO>> getAllProducts(
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size,
			@RequestParam(required = false) String search,
			@RequestParam(required = false) Long categoryId) {
		return ResponseEntity.ok(adminService.getAllProducts(page, size, search, categoryId));
	}

	@GetMapping("/{id}")
	public ResponseEntity<AdminProductDTO> getProductById(@PathVariable Long id) {
		return ResponseEntity.ok(adminService.getProductById(id));
	}

	@PostMapping
	public ResponseEntity<AdminProductDTO> createProduct(@Valid @RequestBody CreateProductRequest request) {
		return ResponseEntity.ok(adminService.createProduct(request));
	}

	/**
	 * Create new product with image upload (multipart/form-data)
	 * Form fields: name, description, price, quantity, sku, categoryId (optional),
	 * brand (optional), images (optional, multiple files)
	 */
	@PostMapping("/with-images")
	public ResponseEntity<?> createProductWithImages(
			@RequestParam String name,
			@RequestParam String description,
			@RequestParam BigDecimal price,
			@RequestParam int quantity,
			@RequestParam String sku,
			@RequestParam Long categoryId,
			@RequestParam List<Long> typeIds,
			@RequestParam(required = false) String brand,
			@RequestParam int lengthMm,
			@RequestParam int widthMm,
			@RequestParam int heightMm,
			@RequestParam int weightGrams,
			@RequestParam(required = false) List<MultipartFile> images) {
		List<String> imageUrls = new ArrayList<>();
		try {
			// Upload images if provided
			if (images != null && !images.isEmpty()) {
				imageUrls = fileUploadService.uploadFiles(images);
			}

			// Create product request with uploaded image URLs
			CreateProductRequest request = new CreateProductRequest(
					name, description, price, quantity, sku, categoryId, typeIds, brand, imageUrls,
					lengthMm, widthMm, heightMm, weightGrams);

			AdminProductDTO product = adminService.createProduct(request);
			return ResponseEntity.ok(product);
		} catch (Exception e) {
			try {
				fileUploadService.deleteFiles(imageUrls);
			} catch (Exception cleanupException) {
				// Best-effort rollback. Preserve the original error response.
			}
			return ResponseEntity.badRequest().body("Product creation failed: " + e.getMessage());
		}
	}

	@PutMapping("/{id}")
	public ResponseEntity<AdminProductDTO> updateProduct(@PathVariable Long id,
			@Valid @RequestBody UpdateProductRequest request) {
		return ResponseEntity.ok(adminService.updateProduct(id, request));
	}

	/**
	 * Update existing product with new image uploads
	 * Form fields: name, description, price, quantity, sku, categoryId (optional),
	 * brand (optional), existingImageUrls (optional, comma-separated URLs to keep),
	 * newImages (optional, new image files to add)
	 */
	@PutMapping("/{id}/with-images")
	public ResponseEntity<?> updateProductWithImages(
			@PathVariable Long id,
			@RequestParam String name,
			@RequestParam String description,
			@RequestParam BigDecimal price,
			@RequestParam int quantity,
			@RequestParam String sku,
			@RequestParam Long categoryId,
			@RequestParam List<Long> typeIds,
			@RequestParam(required = false) String brand,
			@RequestParam(required = false) boolean active,
			@RequestParam(required = false) Integer lengthMm,
			@RequestParam(required = false) Integer widthMm,
			@RequestParam(required = false) Integer heightMm,
			@RequestParam(required = false) Integer weightGrams,
			@RequestParam(required = false) List<String> existingImageUrls,
			@RequestParam(required = false) List<MultipartFile> newImages) {
		List<String> uploadedNewImageUrls = new ArrayList<>();
		try {
			List<String> allImageUrls = new ArrayList<>();

			// Add existing images that weren't removed
			if (existingImageUrls != null && !existingImageUrls.isEmpty()) {
				allImageUrls.addAll(existingImageUrls);
			}

			// Upload new images if provided
			if (newImages != null && !newImages.isEmpty()) {
				uploadedNewImageUrls = fileUploadService.uploadFiles(newImages);
				allImageUrls.addAll(uploadedNewImageUrls);
			}

			// Create update request with all image URLs
			UpdateProductRequest request = new UpdateProductRequest(
					name, description, price, quantity, sku, brand, categoryId, typeIds, allImageUrls, active,
					lengthMm, widthMm, heightMm, weightGrams);

			AdminProductDTO product = adminService.updateProduct(id, request);
			return ResponseEntity.ok(product);
		} catch (Exception e) {
			try {
				fileUploadService.deleteFiles(uploadedNewImageUrls);
			} catch (Exception cleanupException) {
				// Best-effort rollback. Preserve the original error response.
			}
			return ResponseEntity.badRequest().body("Product update failed: " + e.getMessage());
		}
	}

	/**
	 * Delete product
	 */
	@DeleteMapping("/{id}")
	public ResponseEntity<?> deleteProduct(@PathVariable Long id) {
		try {
			adminService.deleteProduct(id);
			return ResponseEntity.ok().build();
		} catch (IllegalStateException e) {
			return ResponseEntity.status(409).body(e.getMessage());
		} catch (RuntimeException e) {
			return ResponseEntity.badRequest().body("Product deletion failed");
		}
	}

	/**
	 * Bulk upload products via CSV with per-row validation
	 * CSV format:
	 * name,description,price,quantity,sku,category_id,brand(optional),image_urls(optional)
	 */
	@PostMapping("/bulk-upload-csv")
	public ResponseEntity<BulkUploadResult> bulkUploadCsv(@RequestParam("file") MultipartFile file) {
		try {
			if (file == null || file.isEmpty()) {
				return ResponseEntity.badRequest().build();
			}

			String originalName = file.getOriginalFilename();
			if (originalName == null || !originalName.toLowerCase().endsWith(".csv")) {
				return ResponseEntity.badRequest().build();
			}

			BulkUploadResult result = adminService.bulkUploadProductsCsv(file);
			return ResponseEntity.ok(result);
		} catch (Exception e) {
			return ResponseEntity.badRequest().body(null);
		}
	}

	/**
	 * Bulk upload products via JSON with per-row validation and image support
	 * Supports image URLs and auto-creates brands
	 */
	@PostMapping("/bulk-upload-json")
	public ResponseEntity<BulkUploadResult> bulkUploadJson(@Valid @RequestBody BulkProductUploadRequest request) {
		try {
			BulkUploadResult result = adminService.bulkUploadProductsJson(request);
			return ResponseEntity.ok(result);
		} catch (Exception e) {
			return ResponseEntity.badRequest().body(null);
		}
	}

	/**
	 * Legacy endpoint - bulk upload products via CSV (deprecated, use
	 * bulk-upload-csv)
	 */
	@PostMapping("/bulk-upload")
	public ResponseEntity<?> bulkUpload(@RequestParam("file") MultipartFile file) {
		try {
			BulkUploadResult result = adminService.bulkUploadProductsCsv(file);
			return ResponseEntity.ok(result);
		} catch (Exception e) {
			return ResponseEntity.badRequest().body("Upload failed: " + e.getMessage());
		}
	}

	/**
	 * Bulk upload with JSON products and image files
	 * 
	 * Multipart request with:
	 * - products: JSON string containing product data with image filenames
	 * - images: Multipart files (the actual image files)
	 * 
	 * JSON format:
	 * {
	 * "products": [
	 * {
	 * "name": "Product Name",
	 * "description": "...",
	 * "price": "29.99",
	 * "quantity": "100",
	 * "sku": "SKU-001",
	 * "categoryId": "1",
	 * "brand": "Brand Name",
	 * "imageFilenames": ["image1.jpg", "image2.jpg"]
	 * }
	 * ]
	 * }
	 */
	@PostMapping("/bulk-upload-json-with-files")
	public ResponseEntity<?> bulkUploadJsonWithFiles(
			@RequestParam("products") String productsJson,
			@RequestParam(value = "imageMappingMode", defaultValue = "filename") String imageMappingMode,
			@RequestParam(value = "orderImageCounts", required = false) String orderImageCounts,
			@RequestParam(value = "images", required = false) List<MultipartFile> imageFiles) {
		try {
			BulkUploadResult result = bulkUploadWithFilesService.bulkUploadJsonWithFiles(productsJson, imageFiles,
					imageMappingMode, orderImageCounts);
			return ResponseEntity.ok(result);
		} catch (IllegalArgumentException e) {
			return ResponseEntity.badRequest().body("Upload failed: " + e.getMessage());
		} catch (Exception e) {
			return ResponseEntity.internalServerError().body("Upload error: " + e.getMessage());
		}
	}

	public ResponseEntity<?> bulkUploadJsonWithFiles(String productsJson, List<MultipartFile> imageFiles) {
		try {
			BulkUploadResult result = bulkUploadWithFilesService.bulkUploadJsonWithFiles(productsJson, imageFiles);
			return ResponseEntity.ok(result);
		} catch (IllegalArgumentException e) {
			return ResponseEntity.badRequest().body("Upload failed: " + e.getMessage());
		} catch (Exception e) {
			return ResponseEntity.internalServerError().body("Upload error: " + e.getMessage());
		}
	}

	/**
	 * Bulk upload with CSV products and image files
	 * 
	 * Multipart request with:
	 * - csvFile: CSV file with product data referencing images
	 * - images: Multipart files (the actual image files)
	 * 
	 * CSV format:
	 * name,description,price,quantity,sku,category_id,brand,image_filenames
	 * "Chair","Comfy
	 * chair",29.99,100,"CHAIR-001","1","Furniture","chair1.jpg,chair2.jpg"
	 * "Desk","Standing desk",199.99,50,"DESK-001","1","Furniture","desk.jpg"
	 * 
	 * Image filenames are comma-separated references to uploaded files
	 */
	@PostMapping("/bulk-upload-csv-with-files")
	public ResponseEntity<?> bulkUploadCsvWithFiles(
			@RequestParam("csvFile") MultipartFile csvFile,
			@RequestParam(value = "imageMappingMode", defaultValue = "filename") String imageMappingMode,
			@RequestParam(value = "orderImageCounts", required = false) String orderImageCounts,
			@RequestParam(value = "images", required = false) List<MultipartFile> imageFiles) {
		try {
			if (csvFile.isEmpty()) {
				return ResponseEntity.badRequest().body("CSV file is required");
			}

			String originalName = csvFile.getOriginalFilename();
			if (originalName == null || !originalName.toLowerCase().endsWith(".csv")) {
				return ResponseEntity.badRequest().body("Invalid CSV file");
			}

			BulkUploadResult result = bulkUploadWithFilesService.bulkUploadCsvWithFiles(csvFile, imageFiles,
					imageMappingMode, orderImageCounts);
			return ResponseEntity.ok(result);
		} catch (IllegalArgumentException e) {
			return ResponseEntity.badRequest().body("Upload failed: " + e.getMessage());
		} catch (Exception e) {
			return ResponseEntity.internalServerError().body("Upload error: " + e.getMessage());
		}
	}

	public ResponseEntity<?> bulkUploadCsvWithFiles(MultipartFile csvFile, List<MultipartFile> imageFiles) {
		try {
			if (csvFile.isEmpty()) {
				return ResponseEntity.badRequest().body("CSV file is required");
			}

			String originalName = csvFile.getOriginalFilename();
			if (originalName == null || !originalName.toLowerCase().endsWith(".csv")) {
				return ResponseEntity.badRequest().body("Invalid CSV file");
			}

			BulkUploadResult result = bulkUploadWithFilesService.bulkUploadCsvWithFiles(csvFile, imageFiles);
			return ResponseEntity.ok(result);
		} catch (IllegalArgumentException e) {
			return ResponseEntity.badRequest().body("Upload failed: " + e.getMessage());
		} catch (Exception e) {
			return ResponseEntity.internalServerError().body("Upload error: " + e.getMessage());
		}
	}
}
