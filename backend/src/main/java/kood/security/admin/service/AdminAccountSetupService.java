package kood.security.admin.service;

import dev.samstevens.totp.exceptions.QrGenerationException;
import kood.security.admin.dto.AdminSetupResponse;
import kood.security.auth.entity.UserInfo;
import kood.security.auth.repository.UserRepository;
import kood.security.exceptions.AuthenticationException;
import kood.security.twoFactorAuth.service.TwoFactorService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Service for handling admin account setup (password change + 2FA enrollment)
 */
@Service
@Transactional
public class AdminAccountSetupService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TwoFactorService twoFactorService;
    private final AdminPromotionService adminPromotionService;

    public AdminAccountSetupService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            TwoFactorService twoFactorService,
            AdminPromotionService adminPromotionService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.twoFactorService = twoFactorService;
        this.adminPromotionService = adminPromotionService;
    }

    /**
     * Set new password for admin (replaces temporary password)
     */
    public void setAdminPassword(UserInfo user, String newPassword, String confirmPassword) {
        // Prevent re-running setup if already completed
        if (!user.isRequiresAdminSetup()) {
            throw new IllegalArgumentException(
                    "Setup already completed for this account. Cannot reset password through setup flow.");
        }

        // Validate passwords match
        if (!newPassword.equals(confirmPassword)) {
            throw new IllegalArgumentException("Passwords do not match");
        }

        // Validate password strength
        validatePasswordStrength(newPassword);

        // Update password
        String encodedPassword = passwordEncoder.encode(newPassword);
        user.setPassword(encodedPassword);
        userRepository.save(user);
    }

    /**
     * Get 2FA setup QR code for admin
     */
    public AdminSetupResponse initiate2FASetup(UserInfo user) throws QrGenerationException {
        if (!user.isRequiresAdminSetup()) {
            throw new IllegalArgumentException("This account does not require setup");
        }

        // Generate TOTP secret and QR code
        String totpSecret = twoFactorService.generateSecret();
        String qrCode = twoFactorService.generateQrCode(user.getEmail(), totpSecret);

        // Store secret temporarily (will be confirmed when user verifies the code)
        user.setTotpSecret(totpSecret);
        userRepository.save(user);

        return new AdminSetupResponse(
                "2FA setup initiated. Scan the QR code with your authenticator app.",
                qrCode,
                "Save your backup codes in a secure location.",
                true);
    }

    /**
     * Verify 2FA setup and complete admin onboarding
     * Returns the generated backup codes (should only be shown once)
     */
    public List<String> verify2FASetup(UserInfo user, String code) {
        System.out.println("[AdminAccountSetupService] verify2FASetup - Starting for: " + user.getEmail());
        System.out.println("[AdminAccountSetupService] verify2FASetup - requiresSetup: " + user.isRequiresAdminSetup());
        System.out.println(
                "[AdminAccountSetupService] verify2FASetup - twoFactorStatus BEFORE: " + user.getTwoFactorStatus());

        if (!user.isRequiresAdminSetup()) {
            throw new IllegalArgumentException("This account setup is already complete");
        }

        if (user.getTotpSecret() == null) {
            throw new IllegalArgumentException("2FA has not been initiated. Please start setup again.");
        }

        // Verify the code
        if (!twoFactorService.verifyCode(user.getTotpSecret(), code)) {
            System.out.println("[AdminAccountSetupService] verify2FASetup - FAILED: Invalid 2FA code");
            throw new AuthenticationException("Invalid 2FA code");
        }

        System.out.println("[AdminAccountSetupService] verify2FASetup - 2FA code verified successfully");

        // Generate and store backup codes
        List<String> backupCodes = twoFactorService.generateAndStoreBackupCodes(user);

        // Mark setup as complete
        adminPromotionService.invalidateTempPassword(user);
        System.out.println(
                "[AdminAccountSetupService] verify2FASetup - Invalidated temp password, requires_admin_setup is now: "
                        + user.isRequiresAdminSetup());

        user.setTwoFactorStatus(kood.security.util.enums.TwoFactorStatus.ENABLED);
        System.out.println("[AdminAccountSetupService] verify2FASetup - Set twoFactorStatus to ENABLED");

        userRepository.save(user);
        System.out.println("[AdminAccountSetupService] verify2FASetup - Saved user successfully");
        System.out.println("[AdminAccountSetupService] verify2FASetup - FINAL STATE - requiresSetup: "
                + user.isRequiresAdminSetup() + ", twoFactorStatus: " + user.getTwoFactorStatus());

        return backupCodes;
    }

    /**
     * Validate password strength
     */
    private void validatePasswordStrength(String password) {
        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException("Password cannot be empty");
        }

        if (password.length() < 12) {
            throw new IllegalArgumentException("Password must be at least 12 characters long");
        }

        boolean hasUppercase = password.matches(".*[A-Z].*");
        boolean hasLowercase = password.matches(".*[a-z].*");
        boolean hasDigit = password.matches(".*\\d.*");
        boolean hasSpecialChar = password.matches(".*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>?/].*");

        if (!hasUppercase || !hasLowercase || !hasDigit || !hasSpecialChar) {
            throw new IllegalArgumentException(
                    "Password must contain uppercase, lowercase, digit, and special character");
        }
    }

    /**
     * Check if admin setup is required
     */
    public boolean isSetupRequired(UserInfo user) {
        return user.isRequiresAdminSetup() && user.getAdminTier() != kood.security.util.enums.AdminTier.USER;
    }
}
