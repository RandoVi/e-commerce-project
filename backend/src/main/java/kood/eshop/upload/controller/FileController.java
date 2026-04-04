package kood.eshop.upload.controller;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.net.URLConnection;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * File serving controller
 * 
 * Handles GET requests for uploaded files.
 * Security: Prevents path traversal attacks by validating requested filename
 */
@RestController
@RequestMapping("/api/files")
public class FileController {

    private static final String FALLBACK_UPLOAD_DIR_NAME = "i-love-shopping-uploads";

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    @GetMapping("/{filename}")
    public ResponseEntity<Resource> serveFile(@PathVariable String filename) {
        try {
            // Security: Validate filename to prevent path traversal attacks
            if (filename == null || filename.isEmpty() ||
                    filename.contains("..") || filename.contains("/") || filename.contains("\\")) {
                return ResponseEntity.badRequest().build();
            }

            Resource resource;
            String contentType = null;

            Path filePath = resolveExistingUploadFilePath(filename);
            if (filePath == null) {
                return ResponseEntity.badRequest().build();
            }

            if (Files.exists(filePath) && Files.isRegularFile(filePath)) {
                contentType = Files.probeContentType(filePath);
                resource = new FileSystemResource(filePath);
            } else {
                ClassPathResource classPathResource = new ClassPathResource("uploads/" + filename);
                if (!classPathResource.exists() || !classPathResource.isReadable()) {
                    return ResponseEntity.notFound().build();
                }
                resource = classPathResource;
            }

            if (contentType == null) {
                contentType = URLConnection.guessContentTypeFromName(filename);
            }
            if (contentType == null) {
                contentType = "application/octet-stream";
            }

            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filename + "\"")
                    .header(HttpHeaders.CACHE_CONTROL, "public, max-age=31536000, immutable")
                    .body(resource);

        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    private Path resolveExistingUploadFilePath(String filename) {
        if (filename == null || filename.isEmpty() ||
                filename.contains("..") || filename.contains("/") || filename.contains("\\")) {
            return null;
        }

        Path primary = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path fallback = Paths.get(System.getProperty("java.io.tmpdir"), FALLBACK_UPLOAD_DIR_NAME)
                .toAbsolutePath().normalize();

        for (Path uploadPath : new Path[] { primary, fallback }) {
            Path filePath = uploadPath.resolve(filename).normalize();
            if (filePath.startsWith(uploadPath) && Files.exists(filePath) && Files.isRegularFile(filePath)) {
                return filePath;
            }
        }

        return primary.resolve(filename).normalize();
    }
}
