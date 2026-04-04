package kood.security.auth.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.transaction.Transactional;

import org.apache.commons.validator.routines.EmailValidator;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import dev.samstevens.totp.exceptions.QrGenerationException;

import kood.eshop.orders.dto.ShippingAddressDTO;
import kood.eshop.orders.entity.ShippingAddress;
import kood.security.auth.dto.LoginResult;
import kood.security.auth.dto.SessionVerificationDTO;
import kood.security.auth.dto.TokenPair;
import kood.security.auth.dto.UserProfileDTO;
import kood.security.auth.entity.UserInfo;
import kood.security.auth.repository.UserRepository;
import kood.security.encryption.EmailHashService;
import kood.security.exceptions.AuthenticationException;
import kood.security.exceptions.InvalidTokenException;
import kood.security.exceptions.UnauthorizedException;
import kood.security.oAuth.dto.OAuthUserResponse;
import kood.security.oAuth.service.OAuthService;
import kood.security.twoFactorAuth.dto.TwoFactorSetupResponse;
import kood.security.twoFactorAuth.entity.BackupCode;
import kood.security.twoFactorAuth.service.TwoFactorService;
import kood.security.util.enums.AuthType;
import kood.security.util.enums.TwoFactorStatus;

@Service
@Transactional
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final OAuthService oAuthService;
    private final TwoFactorService twoFactorService;
    private final EmailVerificationService emailVerificationService;
    private final EmailHashService emailHashService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService,
            OAuthService oAuthService, TwoFactorService twoFactorService,
            EmailVerificationService emailVerificationService,
            EmailHashService emailHashService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.oAuthService = oAuthService;
        this.twoFactorService = twoFactorService;
        this.emailVerificationService = emailVerificationService;
        this.emailHashService = emailHashService;
    }

    private static final EmailValidator EMAIL_VALIDATOR = EmailValidator.getInstance();

    public LoginResult loginUser(UserInfo userInfo) {
        TokenPair tokens = jwtService.generateTokenPair(userInfo, userInfo.getRoles());
        return LoginResult.success(tokens, userInfo.getRoles());
    }

    public TokenPair loginWithOauth(String code) {
        OAuthUserResponse userData = oAuthService.exchangeCodeForGoogleData(code);
        String email = userData.getEmail();

        String emailHash = emailHashService.generateEmailHash(email);
        Optional<UserInfo> existingUser = userRepository.findByEmailHash(emailHash);

        if (existingUser.isEmpty()) {
            TokenPair tokens = registerOAuthUser(userData.getEmail(), userData.getFullName(), userData.getPictureURL(),
                    userData.getProvider(), userData.getProviderId());
            return tokens;
        } else {
            UserInfo user = existingUser.get();
            TokenPair tokens = jwtService.generateTokenPair(user, user.getRoles());
            return tokens;
        }
    }

    public LoginResult authenticateUser(String email, String password) {
        validateEmail(email);
        String emailHash = emailHashService.generateEmailHash(email);
        UserInfo user = userRepository.findByEmailHash(emailHash)
                .orElseThrow(() -> new AuthenticationException("Invalid email or password"));

        // Check if this is a temporary password for admin setup
        if (user.getTempPassword() != null) {
            if (!passwordEncoder.matches(password, user.getTempPassword())) {
                throw new AuthenticationException("Invalid temporary password");
            }

            if (user.getTempPasswordExpiresAt() != null
                    && java.time.LocalDateTime.now().isAfter(user.getTempPasswordExpiresAt())) {
                throw new AuthenticationException("Temporary password has expired. Please contact an administrator.");
            }

            // Allow login to proceed to admin setup with proper JWT tokens
            TokenPair setupTokens = jwtService.generateTokenPair(user, user.getRoles());
            return LoginResult.requiresAdminSetup(setupTokens, user.getRoles());
        }

        if (!validateUser(user, password)) {
            throw new AuthenticationException("Invalid email or password");
        }

        if (user.isRequiresAdminSetup() && user.isAdmin()) {
            TokenPair setupTokens = jwtService.generateTokenPair(user, user.getRoles());
            return LoginResult.requiresAdminSetup(setupTokens, user.getRoles());
        }

        String tempToken = jwtService.generateTempToken(email);
        if (user.getTwoFactorStatus() == TwoFactorStatus.ENABLED) {
            return LoginResult.requires2FA(tempToken);
        }
        return loginUser(user);
    }

    public boolean validateEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new AuthenticationException("Email cannot be empty");
        }

        if (!EMAIL_VALIDATOR.isValid(email)) {
            throw new IllegalArgumentException("Invalid email format");
        }
        return true;
    }

    public boolean validateUser(UserInfo user, String password) throws AuthenticationException {

        if (user.getAuthType() == kood.security.util.enums.AuthType.OAUTH) {
            throw new AuthenticationException(
                    "This account uses " + user.getOauthProvider() + " login. " +
                            "Please use 'Login with " + user.getOauthProvider() + "' instead.");
        }

        if (user.getPassword() == null || user.getPassword().isEmpty()) {
            throw new AuthenticationException("Account has no password set");
        }

        boolean passwordMatches = passwordEncoder.matches(
                password,
                user.getPassword());

        if (!passwordMatches) {
            throw new AuthenticationException("Invalid email or password");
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

        if (!user.isCredentialsNonExpired()) {
            throw new AuthenticationException("Password has expired.");
        }

        return true;
    }

    public void logoutUser(String token) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth == null || !auth.isAuthenticated()) {
            throw new UnauthorizedException("Not authenticated");
        }

        String emailHash = emailHashService.generateEmailHash(auth.getName());
        UserInfo user = userRepository.findByEmailHash(emailHash)
                .orElseThrow(() -> new AuthenticationException("User not found"));

        jwtService.logout(token, user);
        SecurityContextHolder.clearContext();
    }

    public TokenPair registerUser(String email, String password) {
        validateEmail(email);

        if (!password.isEmpty()) {
            if (password.length() < 4) {
                throw new IllegalArgumentException("Password is too weak. (less than 4 characters)");
            }
        }
        String emailHash = emailHashService.generateEmailHash(email);
        UserInfo oldUser = userRepository.findByEmailHash(emailHash).orElse(null);
        if (oldUser != null) {
            throw new IllegalArgumentException("User with email " + email + " already exists");
        }
        String encodedPassword = passwordEncoder.encode(password);

        UserInfo newUser = new UserInfo(email, encodedPassword, List.of("USER"));
        newUser.setEmailHash(emailHash);
        newUser.setAuthType(AuthType.PASSWORD);
        newUser.setEnabled(true);
        newUser.setAccountNonExpired(true);
        newUser.setAccountNonLocked(true);
        newUser.setCredentialsNonExpired(true);
        // Assign a default profile picture for new users
        newUser.setProfilePicture("/images/default-avatar.svg");

        userRepository.save(newUser);
        System.err.println("New user successfully saved to the database with email: " + newUser.getEmail());
        // Trigger email verification
        emailVerificationService.createAndSendVerificationToken(newUser);
        return jwtService.generateTokenPair(newUser, newUser.getRoles());
    }

    public TokenPair registerOAuthUser(String email, String name, String picture, String provider, String providerId) {
        UserInfo oauthUser = new UserInfo();
        oauthUser.setEmail(email);
        oauthUser.setEmailHash(emailHashService.generateEmailHash(email));
        oauthUser.setName(name);

        // Parse name into firstName and lastName
        if (name != null && !name.trim().isEmpty()) {
            String[] nameParts = name.trim().split(" ", 2);
            oauthUser.setFirstName(nameParts[0]);
            if (nameParts.length > 1) {
                oauthUser.setLastName(nameParts[1]);
            }
        }

        oauthUser.setPassword(null);
        oauthUser.setProfilePicture(picture);
        oauthUser.setAuthType(AuthType.OAUTH);
        oauthUser.setOauthProvider(provider);
        oauthUser.setOauthProviderId(providerId);
        oauthUser.setOauthProviderIdHash(emailHashService.generateOAuthHash(providerId, provider));
        oauthUser.setEmailVerified(true);
        oauthUser.setRoles(List.of("USER"));

        oauthUser.setEnabled(true);
        oauthUser.setAccountNonExpired(true);
        oauthUser.setAccountNonLocked(true);
        oauthUser.setCredentialsNonExpired(true);
        UserInfo savedUser = userRepository.save(oauthUser);

        return jwtService.generateTokenPair(savedUser, savedUser.getRoles());
    }

    public SessionVerificationDTO verifySession(HttpServletRequest request) {
        String accessToken = jwtService.extractTokenFromCookie(request, "access_token");
        String refreshToken = jwtService.extractTokenFromCookie(request, "refresh_token");

        // Guest users (no tokens) are valid - they just aren't authenticated
        if (accessToken == null && refreshToken == null) {
            return SessionVerificationDTO.notValid(null, "No authentication tokens found");
        }

        if (accessToken == null) {
            return SessionVerificationDTO.notValid(null, "No access token found");
        }

        if (refreshToken == null) {
            return SessionVerificationDTO.notValid(null, "No refresh token found");
        }

        try {
            String email = jwtService.extractUsername(refreshToken);

            String emailHash = emailHashService.generateEmailHash(email);
            UserInfo user = userRepository.findByEmailHash(emailHash)
                    .orElseThrow(() -> new AuthenticationException("User not found"));

            if (!jwtService.isValidAccessToken(accessToken)) {
                return SessionVerificationDTO.notValid(email, "Access token is invalid or expired");
            }

            if (!jwtService.isValidRefreshToken(refreshToken)) {
                return SessionVerificationDTO.notValid(email, "Refresh token is invalid or expired");
            }

            if (!isUserAccountValid(user)) {
                return SessionVerificationDTO.notValid(email, "Account is disabled");
            }

            return SessionVerificationDTO.valid(email, user.getRoles());

        } catch (Exception e) {
            return SessionVerificationDTO.notValid(null, "Token verification failed: " + e.getMessage());
        }
    }

    private boolean isUserAccountValid(UserInfo user) {
        return user.isAccountNonLocked()
                && user.isEnabled()
                && user.isAccountNonExpired()
                && user.isCredentialsNonExpired();
    }

    public void verify2FAAndCompleteLogin(HttpServletRequest request, Map<String, String> payload,
            HttpServletResponse response) {

        String tempToken = jwtService.extractTokenFromCookie(request, "2FA_temp_token");
        if (tempToken == null || tempToken.isBlank()) {
            throw new InvalidTokenException("Temp token is missing or blank.");
        }

        String code = payload.get("code");

        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("Verification code is missing or blank.");

        }
        String email = jwtService.validateTokenAndExtractEmailFromTempToken(tempToken);

        String emailHash = emailHashService.generateEmailHash(email);
        UserInfo user = userRepository.findByEmailHash(emailHash)
                .orElseThrow(() -> new IllegalArgumentException("User not found."));

        boolean isValid = twoFactorService.verify2FACode(user, code);

        if (!isValid) {
            throw new AuthenticationException("Invalid 2FA code.");
        }

        jwtService.blacklistToken(tempToken);
        TokenPair tokens = jwtService.generateTokenPair(user, user.getRoles());

        jwtService.clearTempTokenCookie(response);
        jwtService.setTokenCookies(tokens, response);
    }

    public TwoFactorSetupResponse setup2FA(HttpServletRequest request) throws QrGenerationException {

        String accessToken = jwtService.extractTokenFromCookie(request, "access_token");
        if (accessToken == null || accessToken.isEmpty()) {
            throw new IllegalArgumentException("Token is required.");
        }

        String email;
        try {
            email = jwtService.extractUsername(accessToken);
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid token");
        }

        String emailHash = emailHashService.generateEmailHash(email);
        UserInfo user = userRepository.findByEmailHash(emailHash)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        if (user.getTwoFactorStatus().isEnabled()) {
            throw new AuthenticationException("2FA is already enabled. Disable it first to re-setup.");
        }

        String secret = twoFactorService.generateSecret();

        String qrCodeUri = twoFactorService.generateQrCode(
                user.getEmail(),
                secret);

        List<String> backupCodes = twoFactorService.generateBackupCodes();

        user.setTotpSecret(secret);
        backupCodes.forEach(plainCode -> {
            String hash = passwordEncoder.encode(plainCode);
            BackupCode backupCode = new BackupCode(user, hash);
            user.addHashedBackupCode(backupCode);
        });
        user.setTwoFactorStatus(TwoFactorStatus.PENDING);
        userRepository.save(user);

        return new TwoFactorSetupResponse(qrCodeUri, secret, backupCodes);
    }

    public boolean verify2FASetup(HttpServletRequest request, Map<String, String> payload) {

        String accessToken = jwtService.extractTokenFromCookie(request, "access_token");

        if (accessToken == null || accessToken.isEmpty()) {
            throw new AuthenticationException("Access token is missing. Please log in again.");
        }

        String email;
        try {
            email = jwtService.extractUsername(accessToken);
        } catch (Exception e) {
            throw new AuthenticationException("Invalid authentication token: " + e.getMessage());
        }

        String code = payload.get("code");

        if (code == null || code.trim().isEmpty()) {
            throw new IllegalArgumentException("Verification code is required");
        }

        String emailHash = emailHashService.generateEmailHash(email);
        UserInfo user = userRepository.findByEmailHash(emailHash)
                .orElseThrow(() -> {
                    return new IllegalArgumentException("User not found.");
                });

        if (user.getTwoFactorStatus() == null || !user.getTwoFactorStatus().isPending()) {
            throw new AuthenticationException("No pending 2FA setup found. Status: " + user.getTwoFactorStatus());
        }

        boolean isValid = twoFactorService.verifyCode(user.getTotpSecret(), code);

        if (!isValid) {
            throw new AuthenticationException("Invalid verification code.");
        }

        user.setTwoFactorStatus(TwoFactorStatus.ENABLED);
        user.setTwoFaEnabledAt(LocalDateTime.now());

        userRepository.save(user);

        return true;
    }

    public UserProfileDTO buildUserProfileDTO(UserInfo user) {
        ShippingAddress shipping = user.getShippingAddress();
        ShippingAddress billing = user.getBillingAddress();

        // Simple splitter for house number (last part of addressLine1 if it starts with
        // digit)
        String street = null;
        String houseNumber = null;
        if (shipping != null && shipping.addressLine1() != null) {
            String addr1 = shipping.addressLine1().trim();
            int lastSpace = addr1.lastIndexOf(' ');
            if (lastSpace != -1) {
                street = addr1.substring(0, lastSpace);
                houseNumber = addr1.substring(lastSpace + 1);
            } else {
                street = addr1;
            }
        }

        String bStreet = null;
        String bHouseNumber = null;
        if (billing != null && billing.addressLine1() != null) {
            String addr1 = billing.addressLine1().trim();
            int lastSpace = addr1.lastIndexOf(' ');
            if (lastSpace != -1) {
                bStreet = addr1.substring(0, lastSpace);
                bHouseNumber = addr1.substring(lastSpace + 1);
            } else {
                bStreet = addr1;
            }
        }

        return new UserProfileDTO(
                user.getEmail(),
                user.getAuthType() != null ? user.getAuthType().name() : null,
                shipping != null ? shipping.firstName() : null,
                shipping != null ? shipping.lastName() : null,
                street,
                houseNumber,
                shipping != null ? shipping.addressLine2() : null,
                shipping != null ? shipping.city() : null,
                shipping != null ? shipping.state() : null,
                shipping != null ? shipping.postalCode() : null,
                shipping != null ? shipping.country() : null,
                shipping != null ? shipping.phone() : null,
                billing != null ? billing.firstName() : null,
                billing != null ? billing.lastName() : null,
                bStreet,
                bHouseNumber,
                billing != null ? shipping != null ? billing.addressLine2() : null : null,
                billing != null ? billing.city() : null,
                billing != null ? billing.state() : null,
                billing != null ? billing.postalCode() : null,
                billing != null ? billing.country() : null,
                billing != null ? billing.phone() : null,
                user.isEmailVerified());
    }

    public UserProfileDTO updateUserProfile(UserInfo user, UserProfileDTO updates) {
        if (updates.email() != null && !updates.email().isEmpty()) {
            if (user.isAdmin() && !updates.email().equalsIgnoreCase(user.getEmail())) {
                throw new IllegalArgumentException("Admin users cannot change their own email address");
            }
            if (user.getAuthType() == AuthType.OAUTH
                    && !updates.email().equalsIgnoreCase(user.getEmail())) {
                throw new IllegalArgumentException("OAuth users cannot change their email address");
            }
            user.setEmail(updates.email());
        }

        // Build new ShippingAddress joined line1
        String shippingLine1 = null;
        if (updates.street() != null) {
            shippingLine1 = (updates.street() + " " + (updates.houseNumber() != null ? updates.houseNumber() : ""))
                    .trim();
        } else if (user.getShippingAddress() != null) {
            shippingLine1 = user.getShippingAddress().addressLine1();
        }

        ShippingAddress shipping = new ShippingAddress(
                updates.firstName() != null ? updates.firstName()
                        : user.getShippingAddress() != null ? user.getShippingAddress().firstName() : null,
                updates.lastName() != null ? updates.lastName()
                        : user.getShippingAddress() != null ? user.getShippingAddress().lastName() : null,
                shippingLine1,
                updates.buildingUnit() != null ? updates.buildingUnit()
                        : user.getShippingAddress() != null ? user.getShippingAddress().addressLine2() : null,
                updates.municipality() != null ? updates.municipality()
                        : user.getShippingAddress() != null ? user.getShippingAddress().city() : null,
                updates.county() != null ? updates.county()
                        : user.getShippingAddress() != null ? user.getShippingAddress().state() : null,
                updates.postalCode() != null ? updates.postalCode()
                        : user.getShippingAddress() != null ? user.getShippingAddress().postalCode() : null,
                updates.country() != null ? updates.country()
                        : user.getShippingAddress() != null ? user.getShippingAddress().country() : null,
                updates.phone() != null ? updates.phone()
                        : user.getShippingAddress() != null ? user.getShippingAddress().phone() : null);
        user.setShippingAddress(shipping);

        // Build new BillingAddress joined line1
        String billingLine1 = null;
        if (updates.billingStreet() != null) {
            billingLine1 = (updates.billingStreet() + " "
                    + (updates.billingHouseNumber() != null ? updates.billingHouseNumber() : "")).trim();
        } else if (user.getBillingAddress() != null) {
            billingLine1 = user.getBillingAddress().addressLine1();
        }

        ShippingAddress billing = new ShippingAddress(
                updates.billingFirstName() != null ? updates.billingFirstName()
                        : user.getBillingAddress() != null ? user.getBillingAddress().firstName() : null,
                updates.billingLastName() != null ? updates.billingLastName()
                        : user.getBillingAddress() != null ? user.getBillingAddress().lastName() : null,
                billingLine1,
                updates.billingBuildingUnit() != null ? updates.billingBuildingUnit()
                        : user.getBillingAddress() != null ? user.getBillingAddress().addressLine2() : null,
                updates.billingMunicipality() != null ? updates.billingMunicipality()
                        : user.getBillingAddress() != null ? user.getBillingAddress().city() : null,
                updates.billingCounty() != null ? updates.billingCounty()
                        : user.getBillingAddress() != null ? user.getBillingAddress().state() : null,
                updates.billingPostalCode() != null ? updates.billingPostalCode()
                        : user.getBillingAddress() != null ? user.getBillingAddress().postalCode() : null,
                updates.billingCountry() != null ? updates.billingCountry()
                        : user.getBillingAddress() != null ? user.getBillingAddress().country() : null,
                updates.billingPhone() != null ? updates.billingPhone()
                        : user.getBillingAddress() != null ? user.getBillingAddress().phone() : null);
        user.setBillingAddress(billing);
        userRepository.save(user);
        return buildUserProfileDTO(user);
    }

    public UserProfileDTO updateShippingAddress(UserInfo user, ShippingAddressDTO address) {
        // Map new DTO format (street, houseNumber, etc.) to entity format
        // (addressLine1, addressLine2)
        String addressLine1 = address.street() != null
                ? (address.street() + " " + (address.houseNumber() != null ? address.houseNumber() : "")).trim()
                : (user.getShippingAddress() != null ? user.getShippingAddress().addressLine1() : null);

        String addressLine2 = address.buildingUnit() != null ? address.buildingUnit()
                : (user.getShippingAddress() != null ? user.getShippingAddress().addressLine2() : null);

        String city = address.municipality() != null ? address.municipality()
                : (user.getShippingAddress() != null ? user.getShippingAddress().city() : null);

        String state = address.county() != null ? address.county()
                : (user.getShippingAddress() != null ? user.getShippingAddress().state() : null);

        ShippingAddress shipping = new ShippingAddress(
                address.firstName() != null ? address.firstName()
                        : user.getShippingAddress() != null ? user.getShippingAddress().firstName() : null,
                address.lastName() != null ? address.lastName()
                        : user.getShippingAddress() != null ? user.getShippingAddress().lastName() : null,
                addressLine1,
                addressLine2,
                city,
                state,
                address.postalCode() != null ? address.postalCode()
                        : user.getShippingAddress() != null ? user.getShippingAddress().postalCode() : null,
                address.country() != null ? address.country()
                        : user.getShippingAddress() != null ? user.getShippingAddress().country() : null,
                address.phone() != null ? address.phone()
                        : user.getShippingAddress() != null ? user.getShippingAddress().phone() : null);
        user.setShippingAddress(shipping);
        userRepository.save(user);
        return buildUserProfileDTO(user);
    }

    public TwoFactorStatus getTwoFactorStatus(UserInfo user) {
        return user.getTwoFactorStatus();
    }

    public boolean enableTwoFactor(UserInfo user, String password) {
        // OAuth users don't have passwords, so skip password verification for them
        if (user.getAuthType() != AuthType.OAUTH) {
            if (password == null || password.isEmpty()) {
                throw new AuthenticationException("Password is required for password-based accounts");
            }
            if (!passwordEncoder.matches(password, user.getPassword())) {
                throw new AuthenticationException("Invalid password");
            }
        }
        if (user.getTwoFactorStatus() == TwoFactorStatus.ENABLED) {
            return false;
        }
        String secret = twoFactorService.generateSecret();
        List<String> backupCodes = twoFactorService.generateBackupCodes();
        twoFactorService.enable2FAForUser(user, secret, backupCodes);
        return true;
    }

    public boolean disableTwoFactor(UserInfo user, String password) {
        // OAuth users don't have passwords, so skip password verification for them
        if (user.getAuthType() != AuthType.OAUTH) {
            if (password == null || password.isEmpty()) {
                throw new AuthenticationException("Password is required for password-based accounts");
            }
            if (!passwordEncoder.matches(password, user.getPassword())) {
                throw new AuthenticationException("Invalid password");
            }
        }
        if (user.getTwoFactorStatus() == TwoFactorStatus.DISABLED) {
            return false;
        }
        user.setTotpSecret(null);
        user.setTwoFactorStatus(TwoFactorStatus.DISABLED);
        user.setTwoFaEnabledAt(null);
        user.clearBackupCodes();
        userRepository.save(user);
        return true;
    }

    public boolean handleLogout(HttpServletRequest request, HttpServletResponse response) {
        try {
            String token = jwtService.extractTokenFromCookie(request, "access_token");
            logoutUser(token);
            jwtService.clearAllTokenCookies(response);
            return true;
        } catch (UnauthorizedException e) {
            jwtService.clearAllTokenCookies(response);
            return false;
        } catch (Exception e) {
            jwtService.clearAllTokenCookies(response);
            return true;
        }
    }
}
