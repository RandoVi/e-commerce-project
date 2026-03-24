package kood.security.passwordReset.service;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Optional;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import kood.security.encryption.EmailHashService;
import kood.security.auth.repository.UserRepository;
import kood.eshop.messaging.service.NotificationService;
import kood.security.auth.entity.UserInfo;
import kood.security.auth.service.JwtService;
import kood.security.exceptions.AuthenticationException;
import kood.security.passwordReset.entity.PasswordResetToken;
import kood.security.passwordReset.repository.ResetTokenRepository;

@Service
public class PasswordResetService {

    private static final Logger logger = LoggerFactory.getLogger(PasswordResetService.class);

    private final ResetTokenRepository resetTokenRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final NotificationService notificationService;
    private final EmailHashService emailHashService;
    private final String appBaseUrlProperty;

    public PasswordResetService(ResetTokenRepository resetTokenRepository, UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            NotificationService notificationService,
            EmailHashService emailHashService,
            @Value("${app.base.url:}") String appBaseUrlProperty) {
        this.resetTokenRepository = resetTokenRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.notificationService = notificationService;
        this.emailHashService = emailHashService;
        this.appBaseUrlProperty = appBaseUrlProperty;
    }

    private static final SecureRandom secureRandom = new SecureRandom();
    private static final Base64.Encoder base64Encoder = Base64.getUrlEncoder().withoutPadding();

    public String makeResetToken() {
        byte[] randomBytes = new byte[32]; // 256-bit token
        secureRandom.nextBytes(randomBytes);
        return base64Encoder.encodeToString(randomBytes);
    }

    public void processPasswordResetRequest(String email) {
        String emailHash = emailHashService.generateEmailHash(email);
        Optional<UserInfo> userOpt = userRepository.findByEmailHash(emailHash);
        if (userOpt.isEmpty()) {
            throw new IllegalArgumentException("User not found with email: " + email);
        }

        UserInfo user = userOpt.get();
        validateUserWithoutCheckingPassword(user);
        // Do not allow automated password reset for admin accounts
        if (user.isAdmin()) {
            logger.warn("Password reset attempted for admin account: {}", user.getEmail());
            return;
        }
        String token = makeResetToken();

        PasswordResetToken record = new PasswordResetToken();
        record.setToken(token);
        record.setUser(user);
        record.setExpiresAt(LocalDateTime.now().plusMinutes(30));

        resetTokenRepository.save(record);

        sendResetEmail(user.getEmail(), token);
        System.err.println("Reset email sent");
    }

    public void sendResetEmail(String email, String passwordToken) {
        String emailHash = emailHashService.generateEmailHash(email);
        Optional<UserInfo> userOpt = userRepository.findByEmailHash(emailHash);
        String firstName = userOpt.map(UserInfo::getFirstName).orElse("");
        // Do not send password reset emails to admin accounts (defense-in-depth)
        if (userOpt.isPresent() && userOpt.get().isAdmin()) {
            logger.warn("Refusing to send password reset email to admin account: {}", email);
            return;
        }
        // Use property injected via @Value; treat blank or literal 'null' as missing
        String frontendUrl = appBaseUrlProperty;
        // Normalize and sanitize the injected property. Some deploy systems set the
        // value to literal strings like null or "null" which should be treated
        // as missing.
        if (frontendUrl == null) {
            frontendUrl = "";
        }
        frontendUrl = frontendUrl.strip();
        // Remove surrounding quotes if present
        if ((frontendUrl.startsWith("\"") && frontendUrl.endsWith("\"")) ||
                (frontendUrl.startsWith("'") && frontendUrl.endsWith("'"))) {
            frontendUrl = frontendUrl.substring(1, frontendUrl.length() - 1).strip();
        }
        if (frontendUrl.isBlank() || "null".equalsIgnoreCase(frontendUrl)) {
            frontendUrl = "https://localhost"; // safe default for local dev (use HTTPS)
        }
        // remove trailing slash to avoid "//" in URL
        if (frontendUrl.endsWith("/")) {
            frontendUrl = frontendUrl.substring(0, frontendUrl.length() - 1);
        }
        String tokenEncoded = URLEncoder.encode(passwordToken, StandardCharsets.UTF_8);
        String resetUrl = frontendUrl + "/reset-password/verify?token=" + tokenEncoded;
        notificationService.sendPasswordReset(email, firstName, resetUrl);
    }

    public void verifyResetTokenValidity(String token) {

        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("Token is required");
        }

        PasswordResetToken resetToken = resetTokenRepository.findByToken(token)
                .orElseThrow(() -> new AuthenticationException("Invalid token"));

        if (resetToken.isExpired()) {
            throw new AuthenticationException("Token has expired");
        }

        if (resetToken.isUsed()) {
            throw new AuthenticationException("Token has already been used");
        }
    }

    public void resetPasswordForUser(String token, String newPassword) {

        if (token.isBlank()) {
            throw new IllegalArgumentException("Reset token not found.");
        }

        if (newPassword.isBlank()) {
            throw new IllegalArgumentException("New password not found.");
        }

        if (newPassword.length() < 4) {
            throw new IllegalArgumentException("Requested password is too short.");
        }
        Optional<PasswordResetToken> resetTokenOpt = resetTokenRepository.findByToken(token);

        if (resetTokenOpt.isEmpty()) {
            throw new IllegalArgumentException("Reset token not found.");
        }

        PasswordResetToken resetToken = resetTokenOpt.get();

        if (LocalDateTime.now().isAfter(resetToken.getExpiresAt())) {
            resetTokenRepository.delete(resetToken);
            throw new AuthenticationException("Reset token has expired.");
        }

        UserInfo user = resetToken.getUser();

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        jwtService.revokeAllUserTokens(user.getId());
        resetTokenRepository.delete(resetToken);
    }

    public boolean validateUserWithoutCheckingPassword(UserInfo user) throws AuthenticationException {

        if (user.getAuthType() == kood.security.util.enums.AuthType.OAUTH) {
            throw new AuthenticationException(
                    "This account uses " + user.getOauthProvider() + " login. " +
                            "To reset your password, visit the " + user.getOauthProvider() + "website. ");
        }

        if (!user.isAccountNonLocked()) {
            throw new AuthenticationException("Account is locked.");
        }

        if (!user.isEnabled()) {
            throw new AuthenticationException("Account is disabled.");
        }

        if (!user.isAccountNonExpired()) {
            throw new AuthenticationException("Account has expired.");
        }

        return true;
    }
}
