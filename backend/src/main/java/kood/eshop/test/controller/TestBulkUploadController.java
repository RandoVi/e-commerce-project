package kood.eshop.test.controller;

import java.io.IOException;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import kood.eshop.admin.dto.uploading.BulkUploadResult;
import kood.eshop.admin.service.BulkUploadWithFilesService;

/**
 * Test endpoints (public) for exercising bulk upload with files during
 * integration tests.
 * These are intentionally under /api/test/** so they bypass normal auth in
 * development.
 */
@RestController
@RequestMapping("/api/test")
public class TestBulkUploadController {

    @Autowired
    private BulkUploadWithFilesService bulkUploadWithFilesService;

    @PostMapping("/bulk-upload-csv-with-files")
    public ResponseEntity<?> csvWithFiles(@RequestParam("csvFile") MultipartFile csvFile,
            @RequestParam(value = "images", required = false) List<MultipartFile> imageFiles) {
        try {
            BulkUploadResult result = bulkUploadWithFilesService.bulkUploadCsvWithFiles(csvFile, imageFiles);
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (IOException e) {
            return ResponseEntity.internalServerError().body(e.getMessage());
        }
    }

    @PostMapping("/bulk-upload-json-with-files")
    public ResponseEntity<?> jsonWithFiles(
            @RequestParam(value = "products", required = false) String productsJson,
            @RequestParam(value = "productsFile", required = false) MultipartFile productsFile,
            @RequestParam(value = "images", required = false) List<MultipartFile> imageFiles) {
        try {
            String json = productsJson;
            if ((json == null || json.isBlank()) && productsFile != null && !productsFile.isEmpty()) {
                json = new String(productsFile.getBytes());
            }
            if (json == null || json.isBlank()) {
                return ResponseEntity.badRequest().body("products JSON is required");
            }
            BulkUploadResult result = bulkUploadWithFilesService.bulkUploadJsonWithFiles(json, imageFiles);
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (IOException e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().body("An unexpected error occurred: " + e.getMessage());
        }
    }
}
