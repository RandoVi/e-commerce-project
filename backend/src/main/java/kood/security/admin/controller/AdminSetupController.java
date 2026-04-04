package kood.security.admin.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import kood.config.EncryptedFieldHelper;
import kood.security.admin.dto.AdminSetupRequest;
import kood.security.admin.service.AdminAccountSetupService;
import kood.security.admin.service.AdminPromotionService;
import kood.security.admin.service.SuperAdminInitializer;
import kood.security.auth.entity.UserInfo;
import kood.security.auth.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * Admin account setup controller
 * Handles initial admin password setup upon first login
 * 2FA setup is handled by the standard /api/2fa endpoints
 */
@RestController
@RequestMapping("/api/admin/setup")
public class AdminSetupController {

        private final UserRepository userRepository;
        private final AdminAccountSetupService adminSetupService;
        private final AdminPromotionService adminPromotionService;
        private final SuperAdminInitializer superAdminInitializer;
        private final EncryptedFieldHelper encryptedFieldHelper;

        public AdminSetupController(
                        UserRepository userRepository,
                        AdminAccountSetupService adminSetupService,
                        AdminPromotionService adminPromotionService,
                        SuperAdminInitializer superAdminInitializer,
                        EncryptedFieldHelper encryptedFieldHelper) {
                this.userRepository = userRepository;
                this.adminSetupService = adminSetupService;
                this.adminPromotionService = adminPromotionService;
                this.superAdminInitializer = superAdminInitializer;
                this.encryptedFieldHelper = encryptedFieldHelper;
        }

        /**
         * Check if current admin requires setup
         */
        @GetMapping("/status")
        public ResponseEntity<?> checkSetupStatus() {
                try {
                        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
                        if (auth == null || !auth.isAuthenticated()) {
                                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                                                .body(Map.of("error", "Not authenticated"));
                        }

                        String emailFromAuth = auth.getName();

                        UserInfo user = encryptedFieldHelper.findUserByEmail(emailFromAuth, userRepository)
                                        .orElse(null);

                        if (user == null) {
                                System.out.println("[AdminSetupController] User not found for email: " + emailFromAuth);
                                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                                                .body(Map.of("error", "User not found"));
                        }

                        System.out.println("[AdminSetupController] User found: " + user.getEmail()
                                        + ", requiresAdminSetup="
                                        + user.isRequiresAdminSetup());

                        if (!user.isRequiresAdminSetup()) {
                                System.out.println("[AdminSetupController] Setup not required for: " + user.getEmail());
                                return ResponseEntity.ok(Map.of(
                                                "setupRequired", false,
                                                "message", "Setup already completed"));
                        }

                        LocalDateTime expiresAt = user.getTempPasswordExpiresAt();

                        Map<String, Object> response = new java.util.HashMap<>();
                        response.put("setupRequired", true);
                        response.put("email", user.getEmail());
                        response.put("tempPasswordExpires", expiresAt != null ? expiresAt.toString() : null);
                        response.put("message", "You must complete admin setup before accessing the system");

                        return ResponseEntity.ok(response);
                } catch (Exception e) {
                        e.printStackTrace();
                        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                                        .body(Map.of("error", "Error checking setup status: " + e.getMessage()));
                }
        }

        /**
         * Set new admin password (replaces temporary password)
         */
        @PostMapping("/password")
        public ResponseEntity<?> setAdminPassword(@Valid @RequestBody AdminSetupRequest request) {
                Authentication auth = SecurityContextHolder.getContext().getAuthentication();
                if (auth == null || !auth.isAuthenticated()) {
                        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                                        .body(Map.of("error", "Not authenticated"));
                }

                String emailFromAuth = auth.getName();

                UserInfo user = encryptedFieldHelper.findUserByEmail(emailFromAuth, userRepository)
                                .orElse(null);

                if (user == null) {
                        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                                        .body(Map.of("error", "User not found"));
                }

                if (!user.isRequiresAdminSetup()) {
                        return ResponseEntity.badRequest()
                                        .body(Map.of("error", "Setup already completed"));
                }

                try {
                        adminSetupService.setAdminPassword(user, request.getNewPassword(),
                                        request.getConfirmPassword());
                        return ResponseEntity.ok(Map.of(
                                        "message", "Password set successfully. Please complete 2FA setup next."));
                } catch (IllegalArgumentException e) {
                        return ResponseEntity.badRequest()
                                        .body(Map.of("error", e.getMessage()));
                }
        }

        /**
         * Complete admin setup after 2FA verification
         * Called after the user has successfully verified their 2FA code
         * This endpoint finalizes the setup process and logs the action
         */
        @PostMapping("/complete")
        public ResponseEntity<?> completeAdminSetup(HttpServletRequest request) {
                Authentication auth = SecurityContextHolder.getContext().getAuthentication();
                if (auth == null || !auth.isAuthenticated()) {
                        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                                        .body(Map.of("error", "Not authenticated"));
                }

                String emailFromAuth = auth.getName();
                System.out.println("[AdminSetupController] completeAdminSetup - auth.getName() = " + emailFromAuth);

                UserInfo user = encryptedFieldHelper.findUserByEmail(emailFromAuth, userRepository)
                                .orElse(null);

                if (user == null) {
                        System.out
                                        .println("[AdminSetupController] completeAdminSetup - User not found for email: "
                                                        + emailFromAuth);
                        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                                        .body(Map.of("error", "User not found"));
                }

                if (!user.isRequiresAdminSetup()) {
                        System.out.println(
                                        "[AdminSetupController] completeAdminSetup - Setup already completed for: "
                                                        + emailFromAuth);
                        return ResponseEntity.ok(Map.of(
                                        "message", "Admin setup already completed",
                                        "setupRequired", false));
                }

                // Verify 2FA is enabled before allowing completion
                if (user.getTwoFactorStatus() == null || !user.getTwoFactorStatus().isEnabled()) {
                        System.out.println("[AdminSetupController] completeAdminSetup - 2FA not enabled for: "
                                        + emailFromAuth
                                        + ", status: " + user.getTwoFactorStatus());
                        return ResponseEntity.badRequest()
                                        .body(Map.of("error",
                                                        "2FA must be enabled to complete setup. Current status: "
                                                                        + user.getTwoFactorStatus()));
                }

                try {
                        // Mark setup as complete and invalidate temp password
                        user.setRequiresAdminSetup(false);
                        user.setTempPassword(null);
                        user.setTempPasswordExpiresAt(null);
                        userRepository.save(user);
                        System.out.println("[AdminSetupController] completeAdminSetup - Setup completed for: "
                                        + emailFromAuth);

                        // Get client IP for audit logging
                        String clientIp = request.getHeader("X-Forwarded-For");
                        if (clientIp == null || clientIp.isEmpty()) {
                                clientIp = request.getRemoteAddr();
                        }

                        // Log the setup completion
                        adminPromotionService.logAdminTwoFactorSetup(user, clientIp);

                        return ResponseEntity.ok(Map.of(
                                        "message", "Admin setup completed successfully!",
                                        "setupRequired", false));
                } catch (Exception e) {
                        return ResponseEntity.badRequest()
                                        .body(Map.of("error", "Failed to complete setup: " + e.getMessage()));
                }
        }

        /**
         * Get the superadmin temporary credentials from file (public endpoint)
         * This endpoint is needed on first run to display temporary admin credentials
         * Note: File will automatically be deleted/secured by the system after admin
         * setup
         */
        @GetMapping("/superadmin-credentials")
        public ResponseEntity<?> getSuperAdminCredentials() {
                try {
                        Path filePath = superAdminInitializer.getResolvedTempCredentialsFilePath();

                        if (!Files.exists(filePath)) {
                                superAdminInitializer.ensurePendingSuperAdminCredentialsFile();
                        }

                        if (!Files.exists(filePath)) {
                                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                                                .body(Map.of("error",
                                                                "Temporary credentials file not found. Admin may already be set up."));
                        }

                        String content = Files.readString(filePath);

                        return ResponseEntity.ok(Map.of(
                                        "credentials", content,
                                        "note",
                                        "These are temporary credentials for the super admin account. Please set a permanent password immediately after logging in."));
                } catch (IOException e) {
                        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                                        .body(Map.of("error", "Error reading credentials file: " + e.getMessage()));
                } catch (Exception e) {
                        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                                        .body(Map.of("error", "Unexpected error: " + e.getMessage()));
                }
        }
}
