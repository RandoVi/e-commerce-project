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

import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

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

        System.out.println("[SuperAdminInitializer] Checking for SUPER_ADMIN users...");
        System.out.println("[SuperAdminInitializer] Super admin exists: " + superAdminExists);

        // Debug: print all users and their admin tiers
        userRepository.findAll().forEach(user -> System.out.println("[SuperAdminInitializer] User: " + user.getEmail() +
                ", adminTier: " + user.getAdminTier() +
                ", requiresSetup: " + user.isRequiresAdminSetup()));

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
            System.out.println("[SuperAdminInitializer] Found existing user: " + initialAdminEmail +
                    " with tier: " + existingUser.getAdminTier());

            // If user exists and is admin tier (ADMIN, not yet SUPER_ADMIN), promote them
            if (existingUser.isAdmin() && !existingUser.isSuperAdmin()) {
                System.out.println("[SuperAdminInitializer] Promoting " + initialAdminEmail +
                        " from ADMIN to SUPER_ADMIN");
                existingUser.setAdminTier(AdminTier.SUPER_ADMIN);
                userRepository.save(existingUser);
                System.out.println("[SuperAdminInitializer] Promotion complete. User is now SUPER_ADMIN");
                return;
            }

            // If already SUPER_ADMIN, no action needed (shouldn't happen due to first
            // check)
            if (existingUser.isSuperAdmin()) {
                System.out.println("[SuperAdminInitializer] User " + initialAdminEmail +
                        " is already SUPER_ADMIN");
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
        System.out.println("[SuperAdminInitializer] Creating new SUPER_ADMIN account: " + initialAdminEmail);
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

        System.out.println("\n");
        System.out.println("=========================================================");
        System.out.println("Super Admin Account Initialized");
        System.out.println("=========================================================");
        System.out.println("Email: " + initialAdminEmail);
        System.out.println("Temporary Password: " + tempPassword);
        System.out.println("=========================================================");
        System.out.println("IMPORTANT: Save this temporary password securely!");
        System.out.println("On first login, you will be required to:");
        System.out.println("  1. Set a new permanent password (min 12 chars)");
        System.out.println("  2. Enable 2FA (with backup codes)");
        System.out.println("The temporary password will be invalidated after setup.");
        System.out.println("=========================================================\n");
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
