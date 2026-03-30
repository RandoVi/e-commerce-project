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
import java.util.Random;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.util.Set;
import java.nio.file.attribute.PosixFilePermissions;

/**
 * Initializes the first super admin account on application startup if none
 * exists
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
        // Check if super admin already exists
        boolean superAdminExists = userRepository.findAll().stream()
                .anyMatch(user -> user.isSuperAdmin());

        logger.info("Checking for SUPER_ADMIN users...");
        logger.info("Super admin exists: {}", superAdminExists);

        // Debug: log user counts (avoid printing emails in startup logs)
        logger.debug("Existing users count: {}", userRepository.count());

        if (superAdminExists) {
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
                userRepository.save(existingUser);
                logger.info("Promotion complete. User is now SUPER_ADMIN");
                return;
            }

            // If already SUPER_ADMIN, no action needed (shouldn't happen due to first
            // check)
            if (existingUser.isSuperAdmin()) {
                logger.info("User is already SUPER_ADMIN");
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
        String emailHash = emailHashService.generateEmailHash(initialAdminEmail);
        superAdmin.setEmailHash(emailHash);

        String tempPassword = generateTemporaryPassword();
        superAdmin.setTempPassword(passwordEncoder.encode(tempPassword));
        superAdmin.setTempPasswordExpiresAt(LocalDateTime.now().plusHours(48)); // 48 hours for setup
        superAdmin.setPromotedAt(LocalDateTime.now());

        userRepository.save(superAdmin);

        // Persist the temporary password to a local file with restrictive permissions
        try {
            Path out = Path.of("superadmin_temp.txt");
            String content = "Email: " + initialAdminEmail + "\nTemporary Password: " + tempPassword + "\nExpires At: "
                    + superAdmin.getTempPasswordExpiresAt() + "\n";
            Files.writeString(out, content);
            // Attempt to set POSIX permissions to rw------- where supported
            try {
                Set<PosixFilePermission> perms = PosixFilePermissions.fromString("rw-------");
                Files.setPosixFilePermissions(out, perms);
            } catch (UnsupportedOperationException ignored) {
                // File system may not support POSIX permissions; that's okay for non-POSIX
                // systems
            }

            logger.warn("Super admin initialized. Temporary credentials written to {}. Remove file after use.",
                    out.toAbsolutePath());
        } catch (Exception e) {
            logger.warn("Super admin initialized but failed to write temporary credentials to file: {}",
                    e.getMessage());
            // Do not log the password; instruct operator to retrieve it via other means
            logger.warn(
                    "IMPORTANT: Temporary password was generated but could not be saved to disk. Retrieve it from application initialization flow.");
        }

        logger.warn(
                "On first login, the super admin must set a new permanent password (min 12 chars) and enable 2FA. Temporary password expires in 48 hours.");
    }

    private String generateTemporaryPassword() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!@#$%^&*";
        StringBuilder password = new StringBuilder();
        Random random = new Random();
        for (int i = 0; i < 16; i++) {
            password.append(chars.charAt(random.nextInt(chars.length())));
        }
        return password.toString();
    }
}
