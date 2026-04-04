package kood.eshop.upload.service;

import java.io.IOException;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.AccessDeniedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermission;
import java.util.*;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileUploadService {

    private static final String FALLBACK_UPLOAD_DIR_NAME = "i-love-shopping-uploads";

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    @Value("${app.upload.baseUrl:http://localhost:8080/api/files}")
    private String baseUrl;

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "gif", "webp");
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg", "image/png", "image/gif", "image/webp");
    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024; // 5MB
    private static final long MIN_FILE_SIZE = 1; // 1 byte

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
            throw new IllegalArgumentException("File is too small (minimum 1 byte)");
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

        // Resolve a writable upload directory. Prefer the configured location,
        // but fall back to the system temp directory when the workspace mount is
        // read-only or owned by another user.
        Path uploadPath = getWritableUploadPath();

        // Save file
        Path filePath = uploadPath.resolve(uniqueFilename);
        try {
            try (var inputStream = fileUpload.getInputStream()) {
                Files.copy(inputStream, filePath, StandardCopyOption.REPLACE_EXISTING);
            }

            // Set file permissions (owner read/write, others read-only) - only on Unix-like
            // systems. This is best-effort and should not fail the upload if the
            // filesystem does not support POSIX permissions or access is restricted.
            try {
                Files.setPosixFilePermissions(filePath,
                        Set.of(PosixFilePermission.OWNER_READ,
                                PosixFilePermission.OWNER_WRITE,
                                PosixFilePermission.GROUP_WRITE,
                                PosixFilePermission.GROUP_READ,
                                PosixFilePermission.OTHERS_READ));
            } catch (UnsupportedOperationException | SecurityException e) {
                // Windows doesn't support POSIX permissions, which is fine
                System.out.println("POSIX file permissions not supported on this platform");
            } catch (IOException e) {
                // Best-effort hardening only. The file has already been written, so do not
                // fail the upload if permission tightening is not possible on this system.
                System.out.println("Unable to set POSIX permissions for uploaded file: " + filePath);
            }
        } catch (IOException e) {
            throw new IOException("Failed to upload file: " + originalFilename, e);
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
            try {
                urls.add(uploadFile(fileUpload));
            } catch (IOException | RuntimeException e) {
                try {
                    deleteFiles(urls);
                } catch (IOException ignored) {
                    // Best-effort rollback only; preserve the original failure.
                }
                throw e;
            }
        }
        return urls;
    }

    /**
     * Delete multiple files by URL. Best-effort cleanup for rollback scenarios.
     */
    public void deleteFiles(List<String> fileUrls) throws IOException {
        if (fileUrls == null || fileUrls.isEmpty()) {
            return;
        }

        IOException lastException = null;
        for (String fileUrl : fileUrls) {
            if (fileUrl == null || fileUrl.isBlank()) {
                continue;
            }

            try {
                deleteFile(fileUrl);
            } catch (IllegalArgumentException ignored) {
                // Ignore malformed URLs during rollback cleanup.
            } catch (IOException e) {
                lastException = e;
            }
        }

        if (lastException != null) {
            throw lastException;
        }
    }

    /**
     * Delete a file by URL
     */
    public void deleteFile(String fileUrl) throws IOException {
        if (fileUrl == null || fileUrl.isBlank()) {
            throw new IllegalArgumentException("Invalid file URL");
        }

        Path filePath = resolveSafeUploadFilePath(fileUrl);

        if (!Files.exists(filePath)) {
            return;
        }

        try {
            Files.delete(filePath);
        } catch (AccessDeniedException e) {
            makeWritableIfPossible(filePath);
            makeWritableIfPossible(filePath.getParent());

            try {
                Files.delete(filePath);
            } catch (AccessDeniedException retryException) {
                throw new IOException(
                        "Permission denied while deleting upload file. Ensure upload directory ownership/permissions allow backend write access: "
                                + filePath,
                        retryException);
            }
        }
    }

    private List<Path> getCandidateUploadPaths() {
        Path primary = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path fallback = Paths.get(System.getProperty("java.io.tmpdir"), FALLBACK_UPLOAD_DIR_NAME)
                .toAbsolutePath().normalize();

        if (primary.equals(fallback)) {
            return List.of(primary);
        }

        return List.of(primary, fallback);
    }

    private Path getWritableUploadPath() throws IOException {
        IOException lastError = null;

        for (Path candidate : getCandidateUploadPaths()) {
            try {
                Files.createDirectories(candidate);
                makeWritableIfPossible(candidate);

                if (Files.isWritable(candidate)) {
                    return candidate;
                }
            } catch (IOException e) {
                lastError = e;
            }
        }

        if (lastError != null) {
            throw new IOException("Failed to create a writable upload directory", lastError);
        }

        throw new IOException("Failed to create a writable upload directory");
    }

    private Path resolveSafeUploadFilePath(String fileUrl) {
        String filename = extractFilenameFromUrl(fileUrl);
        filename = URLDecoder.decode(filename, StandardCharsets.UTF_8).trim();

        if (filename.isEmpty() || filename.contains("..") || filename.contains("/") || filename.contains("\\")) {
            throw new IllegalArgumentException("Invalid file URL");
        }

        for (Path uploadPath : getCandidateUploadPaths()) {
            Path filePath = uploadPath.resolve(filename).normalize();

            if (!filePath.startsWith(uploadPath)) {
                continue;
            }

            if (Files.exists(filePath)) {
                return filePath;
            }
        }

        // If the file no longer exists, still return the primary resolved path so
        // rollback/delete callers can safely no-op when the file is absent.
        Path primaryPath = getCandidateUploadPaths().get(0);
        Path filePath = primaryPath.resolve(filename).normalize();

        if (!filePath.startsWith(primaryPath)) {
            throw new IllegalArgumentException("Invalid file URL");
        }

        return filePath;
    }

    private String extractFilenameFromUrl(String fileUrl) {
        String trimmed = fileUrl.trim();

        if (trimmed.startsWith(baseUrl + "/")) {
            return trimmed.substring((baseUrl + "/").length());
        }

        if (trimmed.startsWith("/api/files/")) {
            return trimmed.substring("/api/files/".length());
        }

        try {
            URI uri = URI.create(trimmed);
            String path = uri.getPath();
            if (path != null && path.contains("/api/files/")) {
                return path.substring(path.lastIndexOf("/api/files/") + "/api/files/".length());
            }
        } catch (IllegalArgumentException ignored) {
            // Fall through to strict validation below
        }

        throw new IllegalArgumentException("Invalid file URL");
    }

    private void makeWritableIfPossible(Path path) {
        if (path == null || !Files.exists(path)) {
            return;
        }

        try {
            if (Files.isDirectory(path)) {
                Files.setPosixFilePermissions(path,
                        Set.of(PosixFilePermission.OWNER_READ,
                                PosixFilePermission.OWNER_WRITE,
                                PosixFilePermission.OWNER_EXECUTE,
                                PosixFilePermission.GROUP_READ,
                                PosixFilePermission.GROUP_WRITE,
                                PosixFilePermission.GROUP_EXECUTE,
                                PosixFilePermission.OTHERS_READ,
                                PosixFilePermission.OTHERS_WRITE,
                                PosixFilePermission.OTHERS_EXECUTE));
            } else {
                Files.setPosixFilePermissions(path,
                        Set.of(PosixFilePermission.OWNER_READ,
                                PosixFilePermission.OWNER_WRITE,
                                PosixFilePermission.GROUP_READ,
                                PosixFilePermission.GROUP_WRITE,
                                PosixFilePermission.OTHERS_READ,
                                PosixFilePermission.OTHERS_WRITE));
            }
        } catch (UnsupportedOperationException | IOException ignored) {
            // Best-effort only
        }

        path.toFile().setWritable(true, false);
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
