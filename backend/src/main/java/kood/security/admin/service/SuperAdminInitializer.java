package kood.security.admin.service;

import kood.security.auth.entity.UserInfo;
import kood.security.auth.repository.UserRepository;
import kood.security.encryption.EmailHashService;
import kood.security.util.enums.AdminTier;
import kood.security.util.enums.AuthType;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.util.Set;
import java.nio.file.attribute.PosixFilePermissions;
import java.nio.charset.StandardCharsets;
import java.nio.file.StandardOpenOption;

/**
 * Initializes the first super admin account on application startup if none
 * exists.
 * <p>
 * The temporary credentials file is treated as the source of truth for whether
 * the bootstrap flow has already run. If the file already exists, startup will
 * not create a new super admin account.
 * Uses environment variables: ADMIN_EMAIL and ADMIN_INITIAL_TEMP_PASSWORD
 */
@Component
public class SuperAdminInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailHashService emailHashService;

    private static final Logger logger = LoggerFactory.getLogger(SuperAdminInitializer.class);

    @Value("${app.admin.initial-email:admin@example.com}")
    private String initialAdminEmail;

    @Value("${app.admin.create-default:true}")
    private boolean createDefaultAdmin;

    @Value("${app.admin.temp-file-path:backend/superadmin_temp.txt}")
    private String tempCredentialsFilePath;

    public SuperAdminInitializer(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            EmailHashService emailHashService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailHashService = emailHashService;
    }

    @Override
    public void run(String... args) throws Exception {
        Path credentialsFile = getSuperAdminTempFilePath();

        if (Files.exists(credentialsFile)) {
            ensureTemporaryCredentialsFileReadable(credentialsFile);
            logger.info("Super admin credentials file already exists at {}. Skipping initialization.",
                    credentialsFile);
            return;
        }

        // Check if super admin already exists
        UserInfo existingSuperAdmin = userRepository.findAll().stream()
                .filter(UserInfo::isSuperAdmin)
                .findFirst()
                .orElse(null);
        boolean superAdminExists = existingSuperAdmin != null;

        logger.info("Checking for SUPER_ADMIN users...");
        logger.info("Super admin exists: {}", superAdminExists);

        // Debug: log user counts (avoid printing emails in startup logs)
        logger.debug("Existing users count: {}", userRepository.count());

        if (superAdminExists) {
            ensurePendingSuperAdminCredentialsFile();
            System.out.println("[SuperAdminInitializer] Super admin already exists. Skipping initialization.");
            return;
        }

        // Check if the admin account already exists as ADMIN tier and needs promotion
        // to SUPER_ADMIN
        // This ALWAYS runs regardless of createDefaultAdmin flag to fix tier mismatches
        String adminEmailHash = emailHashService.generateEmailHash(initialAdminEmail);
        UserInfo existingUser = userRepository.findByEmailHash(adminEmailHash).orElse(null);

        if (existingUser != null) {
            logger.info("Found existing user for initial admin email with tier: {}", existingUser.getAdminTier());

            // If user exists and is admin tier (ADMIN, not yet SUPER_ADMIN), promote them
            if (existingUser.isAdmin() && !existingUser.isSuperAdmin()) {
                logger.info("Promoting initial admin user from ADMIN to SUPER_ADMIN");
                existingUser.setAdminTier(AdminTier.SUPER_ADMIN);
                existingUser.setRequiresAdminSetup(true);

                String promotedTempPassword = generateTemporaryPassword();
                LocalDateTime promotedTempExpiry = LocalDateTime.now().plusHours(48);
                existingUser.setTempPassword(passwordEncoder.encode(promotedTempPassword));
                existingUser.setTempPasswordExpiresAt(promotedTempExpiry);
                existingUser.setPromotedAt(LocalDateTime.now());

                userRepository.save(existingUser);
                writeTemporaryCredentialsFile(existingUser.getEmail(), promotedTempPassword, promotedTempExpiry);
                logger.info("Promotion complete. User is now SUPER_ADMIN");
                return;
            }

            // If already SUPER_ADMIN, no action needed (shouldn't happen due to first
            // check)
            if (existingUser.isSuperAdmin()) {
                logger.info("User is already SUPER_ADMIN");
                ensurePendingSuperAdminCredentialsFile();
                return;
            }
        }

        // Check if we should create a default admin (only if no existing admin found)
        if (!createDefaultAdmin) {
            System.out.println(
                    "[SuperAdminInitializer] Admin initialization disabled. Set 'app.admin.create-default=true' to enable.");
            return;
        }

        // Create new super admin account as SUPER_ADMIN from the start
        // They will still need to complete setup (password + 2FA)
        logger.info("Creating new SUPER_ADMIN account: {}", initialAdminEmail);
        UserInfo superAdmin = new UserInfo();
        superAdmin.setEmail(initialAdminEmail);
        superAdmin.setAuthType(AuthType.PASSWORD);
        superAdmin.setAdminTier(AdminTier.SUPER_ADMIN); // Set as SUPER_ADMIN from creation
        superAdmin.setRoles(List.of("ADMIN", "USER"));
        superAdmin.setEnabled(true);
        superAdmin.setAccountNonExpired(true);
        superAdmin.setAccountNonLocked(true);
        superAdmin.setCredentialsNonExpired(true);
        superAdmin.setEmailVerified(true);
        superAdmin.setRequiresAdminSetup(true); // Still requires password + 2FA setup
        // Generate and set email hash for O(1) lookup
        superAdmin.setEmailHash(adminEmailHash);

        String tempPassword = generateTemporaryPassword();
        superAdmin.setTempPassword(passwordEncoder.encode(tempPassword));
        superAdmin.setTempPasswordExpiresAt(LocalDateTime.now().plusHours(48)); // 48 hours for setup
        superAdmin.setPromotedAt(LocalDateTime.now());

        userRepository.save(superAdmin);

        writeTemporaryCredentialsFile(superAdmin.getEmail(), tempPassword, superAdmin.getTempPasswordExpiresAt());

        logger.warn(
                "On first login, the super admin must set a new permanent password (min 12 chars) and enable 2FA. Temporary password expires in 48 hours.");
    }

    public boolean ensurePendingSuperAdminCredentialsFile() {
        UserInfo pendingSuperAdmin = userRepository.findAll().stream()
                .filter(UserInfo::isSuperAdmin)
                .filter(UserInfo::isRequiresAdminSetup)
                .findFirst()
                .orElse(null);

        if (pendingSuperAdmin == null) {
            return false;
        }

        Path superAdminTempFile = getSuperAdminTempFilePath();

        if (Files.exists(superAdminTempFile)) {
            ensureTemporaryCredentialsFileReadable(superAdminTempFile);
            return true;
        }

        String previousTempPassword = pendingSuperAdmin.getTempPassword();
        LocalDateTime previousExpiry = pendingSuperAdmin.getTempPasswordExpiresAt();
        String regeneratedPassword = generateTemporaryPassword();
        LocalDateTime newExpiry = LocalDateTime.now().plusHours(48);

        try {
            pendingSuperAdmin.setTempPassword(passwordEncoder.encode(regeneratedPassword));
            pendingSuperAdmin.setTempPasswordExpiresAt(newExpiry);
            userRepository.save(pendingSuperAdmin);

            boolean fileWritten = writeTemporaryCredentialsFile(pendingSuperAdmin.getEmail(), regeneratedPassword,
                    newExpiry);
            if (!fileWritten) {
                throw new IllegalStateException("Failed to write super admin temporary credentials file");
            }

            logger.warn("superadmin_temp.txt was missing; regenerated temporary credentials at {}",
                    superAdminTempFile);
            return true;
        } catch (Exception e) {
            try {
                pendingSuperAdmin.setTempPassword(previousTempPassword);
                pendingSuperAdmin.setTempPasswordExpiresAt(previousExpiry);
                userRepository.save(pendingSuperAdmin);
            } catch (Exception rollbackException) {
                logger.error("Failed to rollback temporary password after file regeneration error: {}",
                        rollbackException.getMessage());
            }

            logger.warn("Failed to regenerate superadmin_temp.txt for pending SUPER_ADMIN setup: {}",
                    e.getMessage());
            return false;
        }
    }

    private Path getSuperAdminTempFilePath() {
        Path configuredPath = Path.of(tempCredentialsFilePath).normalize();

        if (configuredPath.isAbsolute()) {
            return configuredPath.toAbsolutePath().normalize();
        }

        Path currentWorkingDirectory = Path.of("").toAbsolutePath().normalize();

        if (configuredPath.getNameCount() > 0
                && "backend".equals(configuredPath.getName(0).toString())
                && currentWorkingDirectory.getFileName() != null
                && "backend".equals(currentWorkingDirectory.getFileName().toString())) {
            configuredPath = configuredPath.subpath(1, configuredPath.getNameCount());
        }

        return currentWorkingDirectory.resolve(configuredPath).normalize();
    }

    public Path getResolvedTempCredentialsFilePath() {
        return getSuperAdminTempFilePath();
    }

    private boolean writeTemporaryCredentialsFile(String email, String tempPassword, LocalDateTime expiresAt) {
        Path superAdminTempFile = getSuperAdminTempFilePath();

        try {
            Path parentDirectory = superAdminTempFile.getParent();
            if (parentDirectory != null) {
                Files.createDirectories(parentDirectory);
            }

            String content = "Email: " + email + "\nTemporary Password: " + tempPassword + "\nExpires At: "
                    + expiresAt + "\n";

            Files.writeString(superAdminTempFile, content, StandardCharsets.UTF_8, StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);

            try {
                Set<PosixFilePermission> perms = PosixFilePermissions.fromString("rw-r--r--");
                Files.setPosixFilePermissions(superAdminTempFile, perms);
            } catch (UnsupportedOperationException ignored) {
                // File system may not support POSIX permissions
            }

            logger.warn("Super admin initialized. Temporary credentials written to {}. Remove file after use.",
                    superAdminTempFile);
            return true;
        } catch (Exception e) {
            logger.warn("Super admin initialized but failed to write temporary credentials to file: {}",
                    e.getMessage());
            logger.warn(
                    "IMPORTANT: Temporary password was generated but could not be saved to disk. Retrieve it from application initialization flow.");
            return false;
        }
    }

    protected String generateTemporaryPassword() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!@#$%^&*";
        StringBuilder password = new StringBuilder();
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = 0; i < 16; i++) {
            password.append(chars.charAt(random.nextInt(chars.length())));
        }
        return password.toString();
    }

    private void ensureTemporaryCredentialsFileReadable(Path credentialsFile) {
        try {
            Set<PosixFilePermission> perms = PosixFilePermissions.fromString("rw-r--r--");
            Files.setPosixFilePermissions(credentialsFile, perms);
        } catch (UnsupportedOperationException ignored) {
            // Non-POSIX file systems do not support explicit chmod-style permission
            // updates.
        } catch (Exception e) {
            logger.warn("Unable to normalize permissions for {}: {}", credentialsFile, e.getMessage());
        }
    }
}
