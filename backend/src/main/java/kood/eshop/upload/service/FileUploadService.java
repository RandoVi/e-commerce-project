package kood.eshop.upload.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.PosixFilePermission;
import java.util.*;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileUploadService {

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    @Value("${app.upload.baseUrl:http://localhost:8080/api/files}")
    private String baseUrl;

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "gif", "webp");
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg", "image/png", "image/gif", "image/webp");
    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024; // 5MB
    private static final long MIN_FILE_SIZE = 1024; // 1KB

    /**
     * Upload a single file and return the accessible URL
     * 
     * Security checks:
     * - Filename sanitization (prevents path traversal)
     * - File size validation
     * - File extension validation
     * - Content-type validation
     * - Creates directory if needed with proper permissions
     */
    public String uploadFile(MultipartFile fileUpload) throws IOException {
        if (fileUpload.isEmpty()) {
            throw new IllegalArgumentException("File is empty");
        }

        // Check file size
        long fileSize = fileUpload.getSize();
        if (fileSize > MAX_FILE_SIZE) {
            throw new IllegalArgumentException("File size exceeds maximum allowed size of 5MB");
        }
        if (fileSize < MIN_FILE_SIZE) {
            throw new IllegalArgumentException("File is too small (minimum 1KB)");
        }

        String originalFilename = fileUpload.getOriginalFilename();
        if (originalFilename == null || originalFilename.isEmpty()) {
            throw new IllegalArgumentException("Invalid filename");
        }

        // Validate file extension
        String fileExtension = getFileExtension(originalFilename).toLowerCase();
        if (!ALLOWED_EXTENSIONS.contains(fileExtension)) {
            throw new IllegalArgumentException("File type not allowed. Allowed types: " + ALLOWED_EXTENSIONS);
        }

        // Validate content-type
        String contentType = fileUpload.getContentType();
        if (contentType != null && !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase())) {
            throw new IllegalArgumentException("Invalid file content-type: " + contentType);
        }

        // Generate unique filename with sanitization
        String uniqueFilename = generateUniqueFilename(originalFilename);

        // Create upload directory if it doesn't exist
        Path uploadPath = Paths.get(uploadDir);
        try {
            Files.createDirectories(uploadPath);
        } catch (IOException e) {
            throw new IOException("Failed to create upload directory", e);
        }

        // Save file
        Path filePath = uploadPath.resolve(uniqueFilename);
        try {
            fileUpload.transferTo(Objects.requireNonNull(filePath));

            // Set file permissions (owner read/write, others read-only) - only on Unix-like
            // systems
            try {
                Files.setPosixFilePermissions(filePath,
                        Set.of(PosixFilePermission.OWNER_READ,
                                PosixFilePermission.OWNER_WRITE,
                                PosixFilePermission.GROUP_READ,
                                PosixFilePermission.OTHERS_READ));
            } catch (UnsupportedOperationException e) {
                // Windows doesn't support POSIX permissions, which is fine
                System.out.println("POSIX file permissions not supported on this platform");
            }
        } catch (IOException e) {
            throw new IOException("Failed to upload file", e);
        }

        // Return accessible URL
        return baseUrl + "/" + uniqueFilename;
    }

    /**
     * Upload multiple files and return list of URLs
     */
    public List<String> uploadFiles(List<MultipartFile> files) throws IOException {
        List<String> urls = new ArrayList<>();
        for (MultipartFile fileUpload : files) {
            urls.add(uploadFile(fileUpload));
        }
        return urls;
    }

    /**
     * Delete a file by URL
     */
    public void deleteFile(String fileUrl) throws IOException {
        if (fileUrl == null || !fileUrl.startsWith(baseUrl)) {
            throw new IllegalArgumentException("Invalid file URL");
        }

        String filename = fileUrl.substring(baseUrl.length() + 1);
        Path filePath = Paths.get(uploadDir).resolve(filename);

        if (Files.exists(filePath)) {
            Files.delete(filePath);
        }
    }

    private String getFileExtension(String filename) {
        return filename.substring(filename.lastIndexOf('.') + 1);
    }

    private String generateUniqueFilename(String originalFilename) {
        // Sanitize filename: remove special characters and path traversal attempts
        String sanitized = originalFilename
                .replaceAll("\\\\", "/") // Replace backslashes with forward slashes
                .replaceAll(".*[\\\\\\/]", "") // Remove any path components
                .replaceAll("[^a-zA-Z0-9._-]", "") // Remove special characters
                .replaceAll("\\.+", ".") // Replace multiple dots with single dot
                .replaceAll("^\\.+", ""); // Remove leading dots

        if (sanitized.isEmpty()) {
            sanitized = "file";
        }

        String timestamp = System.currentTimeMillis() + "";
        String uuid = UUID.randomUUID().toString().substring(0, 8);
        String nameWithoutExtension = sanitized.substring(0,
                sanitized.lastIndexOf('.') > 0 ? sanitized.lastIndexOf('.') : sanitized.length());
        String extension = sanitized.lastIndexOf('.') > 0 ? sanitized.substring(sanitized.lastIndexOf('.')) : ".bin";
        return nameWithoutExtension + "_" + timestamp + "_" + uuid + extension;
    }
}
