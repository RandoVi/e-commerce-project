package kood.security.twoFactorAuth.service;

import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import dev.samstevens.totp.code.CodeGenerator;
import dev.samstevens.totp.code.DefaultCodeGenerator;
import dev.samstevens.totp.code.DefaultCodeVerifier;
import dev.samstevens.totp.code.HashingAlgorithm;
import dev.samstevens.totp.exceptions.QrGenerationException;
import dev.samstevens.totp.qr.QrData;
import dev.samstevens.totp.qr.QrGenerator;
import dev.samstevens.totp.qr.ZxingPngQrGenerator;
import dev.samstevens.totp.recovery.RecoveryCodeGenerator;
import dev.samstevens.totp.secret.DefaultSecretGenerator;
import dev.samstevens.totp.time.SystemTimeProvider;
import dev.samstevens.totp.time.TimeProvider;
import io.jsonwebtoken.lang.Arrays;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.transaction.Transactional;
import kood.security.encryption.EmailHashService;
import kood.security.auth.repository.UserRepository;
import kood.security.auth.entity.UserInfo;
import kood.security.auth.service.JwtService;
import kood.security.exceptions.AuthenticationException;
import kood.security.exceptions.JsonProcessingException;
import kood.security.twoFactorAuth.entity.BackupCode;
import kood.security.twoFactorAuth.repository.BackupCodeRepository;
import kood.security.util.enums.TwoFactorStatus;

@Service
public class TwoFactorService {

    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final BackupCodeRepository backupCodeRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailHashService emailHashService;
    private final TimeProvider timeProvider = new SystemTimeProvider();
    private final CodeGenerator codeGenerator = new DefaultCodeGenerator();
    private final DefaultCodeVerifier verifier = new DefaultCodeVerifier(codeGenerator, timeProvider);

    public TwoFactorService(JwtService jwtService,
            UserRepository userRepository,
            BackupCodeRepository backupCodeRepository,
            PasswordEncoder passwordEncoder,
            EmailHashService emailHashService) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.backupCodeRepository = backupCodeRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailHashService = emailHashService;
    }

    public String generateSecret() {
        return new DefaultSecretGenerator().generate();
    }

    public String generateQrCode(String email, String secret) throws QrGenerationException {
        if (email.isBlank()) {
            throw new IllegalArgumentException("Email is required.");
        }

        if (secret.isBlank()) {
            throw new IllegalArgumentException("Secret is required.");
        }
        QrData data = new QrData.Builder()
                .label(email)
                .secret(secret)
                .issuer("Dot-Com Retail")
                .algorithm(HashingAlgorithm.SHA1)
                .digits(6)
                .period(30)
                .build();

        QrGenerator generator = new ZxingPngQrGenerator();
        byte[] imageData = generator.generate(data);

        return Base64.getEncoder().encodeToString(imageData);
    }

    public boolean verifyCode(String secret, String code) {
        return verifier.isValidCode(secret, code);
    }

    public boolean verify2FACodeIsValid(String tempToken, String code) throws JsonProcessingException {

        String userEmail = jwtService.validateTokenAndExtractEmailFromTempToken(tempToken);

        String emailHash = emailHashService.generateEmailHash(userEmail);
        Optional<UserInfo> userOpt = userRepository.findByEmailHash(emailHash);
        if (userOpt.isEmpty()) {
            return false;
        }
        UserInfo user = userOpt.get();
        try {
            if (user.getTwoFactorStatus().isDisabled() || user.getTotpSecret() == null) {
                return false;
            }

            // Check TOTP code first
            if (verifyCode(user.getTotpSecret(), code)) {
                return true;
            }

            // If TOTP fails, check backup codes
            return verifyAndConsumeBackupCode(user, code);

        } catch (Exception e) {
            System.err.println("Unexpected error verifying backup code" + e);
            return false;
        }
    }

    public List<String> generateBackupCodes() {
        String[] backupCodes;
        // Generate 16 random recovery codes
        RecoveryCodeGenerator recoveryCodes = new RecoveryCodeGenerator();
        backupCodes = recoveryCodes.generateCodes(16);
        return Arrays.asList(backupCodes);
    }

    @Transactional
    public void enable2FAForUser(UserInfo user, String secret, List<String> backupCodes) {
        user.setTotpSecret(secret);
        user.setTwoFactorStatus(TwoFactorStatus.ENABLED);
        user.setTwoFaEnabledAt(LocalDateTime.now());

        user.clearBackupCodes();

        backupCodes.forEach(plainCode -> {
            String hash = passwordEncoder.encode(plainCode);
            BackupCode backupCode = new BackupCode(user, hash);
            user.addHashedBackupCode(backupCode);
        });

        userRepository.save(user);
    }

    @Transactional
    public void disable2FAForUser(HttpServletRequest request, Map<String, String> payload)
            throws AuthenticationException {

        String accessToken = jwtService.extractTokenFromCookie(request, "access_token");

        if (accessToken == null || accessToken.isBlank()) {
            throw new IllegalArgumentException("Access token is missing or blank.");
        }

        String email = jwtService.extractUsername(accessToken);
        String password = payload.get("password");

        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("Password is missing or blank.");

        }
        String emailHash = emailHashService.generateEmailHash(email);
        Optional<UserInfo> userOpt = userRepository.findByEmailHash(emailHash);
        if (userOpt.isPresent()) {
            UserInfo user = userOpt.get();
            if (passwordEncoder.matches(password, user.getPassword())) {
                user.setTotpSecret(null);
                user.setTwoFactorStatus(TwoFactorStatus.DISABLED);
                user.setTwoFaEnabledAt(null);
                user.clearBackupCodes();
            } else {
                throw new AuthenticationException("Invalid password for user: " + email);

            }
        } else {
            throw new IllegalArgumentException("No user found to disable 2FA for.");
        }
    }

    public boolean verify2FACode(UserInfo user, String code) {
        // Try TOTP first
        if (verifyCode(user.getTotpSecret(), code)) {
            return true;
        }

        // Fall back to backup codes
        return verifyAndConsumeBackupCode(user, code);
    }

    @Transactional
    public boolean verifyAndConsumeBackupCode(UserInfo user, String plainCode) {
        List<BackupCode> unusedCodes = backupCodeRepository
                .findByUserAndUsedFalse(user);

        if (unusedCodes.isEmpty()) {
            return false;
        }

        for (BackupCode backupCode : unusedCodes) {
            if (passwordEncoder.matches(plainCode, backupCode.getCodeHash())) {
                backupCode.markAsUsed();
                backupCodeRepository.save(backupCode);
                return true;
            }
        }

        return false;
    }

    public int getRemainingBackupCodesCount(UserInfo user) {
        return (int) backupCodeRepository.countByUserAndUsedFalse(user);
    }

    public UserInfo getUserWithBackupCodes(UserInfo principal) {
        if (principal == null)
            return null;
        String emailHash = emailHashService.generateEmailHash(principal.getEmail());
        return userRepository.findByEmailHash(emailHash).orElse(null);
    }

    /**
     * Generate and store backup codes for a user
     * Returns the plain text codes (should only be shown once to user)
     */
    @Transactional
    public List<String> generateAndStoreBackupCodes(UserInfo user) {
        List<String> backupCodes = generateBackupCodes();

        // Clear any existing backup codes
        user.clearBackupCodes();

        // Hash and store each backup code
        backupCodes.forEach(plainCode -> {
            String hash = passwordEncoder.encode(plainCode);
            BackupCode backupCode = new BackupCode(user, hash);
            user.addHashedBackupCode(backupCode);
        });

        userRepository.save(user);
        return backupCodes;
    }
}
