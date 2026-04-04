package kood.security.auth.service;

import static kood.security.common.util.TestDataBuilder.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.password.PasswordEncoder;

import kood.config.EncryptedFieldHelper;
import kood.security.auth.repository.UserRepository;
import kood.security.auth.dto.LoginResult;
import kood.security.auth.dto.TokenPair;
import kood.security.auth.dto.UserProfileDTO;
import kood.security.auth.entity.UserInfo;
import kood.security.encryption.EmailHashService;
import kood.security.exceptions.AuthenticationException;
import kood.security.util.enums.AuthType;
import kood.security.util.enums.AdminTier;
import kood.security.twoFactorAuth.service.TwoFactorService;
import kood.security.oAuth.service.OAuthService;

@SuppressWarnings("null")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("AuthService Tests")
class AuthServiceTest {

        @Mock
        private UserRepository userRepository;

        @Mock
        private PasswordEncoder passwordEncoder;

        @Mock
        private JwtService jwtService;

        @Mock
        private EmailVerificationService emailVerificationService;

        @Mock
        private EmailHashService emailHashService;

        @Mock
        private EncryptedFieldHelper encryptedFieldHelper;

        @Mock
        private OAuthService oAuthService;

        @Mock
        private TwoFactorService twoFactorService;

        @InjectMocks
        private AuthService authService;

        @BeforeEach
        void setUp() {
                // By default, generate predictable hashes for testing
                when(emailHashService.generateEmailHash(anyString()))
                                .thenAnswer(invocation -> {
                                        String email = invocation.getArgument(0);
                                        // Simple deterministic hash for testing
                                        return "hash_" + email.replace("@", "_at_").replace(".", "_dot_");
                                });

                when(emailHashService.generateOAuthHash(anyString(), anyString()))
                                .thenAnswer(invocation -> {
                                        String providerId = invocation.getArgument(0);
                                        String provider = invocation.getArgument(1);
                                        return "hash_" + provider + "_" + providerId;
                                });
        }

        private static final String PLAIN_PASSWORD = "password123";
        private static final String ENCODED_PASSWORD = "$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG";

        // ========== Registration Tests ==========

        @Nested
        @DisplayName("User Registration Tests")
        class RegistrationTests {

                @Test
                @DisplayName("Should successfully register new user")
                void registerUser_Success() {

                        String newUserEmail = "newuser@example.com";
                        String emailHash = "hash_newuser_at_example_dot_com";
                        TokenPair expectedTokens = tokens().build();

                        when(emailHashService.generateEmailHash(newUserEmail)).thenReturn(emailHash);
                        when(userRepository.findByEmailHash(emailHash))
                                        .thenReturn(Optional.empty());
                        when(passwordEncoder.encode(PLAIN_PASSWORD))
                                        .thenReturn(ENCODED_PASSWORD);
                        when(userRepository.save(any(UserInfo.class)))
                                        .thenAnswer(invocation -> invocation.getArgument(0));

                        when(jwtService.generateTokenPair(any(UserInfo.class),
                                        any()))
                                        .thenReturn(expectedTokens);

                        TokenPair result = authService.registerUser(newUserEmail, PLAIN_PASSWORD);

                        assertNotNull(result);
                        assertEquals(expectedTokens.accessToken(), result.accessToken());
                        assertEquals(expectedTokens.refreshToken(), result.refreshToken());

                        verify(emailHashService).generateEmailHash(newUserEmail);
                        verify(userRepository).findByEmailHash(emailHash);
                        verify(passwordEncoder).encode(PLAIN_PASSWORD);
                        verify(userRepository).save(any(UserInfo.class));
                        verify(jwtService).generateTokenPair(any(UserInfo.class), any());
                }

                @Test
                @DisplayName("Should throw exception when user already exists")
                void registerUser_AlreadyExists() {
                        UserInfo existingUser = user()
                                        .withEmail("existing@example.com")
                                        .build();
                        String emailHash = "hash_existing_at_example_dot_com";

                        when(emailHashService.generateEmailHash(existingUser.getEmail())).thenReturn(emailHash);
                        when(userRepository.findByEmailHash(emailHash))
                                        .thenReturn(Optional.of(existingUser));

                        assertThrows(IllegalArgumentException.class,
                                        () -> authService.registerUser(existingUser.getEmail(), PLAIN_PASSWORD));

                        verify(emailHashService).generateEmailHash(existingUser.getEmail());
                        verify(userRepository).findByEmailHash(emailHash);
                        verify(passwordEncoder, never()).encode(anyString());
                }

                @Test
                @DisplayName("Should validate email format before registration")
                void registerUser_InvalidEmail() {
                        String invalidEmail = "invalid-email";

                        assertThrows(IllegalArgumentException.class,
                                        () -> authService.registerUser(invalidEmail,
                                                        PLAIN_PASSWORD));

                        verify(userRepository, never()).findByEmailHash(anyString());
                }

                @Test
                @DisplayName("Should reject weak password")
                void registerUser_WeakPassword() {

                        String newUserEmail = "testUser@123.com";
                        String newUserPassword = "123";
                        assertThrows(IllegalArgumentException.class,
                                        () -> authService.registerUser(newUserEmail, newUserPassword));
                        verify(passwordEncoder, never()).encode(anyString());
                }
                // ========== Authentication Tests ==========
        }

        @Nested
        @DisplayName("User Authentication Tests")
        class AuthenticationTests {

                @Test
                @DisplayName("Should successfully authenticate user without 2FA")
                void authenticateUser_Success_No2FA() {
                        UserInfo testUser = user()
                                        .withEmail("test@example.com")
                                        .withPassword(ENCODED_PASSWORD)
                                        .build();

                        TokenPair expectedTokens = tokens().build();
                        String emailHash = "hash_test_at_example_dot_com";

                        when(emailHashService.generateEmailHash(testUser.getEmail())).thenReturn(emailHash);
                        when(userRepository.findByEmailHash(emailHash))
                                        .thenReturn(Optional.of(testUser));
                        when(passwordEncoder.matches(PLAIN_PASSWORD, testUser.getPassword()))
                                        .thenReturn(true);
                        when(jwtService.generateTempToken(testUser.getEmail())).thenReturn("temp");
                        when(jwtService.generateTokenPair(testUser, testUser.getRoles()))
                                        .thenReturn(expectedTokens);

                        LoginResult result = authService.authenticateUser(
                                        testUser.getEmail(),
                                        PLAIN_PASSWORD);

                        assertNotNull(result);
                        assertTrue(result.isSuccess());
                        assertFalse(result.isRequires2FA());
                        assertEquals(expectedTokens, result.getTokens());

                        verify(emailHashService).generateEmailHash(testUser.getEmail());
                        verify(userRepository).findByEmailHash(emailHash);
                        verify(passwordEncoder).matches(PLAIN_PASSWORD, testUser.getPassword());
                        verify(jwtService).generateTokenPair(testUser, testUser.getRoles());
                }

                @Test
                @DisplayName("Should require 2FA when enabled")
                void authenticateUser_Requires2FA() {
                        UserInfo userWith2FA = user()
                                        .withEmail("2fa-user@example.com")
                                        .withPassword(ENCODED_PASSWORD)
                                        .with2FA()
                                        .build();

                        String tempToken = "temp_token_123";
                        String emailHash = "hash_2fa-user_at_example_dot_com";

                        when(emailHashService.generateEmailHash(userWith2FA.getEmail())).thenReturn(emailHash);
                        when(userRepository.findByEmailHash(emailHash))
                                        .thenReturn(Optional.of(userWith2FA));
                        when(passwordEncoder.matches(PLAIN_PASSWORD, userWith2FA.getPassword()))
                                        .thenReturn(true);
                        when(jwtService.generateTempToken(userWith2FA.getEmail()))
                                        .thenReturn(tempToken);

                        LoginResult result = authService.authenticateUser(
                                        userWith2FA.getEmail(),
                                        PLAIN_PASSWORD);

                        assertNotNull(result);
                        assertFalse(result.isSuccess());
                        assertTrue(result.isRequires2FA());
                        assertEquals(tempToken, result.getTempToken());
                        assertNull(result.getTokens());

                        verify(emailHashService).generateEmailHash(userWith2FA.getEmail());
                        verify(userRepository).findByEmailHash(emailHash);
                        verify(passwordEncoder).matches(PLAIN_PASSWORD, userWith2FA.getPassword());
                        verify(jwtService).generateTempToken(userWith2FA.getEmail());
                        verify(jwtService, never()).generateTokenPair(any(), any());
                }

                @Test
                @DisplayName("Should throw exception when user not found")
                void authenticateUser_UserNotFound() {
                        String nonExistentEmail = "nonexistent@example.com";
                        String emailHash = "hash_nonexistent_at_example_dot_com";

                        when(emailHashService.generateEmailHash(nonExistentEmail)).thenReturn(emailHash);
                        when(userRepository.findByEmailHash(emailHash))
                                        .thenReturn(Optional.empty());

                        AuthenticationException exception = assertThrows(
                                        AuthenticationException.class,
                                        () -> authService.authenticateUser(nonExistentEmail, PLAIN_PASSWORD));

                        assertEquals("Invalid email or password", exception.getMessage());
                        verify(emailHashService).generateEmailHash(nonExistentEmail);
                        verify(userRepository).findByEmailHash(emailHash);
                        verify(passwordEncoder, never()).matches(any(), any());
                }

                @Test
                @DisplayName("Should throw exception when password is incorrect")
                void authenticateUser_InvalidPassword() {
                        UserInfo testUser = user()
                                        .withPassword(ENCODED_PASSWORD)
                                        .build();
                        String emailHash = "hash_test_at_example_dot_com";

                        when(emailHashService.generateEmailHash(testUser.getEmail())).thenReturn(emailHash);
                        when(userRepository.findByEmailHash(emailHash))
                                        .thenReturn(Optional.of(testUser));
                        when(passwordEncoder.matches(PLAIN_PASSWORD, testUser.getPassword()))
                                        .thenReturn(false);

                        AuthenticationException exception = assertThrows(
                                        AuthenticationException.class,
                                        () -> authService.authenticateUser(testUser.getEmail(), PLAIN_PASSWORD));

                        assertEquals("Invalid email or password", exception.getMessage());
                        verify(passwordEncoder).matches(PLAIN_PASSWORD, testUser.getPassword());
                }

                @Test
                @DisplayName("Should throw exception when account is locked")
                void authenticateUser_AccountLocked() {
                        UserInfo lockedUser = user()
                                        .withPassword(ENCODED_PASSWORD)
                                        .locked()
                                        .build();
                        String emailHash = "hash_test_at_example_dot_com";

                        when(emailHashService.generateEmailHash(lockedUser.getEmail())).thenReturn(emailHash);
                        when(userRepository.findByEmailHash(emailHash))
                                        .thenReturn(Optional.of(lockedUser));
                        when(passwordEncoder.matches(PLAIN_PASSWORD, lockedUser.getPassword()))
                                        .thenReturn(true);

                        AuthenticationException exception = assertThrows(
                                        AuthenticationException.class,
                                        () -> authService.authenticateUser(lockedUser.getEmail(), PLAIN_PASSWORD));

                        assertEquals("Account is locked.", exception.getMessage());
                        verify(emailHashService).generateEmailHash(lockedUser.getEmail());
                        verify(userRepository).findByEmailHash(emailHash);
                        verify(passwordEncoder).matches(PLAIN_PASSWORD, lockedUser.getPassword());
                }

                @Test
                @DisplayName("Should throw exception when account is disabled")
                void authenticateUser_AccountDisabled() {
                        UserInfo disabledUser = user()
                                        .withPassword(ENCODED_PASSWORD)
                                        .disabled()
                                        .build();
                        String emailHash = "hash_test_at_example_dot_com";

                        when(emailHashService.generateEmailHash(disabledUser.getEmail())).thenReturn(emailHash);
                        when(userRepository.findByEmailHash(emailHash))
                                        .thenReturn(Optional.of(disabledUser));
                        when(passwordEncoder.matches(PLAIN_PASSWORD, disabledUser.getPassword()))
                                        .thenReturn(true);

                        AuthenticationException exception = assertThrows(
                                        AuthenticationException.class,
                                        () -> authService.authenticateUser(disabledUser.getEmail(), PLAIN_PASSWORD));

                        assertEquals("Account is disabled.", exception.getMessage());
                        verify(emailHashService).generateEmailHash(disabledUser.getEmail());
                        verify(userRepository).findByEmailHash(emailHash);
                        verify(passwordEncoder).matches(PLAIN_PASSWORD, disabledUser.getPassword());
                }

                @Test
                @DisplayName("Should throw exception when OAuth user tries password login")
                void authenticateUser_OAuthAccountTriesPasswordLogin() {
                        UserInfo oauthUser = user()
                                        .withAuthType(AuthType.OAUTH)
                                        .withOAuthProvider("GOOGLE")
                                        .build();
                        String emailHash = "hash_test_at_example_dot_com";

                        when(emailHashService.generateEmailHash(oauthUser.getEmail())).thenReturn(emailHash);
                        when(userRepository.findByEmailHash(emailHash))
                                        .thenReturn(Optional.of(oauthUser));

                        AuthenticationException exception = assertThrows(
                                        AuthenticationException.class,
                                        () -> authService.authenticateUser(oauthUser.getEmail(), PLAIN_PASSWORD));

                        assertTrue(exception.getMessage().contains("GOOGLE"));
                        verify(emailHashService).generateEmailHash(oauthUser.getEmail());
                        verify(userRepository).findByEmailHash(emailHash);
                        verify(passwordEncoder, never()).matches(any(), any());
                }

                @Test
                @DisplayName("Should throw exception when credentials are expired")
                void authenticateUser_CredentialsExpired() {
                        UserInfo expiredCredsUser = user()
                                        .withPassword(ENCODED_PASSWORD)
                                        .credentialsExpired()
                                        .build();
                        String emailHash = "hash_test_at_example_dot_com";

                        when(emailHashService.generateEmailHash(expiredCredsUser.getEmail())).thenReturn(emailHash);
                        when(userRepository.findByEmailHash(emailHash))
                                        .thenReturn(Optional.of(expiredCredsUser));
                        when(passwordEncoder.matches(PLAIN_PASSWORD, expiredCredsUser.getPassword()))
                                        .thenReturn(true);

                        AuthenticationException exception = assertThrows(
                                        AuthenticationException.class,
                                        () -> authService.authenticateUser(expiredCredsUser.getEmail(),
                                                        PLAIN_PASSWORD));

                        assertTrue(exception.getMessage().contains("expired"));
                }

                @Test
                @DisplayName("Should throw exception when account is expired")
                void authenticateUser_AccountExpired() {
                        UserInfo expiredUser = user()
                                        .withPassword(ENCODED_PASSWORD)
                                        .expired()
                                        .build();
                        String emailHash = "hash_test_at_example_dot_com";

                        when(emailHashService.generateEmailHash(expiredUser.getEmail())).thenReturn(emailHash);
                        when(userRepository.findByEmailHash(emailHash))
                                        .thenReturn(Optional.of(expiredUser));
                        when(passwordEncoder.matches(PLAIN_PASSWORD, expiredUser.getPassword()))
                                        .thenReturn(true);

                        AuthenticationException exception = assertThrows(
                                        AuthenticationException.class,
                                        () -> authService.authenticateUser(expiredUser.getEmail(), PLAIN_PASSWORD));

                        assertTrue(exception.getMessage().contains("expired"));
                }

                @Test
                @DisplayName("Should handle multiple failed login attempts")
                void authenticateUser_MultiplFailedAttempts() {
                        UserInfo testUser = user()
                                        .withPassword(ENCODED_PASSWORD)
                                        .build();
                        String emailHash = "hash_test_at_example_dot_com";

                        when(emailHashService.generateEmailHash(testUser.getEmail())).thenReturn(emailHash);
                        when(userRepository.findByEmailHash(emailHash))
                                        .thenReturn(Optional.of(testUser));
                        when(passwordEncoder.matches(PLAIN_PASSWORD, testUser.getPassword()))
                                        .thenReturn(false);

                        assertThrows(AuthenticationException.class,
                                        () -> authService.authenticateUser(testUser.getEmail(), PLAIN_PASSWORD));

                        assertThrows(AuthenticationException.class,
                                        () -> authService.authenticateUser(testUser.getEmail(), PLAIN_PASSWORD));

                        assertThrows(AuthenticationException.class,
                                        () -> authService.authenticateUser(testUser.getEmail(), PLAIN_PASSWORD));

                        verify(passwordEncoder, times(3)).matches(PLAIN_PASSWORD,
                                        testUser.getPassword());
                }
        }

        // ========== Validation Tests ==========

        @Nested
        @DisplayName("User Validation Tests")
        class ValidationTests {

                @Test
                @DisplayName("Should successfully validate user credentials")
                void validateUser_Success() {
                        UserInfo testUser = user()
                                        .withPassword(ENCODED_PASSWORD)
                                        .build();

                        when(passwordEncoder.matches(PLAIN_PASSWORD, testUser.getPassword()))
                                        .thenReturn(true);

                        boolean result = authService.validateUser(testUser, PLAIN_PASSWORD);

                        assertTrue(result);
                        verify(passwordEncoder).matches(PLAIN_PASSWORD, testUser.getPassword());
                }

                @Test
                @DisplayName("Should throw exception when password doesn't match")
                void validateUser_InvalidPassword() {
                        UserInfo testUser = user()
                                        .withPassword(ENCODED_PASSWORD)
                                        .build();

                        when(passwordEncoder.matches(PLAIN_PASSWORD, testUser.getPassword()))
                                        .thenReturn(false);

                        assertThrows(AuthenticationException.class,
                                        () -> authService.validateUser(testUser, PLAIN_PASSWORD));

                        verify(passwordEncoder).matches(PLAIN_PASSWORD, testUser.getPassword());
                }

                @Test
                @DisplayName("Should throw exception when credentials are expired")
                void validateUser_CredentialsExpired() {
                        UserInfo expiredCredsUser = user()
                                        .withPassword(ENCODED_PASSWORD)
                                        .credentialsExpired()
                                        .build();

                        when(passwordEncoder.matches(PLAIN_PASSWORD, expiredCredsUser.getPassword()))
                                        .thenReturn(true);

                        AuthenticationException exception = assertThrows(
                                        AuthenticationException.class,
                                        () -> authService.validateUser(expiredCredsUser, PLAIN_PASSWORD));

                        assertTrue(exception.getMessage().contains("expired"));
                }

                @Test
                @DisplayName("Should validate admin user credentials")
                void validateUser_AdminUser() {
                        UserInfo adminUser = user()
                                        .withEmail("admin@example.com")
                                        .withPassword(ENCODED_PASSWORD)
                                        .withRoles("ADMIN", "USER")
                                        .build();

                        when(passwordEncoder.matches(PLAIN_PASSWORD, adminUser.getPassword()))
                                        .thenReturn(true);

                        boolean result = authService.validateUser(adminUser, PLAIN_PASSWORD);

                        assertTrue(result);
                        assertEquals(2, adminUser.getRoles().size());
                        assertTrue(adminUser.getRoles().contains("ADMIN"));
                        assertTrue(adminUser.getRoles().contains("USER"));
                }

        }
        // ========== Additional Edge Case Tests ==========

        @Nested
        @DisplayName("Edge Case Tests")
        class EdgeCaseTests {

                @Test
                @DisplayName("Should handle null password gracefully")
                void authenticateUser_NullPassword() {
                        UserInfo testUser = user().build();
                        String emailHash = "hash_test_at_example_dot_com";

                        when(emailHashService.generateEmailHash(testUser.getEmail())).thenReturn(emailHash);
                        when(userRepository.findByEmailHash(emailHash))
                                        .thenReturn(Optional.of(testUser));

                        assertThrows(AuthenticationException.class,
                                        () -> authService.authenticateUser(testUser.getEmail(), null));

                        verify(emailHashService).generateEmailHash(testUser.getEmail());
                        verify(userRepository).findByEmailHash(emailHash);
                }

                @Test
                @DisplayName("Should handle empty email gracefully")
                void authenticateUser_EmptyEmail() {
                        assertThrows(AuthenticationException.class,
                                        () -> authService.authenticateUser("", PLAIN_PASSWORD));

                        verify(userRepository, never()).findByEmailHash(anyString());
                }

                @Test
                @DisplayName("Should handle user with multiple roles")
                void authenticateUser_MultipleRoles() {
                        UserInfo multiRoleUser = user()
                                        .withPassword(ENCODED_PASSWORD)
                                        .withRoles("USER", "ADMIN", "MODERATOR")
                                        .build();

                        TokenPair expectedTokens = tokens().build();
                        String emailHash = "hash_test_at_example_dot_com";

                        when(emailHashService.generateEmailHash(multiRoleUser.getEmail())).thenReturn(emailHash);
                        when(userRepository.findByEmailHash(emailHash))
                                        .thenReturn(Optional.of(multiRoleUser));
                        when(passwordEncoder.matches(PLAIN_PASSWORD, multiRoleUser.getPassword()))
                                        .thenReturn(true);
                        when(jwtService.generateTempToken(multiRoleUser.getEmail())).thenReturn("temp");
                        when(jwtService.generateTokenPair(multiRoleUser, multiRoleUser.getRoles()))
                                        .thenReturn(expectedTokens);

                        LoginResult result = authService.authenticateUser(
                                        multiRoleUser.getEmail(),
                                        PLAIN_PASSWORD);

                        assertTrue(result.isSuccess());
                        assertEquals(3, multiRoleUser.getRoles().size());
                        verify(jwtService).generateTokenPair(multiRoleUser,
                                        multiRoleUser.getRoles());
                }

                @Test
                @DisplayName("Should handle user with 2FA pending status")
                void authenticateUser_2FAPending() {
                        UserInfo pendingUser = user()
                                        .withPassword(ENCODED_PASSWORD)
                                        .with2FAPending()
                                        .build();

                        String emailHash = "hash_test_at_example_dot_com";
                        when(emailHashService.generateEmailHash(pendingUser.getEmail())).thenReturn(emailHash);
                        when(userRepository.findByEmailHash(emailHash))
                                        .thenReturn(Optional.of(pendingUser));
                        when(passwordEncoder.matches(PLAIN_PASSWORD, pendingUser.getPassword()))
                                        .thenReturn(true);

                        // This test documents the expected behavior when 2FA setup is pending
                        assertDoesNotThrow(
                                        () -> authService.authenticateUser(pendingUser.getEmail(), PLAIN_PASSWORD));
                }
        }

        @Nested
        @DisplayName("Profile Update Tests")
        class ProfileUpdateTests {

                @Test
                @DisplayName("Should block OAuth user email change")
                void updateUserProfile_OAuthEmailChange_Blocked() {
                        UserInfo oauthUser = new UserInfo();
                        oauthUser.setEmail("oauth@example.com");
                        oauthUser.setAuthType(AuthType.OAUTH);

                        UserProfileDTO updates = new UserProfileDTO(
                                        "new-email@example.com",
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        false);

                        IllegalArgumentException exception = assertThrows(
                                        IllegalArgumentException.class,
                                        () -> authService.updateUserProfile(oauthUser, updates));

                        assertEquals("OAuth users cannot change their email address", exception.getMessage());
                        verify(userRepository, never()).save(any(UserInfo.class));
                }

                @Test
                @DisplayName("Should allow password user email change")
                void updateUserProfile_PasswordEmailChange_Allowed() {
                        UserInfo passwordUser = new UserInfo();
                        passwordUser.setEmail("password@example.com");
                        passwordUser.setAuthType(AuthType.PASSWORD);

                        UserProfileDTO updates = new UserProfileDTO(
                                        "updated@example.com",
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        false);

                        authService.updateUserProfile(passwordUser, updates);

                        assertEquals("updated@example.com", passwordUser.getEmail());
                        verify(userRepository).save(passwordUser);
                }

                @Test
                @DisplayName("Should block admin user email change")
                void updateUserProfile_AdminEmailChange_Blocked() {
                        UserInfo adminUser = new UserInfo();
                        adminUser.setEmail("admin@example.com");
                        adminUser.setAuthType(AuthType.PASSWORD);
                        adminUser.setAdminTier(AdminTier.ADMIN);

                        UserProfileDTO updates = new UserProfileDTO(
                                        "new-admin@example.com",
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        false);

                        IllegalArgumentException exception = assertThrows(
                                        IllegalArgumentException.class,
                                        () -> authService.updateUserProfile(adminUser, updates));

                        assertEquals("Admin users cannot change their own email address", exception.getMessage());
                        verify(userRepository, never()).save(any(UserInfo.class));
                }
        }
}
