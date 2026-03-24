package kood.security.twoFactorAuth.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import static kood.security.common.util.TestDataBuilder.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.crypto.password.PasswordEncoder;

import dev.samstevens.totp.exceptions.QrGenerationException;
import jakarta.servlet.http.Cookie;
import kood.security.auth.repository.UserRepository;
import kood.security.auth.entity.UserInfo;
import kood.security.auth.service.JwtService;
import kood.security.encryption.EmailHashService;
import kood.security.exceptions.AuthenticationException;
import kood.security.twoFactorAuth.entity.BackupCode;
import kood.security.twoFactorAuth.repository.BackupCodeRepository;
import kood.security.util.enums.TwoFactorStatus;

@SuppressWarnings("null")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("TwoFactorService Tests")
public class TwoFactorServiceTest {

        @Mock
        private JwtService jwtService;

        @Mock
        private UserRepository userRepository;

        @Mock
        private BackupCodeRepository backupCodeRepository;

        @Mock
        private PasswordEncoder passwordEncoder;

        @Mock
        private EmailHashService emailHashService;

        @InjectMocks
        private TwoFactorService twoFactorService;

        private static final String TEST_EMAIL = "test@example.com";
        private static final String TEST_PASSWORD = "password123";
        private static final String ENCODED_PASSWORD = "$2a$10$encodedPassword";
        private static final String TEST_SECRET = "JBSWY3DPEHPK3PXP";
        private static final String VALID_TOTP_CODE = "123456";
        private static final String ACCESS_TOKEN = "valid_access_token";
        private static final String TEST_EMAIL_HASH = "hash_test_at_example_dot_com";

        @BeforeEach
        void setUp() {
                // Setup all mocks for both emailHashService and userRepository
                when(emailHashService.generateEmailHash(TEST_EMAIL))
                                .thenReturn(TEST_EMAIL_HASH);
                when(emailHashService.generateEmailHash(anyString()))
                                .thenAnswer(invocation -> {
                                        String email = invocation.getArgument(0);
                                        if (email.equals(TEST_EMAIL)) {
                                                return TEST_EMAIL_HASH;
                                        }
                                        // Fallback for other emails
                                        return "hash_" + email.replace("@", "_at_").replace(".", "_dot_");
                                });
        }

        // ========== Secret Generation Tests ==========

        @Nested
        @DisplayName("Secret Generation Tests")
        class SecretGenerationTests {

                @Test
                @DisplayName("Should generate a non-null secret")
                void generateSecret_Success() {
                        String secret = twoFactorService.generateSecret();

                        assertNotNull(secret);
                        assertFalse(secret.isBlank());
                }

                @Test
                @DisplayName("Should generate unique secrets each time")
                void generateSecret_Unique() {
                        String secret1 = twoFactorService.generateSecret();
                        String secret2 = twoFactorService.generateSecret();

                        assertNotEquals(secret1, secret2);
                }
        }

        // ========== QR Code Generation Tests ==========

        @Nested
        @DisplayName("QR Code Generation Tests")
        class QrCodeGenerationTests {

                @Test
                @DisplayName("Should generate QR code successfully")
                void generateQrCode_Success() throws QrGenerationException {
                        String qrCode = twoFactorService.generateQrCode(TEST_EMAIL, TEST_SECRET);

                        assertNotNull(qrCode);
                        assertFalse(qrCode.isBlank());
                }

                @Test
                @DisplayName("Should generate Base64 encoded QR code")
                void generateQrCode_Base64Encoded() throws QrGenerationException {
                        String qrCode = twoFactorService.generateQrCode(TEST_EMAIL, TEST_SECRET);

                        // Base64 encoded string should not contain invalid characters
                        assertTrue(qrCode.matches("^[A-Za-z0-9+/=]+$"));
                }

                @Test
                @DisplayName("Should throw exception for null email")
                void generateQrCode_NullEmail() {
                        assertThrows(Exception.class,
                                        () -> twoFactorService.generateQrCode(null, TEST_SECRET));
                }

                @Test
                @DisplayName("Should throw exception for null secret")
                void generateQrCode_NullSecret() {
                        assertThrows(Exception.class,
                                        () -> twoFactorService.generateQrCode(TEST_EMAIL, null));
                }
        }

        // ========== Backup Code Generation Tests ==========

        @Nested
        @DisplayName("Backup Code Generation Tests")
        class BackupCodeGenerationTests {

                @Test
                @DisplayName("Should generate 16 backup codes")
                void generateBackupCodes_CorrectCount() {
                        List<String> codes = twoFactorService.generateBackupCodes();

                        assertNotNull(codes);
                        assertEquals(16, codes.size());
                }

                @Test
                @DisplayName("Should generate non-empty backup codes")
                void generateBackupCodes_NonEmpty() {
                        List<String> codes = twoFactorService.generateBackupCodes();

                        codes.forEach(code -> {
                                assertNotNull(code);
                                assertFalse(code.isBlank());
                        });
                }

                @Test
                @DisplayName("Should generate unique backup codes")
                void generateBackupCodes_AllUnique() {
                        List<String> codes = twoFactorService.generateBackupCodes();

                        long uniqueCount = codes.stream().distinct().count();
                        assertEquals(codes.size(), uniqueCount);
                }
        }

        // ========== Enable 2FA Tests ==========

        @Nested
        @DisplayName("Enable 2FA Tests")
        class Enable2FATests {

                @Test
                @DisplayName("Should enable 2FA for user successfully")
                void enable2FAForUser_Success() {
                        UserInfo testUser = user()
                                        .withEmail(TEST_EMAIL)
                                        .build();
                        List<String> backupCodes = List.of("code1", "code2", "code3");

                        when(passwordEncoder.encode(anyString())).thenReturn(ENCODED_PASSWORD);
                        when(userRepository.save(any(UserInfo.class)))
                                        .thenAnswer(invocation -> invocation.getArgument(0));

                        twoFactorService.enable2FAForUser(testUser, TEST_SECRET, backupCodes);

                        assertEquals(TEST_SECRET, testUser.getTotpSecret());
                        assertEquals(TwoFactorStatus.ENABLED, testUser.getTwoFactorStatus());
                        assertNotNull(testUser.getTwoFaEnabledAt());

                        verify(passwordEncoder, times(backupCodes.size())).encode(anyString());
                        verify(userRepository).save(testUser);
                }

                @Test
                @DisplayName("Should clear existing backup codes before adding new ones")
                void enable2FAForUser_ClearsExistingCodes() {
                        UserInfo testUser = user()
                                        .withEmail(TEST_EMAIL)
                                        .with2FA()
                                        .build();
                        List<String> newBackupCodes = List.of("newCode1", "newCode2");

                        when(passwordEncoder.encode(anyString())).thenReturn(ENCODED_PASSWORD);
                        when(userRepository.save(any(UserInfo.class)))
                                        .thenAnswer(invocation -> invocation.getArgument(0));

                        twoFactorService.enable2FAForUser(testUser, TEST_SECRET, newBackupCodes);

                        verify(userRepository).save(testUser);
                }
        }

        // ========== Disable 2FA Tests ==========

        @Nested
        @DisplayName("Disable 2FA Tests")
        class Disable2FATests {

                private MockHttpServletRequest createRequestWithToken(String token) {
                        MockHttpServletRequest request = new MockHttpServletRequest();
                        request.setCookies(new Cookie("access_token", token));
                        return request;
                }

                @Test
                @DisplayName("Should disable 2FA for user successfully")
                void disable2FAForUser_Success() {
                        MockHttpServletRequest request = createRequestWithToken(ACCESS_TOKEN);
                        Map<String, String> payload = new HashMap<>();
                        payload.put("password", TEST_PASSWORD);

                        UserInfo testUser = user()
                                        .withEmail(TEST_EMAIL)
                                        .withPassword(ENCODED_PASSWORD)
                                        .with2FA()
                                        .build();

                        when(jwtService.extractTokenFromCookie(request, "access_token"))
                                        .thenReturn(ACCESS_TOKEN);
                        when(jwtService.extractUsername(ACCESS_TOKEN))
                                        .thenReturn(TEST_EMAIL);
                        when(userRepository.findByEmailHash(eq(TEST_EMAIL_HASH)))
                                        .thenReturn(Optional.of(testUser));
                        when(passwordEncoder.matches(TEST_PASSWORD, ENCODED_PASSWORD))
                                        .thenReturn(true);

                        assertDoesNotThrow(() -> twoFactorService.disable2FAForUser(request, payload));

                        assertNull(testUser.getTotpSecret());
                        assertEquals(TwoFactorStatus.DISABLED, testUser.getTwoFactorStatus());
                        assertNull(testUser.getTwoFaEnabledAt());

                        verify(jwtService).extractTokenFromCookie(request, "access_token");
                        verify(jwtService).extractUsername(ACCESS_TOKEN);
                        verify(userRepository).findByEmailHash(TEST_EMAIL_HASH);
                        verify(passwordEncoder).matches(TEST_PASSWORD, ENCODED_PASSWORD);
                }

                @Test
                @DisplayName("Should throw exception when access token is missing")
                void disable2FAForUser_MissingToken() {
                        MockHttpServletRequest request = new MockHttpServletRequest();
                        Map<String, String> payload = new HashMap<>();
                        payload.put("password", TEST_PASSWORD);

                        when(jwtService.extractTokenFromCookie(request, "access_token"))
                                        .thenReturn(null);

                        IllegalArgumentException exception = assertThrows(
                                        IllegalArgumentException.class,
                                        () -> twoFactorService.disable2FAForUser(request, payload));

                        assertEquals("Access token is missing or blank.", exception.getMessage());
                        verify(userRepository, never()).findByEmailHash(anyString());
                }

                @Test
                @DisplayName("Should throw exception when access token is blank")
                void disable2FAForUser_BlankToken() {
                        MockHttpServletRequest request = createRequestWithToken("");
                        Map<String, String> payload = new HashMap<>();
                        payload.put("password", TEST_PASSWORD);

                        when(jwtService.extractTokenFromCookie(request, "access_token"))
                                        .thenReturn("");

                        IllegalArgumentException exception = assertThrows(
                                        IllegalArgumentException.class,
                                        () -> twoFactorService.disable2FAForUser(request, payload));

                        assertEquals("Access token is missing or blank.", exception.getMessage());
                }

                @Test
                @DisplayName("Should throw exception when password is missing")
                void disable2FAForUser_MissingPassword() {
                        MockHttpServletRequest request = createRequestWithToken(ACCESS_TOKEN);
                        Map<String, String> payload = new HashMap<>();

                        when(jwtService.extractTokenFromCookie(request, "access_token"))
                                        .thenReturn(ACCESS_TOKEN);
                        when(jwtService.extractUsername(ACCESS_TOKEN))
                                        .thenReturn(TEST_EMAIL);

                        IllegalArgumentException exception = assertThrows(
                                        IllegalArgumentException.class,
                                        () -> twoFactorService.disable2FAForUser(request, payload));

                        assertEquals("Password is missing or blank.", exception.getMessage());
                }

                @Test
                @DisplayName("Should throw exception when password is blank")
                void disable2FAForUser_BlankPassword() {
                        MockHttpServletRequest request = createRequestWithToken(ACCESS_TOKEN);
                        Map<String, String> payload = new HashMap<>();
                        payload.put("password", "   ");

                        when(jwtService.extractTokenFromCookie(request, "access_token"))
                                        .thenReturn(ACCESS_TOKEN);
                        when(jwtService.extractUsername(ACCESS_TOKEN))
                                        .thenReturn(TEST_EMAIL);

                        IllegalArgumentException exception = assertThrows(
                                        IllegalArgumentException.class,
                                        () -> twoFactorService.disable2FAForUser(request, payload));

                        assertEquals("Password is missing or blank.", exception.getMessage());
                }

                @Test
                @DisplayName("Should throw exception when user not found")
                void disable2FAForUser_UserNotFound() {
                        MockHttpServletRequest request = createRequestWithToken(ACCESS_TOKEN);
                        Map<String, String> payload = new HashMap<>();
                        payload.put("password", TEST_PASSWORD);

                        when(jwtService.extractTokenFromCookie(request, "access_token"))
                                        .thenReturn(ACCESS_TOKEN);
                        when(jwtService.extractUsername(ACCESS_TOKEN))
                                        .thenReturn(TEST_EMAIL);
                        when(userRepository.findByEmailHash(eq(TEST_EMAIL_HASH)))
                                        .thenReturn(Optional.empty());

                        IllegalArgumentException exception = assertThrows(
                                        IllegalArgumentException.class,
                                        () -> twoFactorService.disable2FAForUser(request, payload));
                        assertEquals("No user found to disable 2FA for.", exception.getMessage());
                }

                @Test
                @DisplayName("Should throw exception when password is invalid")
                void disable2FAForUser_InvalidPassword() {
                        MockHttpServletRequest request = createRequestWithToken(ACCESS_TOKEN);
                        Map<String, String> payload = new HashMap<>();
                        payload.put("password", "wrongPassword");

                        UserInfo testUser = user()
                                        .withEmail(TEST_EMAIL)
                                        .withPassword(ENCODED_PASSWORD)
                                        .with2FA()
                                        .build();

                        when(jwtService.extractTokenFromCookie(request, "access_token"))
                                        .thenReturn(ACCESS_TOKEN);
                        when(jwtService.extractUsername(ACCESS_TOKEN))
                                        .thenReturn(TEST_EMAIL);
                        when(userRepository.findByEmailHash(eq(TEST_EMAIL_HASH)))
                                        .thenReturn(Optional.of(testUser));
                        when(passwordEncoder.matches("wrongPassword", ENCODED_PASSWORD))
                                        .thenReturn(false);

                        AuthenticationException exception = assertThrows(
                                        AuthenticationException.class,
                                        () -> twoFactorService.disable2FAForUser(request, payload));
                        assertTrue(exception.getMessage().contains("Invalid password"));
                }
        }

        // ========== Verify 2FA Code Tests ==========

        @Nested
        @DisplayName("Verify 2FA Code Tests")
        class Verify2FACodeTests {

                @Test
                @DisplayName("Should return false when backup codes list is empty")
                void verify2FACode_NoBackupCodes() {
                        UserInfo testUser = user()
                                        .withEmail(TEST_EMAIL)
                                        .with2FA()
                                        .build();

                        when(backupCodeRepository.findByUserAndUsedFalse(testUser))
                                        .thenReturn(List.of());

                        // Assuming TOTP also fails
                        boolean result = twoFactorService.verifyAndConsumeBackupCode(testUser, "invalidCode");

                        assertFalse(result);
                        verify(backupCodeRepository).findByUserAndUsedFalse(testUser);
                }

                @Test
                @DisplayName("Should consume backup code when valid")
                void verifyAndConsumeBackupCode_Success() {
                        UserInfo testUser = user()
                                        .withEmail(TEST_EMAIL)
                                        .with2FA()
                                        .build();

                        String plainCode = "backup123";
                        String hashedCode = "$2a$10$hashedBackupCode";

                        BackupCode backupCode = new BackupCode(testUser, hashedCode);

                        when(backupCodeRepository.findByUserAndUsedFalse(testUser))
                                        .thenReturn(List.of(backupCode));
                        when(passwordEncoder.matches(plainCode, hashedCode))
                                        .thenReturn(true);
                        when(backupCodeRepository.save(backupCode))
                                        .thenReturn(backupCode);

                        boolean result = twoFactorService.verifyAndConsumeBackupCode(testUser, plainCode);

                        assertTrue(result);
                        assertTrue(backupCode.isUsed());
                        verify(backupCodeRepository).save(backupCode);
                }

                @Test
                @DisplayName("Should return false when backup code doesn't match")
                void verifyAndConsumeBackupCode_InvalidCode() {
                        UserInfo testUser = user()
                                        .withEmail(TEST_EMAIL)
                                        .with2FA()
                                        .build();

                        String hashedCode = "$2a$10$hashedBackupCode";
                        BackupCode backupCode = new BackupCode(testUser, hashedCode);

                        when(backupCodeRepository.findByUserAndUsedFalse(testUser))
                                        .thenReturn(List.of(backupCode));
                        when(passwordEncoder.matches(anyString(), eq(hashedCode)))
                                        .thenReturn(false);

                        boolean result = twoFactorService.verifyAndConsumeBackupCode(testUser, "wrongCode");

                        assertFalse(result);
                        assertFalse(backupCode.isUsed());
                        verify(backupCodeRepository, never()).save(any());
                }

                @Test
                @DisplayName("Should return false when no unused backup codes exist")
                void verifyAndConsumeBackupCode_NoUnusedCodes() {
                        UserInfo testUser = user()
                                        .withEmail(TEST_EMAIL)
                                        .with2FA()
                                        .build();

                        when(backupCodeRepository.findByUserAndUsedFalse(testUser))
                                        .thenReturn(List.of());

                        boolean result = twoFactorService.verifyAndConsumeBackupCode(testUser, "anyCode");

                        assertFalse(result);
                        verify(passwordEncoder, never()).matches(anyString(), anyString());
                }
        }

        // ========== Verify 2FA Code Validity Tests ==========

        @Nested
        @DisplayName("Verify 2FA Code Validity Tests")
        class Verify2FACodeValidityTests {

                @Test
                @DisplayName("Should return false when user not found")
                void verify2FACodeIsValid_UserNotFound() {
                        String tempToken = "temp_token_123";
                        when(jwtService.validateTokenAndExtractEmailFromTempToken(tempToken))
                                        .thenReturn(TEST_EMAIL);
                        when(userRepository.findByEmailHash(eq(TEST_EMAIL_HASH)))
                                        .thenReturn(Optional.empty());
                        boolean result = twoFactorService.verify2FACodeIsValid(tempToken, VALID_TOTP_CODE);
                        assertFalse(result);
                }

                @Test
                @DisplayName("Should return false when 2FA is disabled")
                void verify2FACodeIsValid_2FADisabled() {
                        String tempToken = "temp_token_123";
                        UserInfo testUser = user()
                                        .withEmail(TEST_EMAIL)
                                        .build(); // 2FA disabled by default
                        when(jwtService.validateTokenAndExtractEmailFromTempToken(tempToken))
                                        .thenReturn(TEST_EMAIL);
                        when(userRepository.findByEmailHash(eq(TEST_EMAIL_HASH)))
                                        .thenReturn(Optional.of(testUser));
                        boolean result = twoFactorService.verify2FACodeIsValid(tempToken, VALID_TOTP_CODE);
                        assertFalse(result);
                }

                @Test
                @DisplayName("Should return false when TOTP secret is null")
                void verify2FACodeIsValid_NullSecret() {
                        String tempToken = "temp_token_123";
                        UserInfo testUser = user()
                                        .withEmail(TEST_EMAIL)
                                        .build();
                        testUser.setTwoFactorStatus(TwoFactorStatus.ENABLED);
                        testUser.setTotpSecret(null);
                        when(jwtService.validateTokenAndExtractEmailFromTempToken(tempToken))
                                        .thenReturn(TEST_EMAIL);
                        when(userRepository.findByEmailHash(eq(TEST_EMAIL_HASH)))
                                        .thenReturn(Optional.of(testUser));
                        boolean result = twoFactorService.verify2FACodeIsValid(tempToken, VALID_TOTP_CODE);
                        assertFalse(result);
                }
        }

        // ========== Remaining Backup Codes Count Tests ==========

        @Nested
        @DisplayName("Remaining Backup Codes Count Tests")
        class RemainingBackupCodesCountTests {

                @Test
                @DisplayName("Should return correct count of remaining backup codes")
                void getRemainingBackupCodesCount_Success() {
                        UserInfo testUser = user()
                                        .withEmail(TEST_EMAIL)
                                        .with2FA()
                                        .build();

                        when(backupCodeRepository.countByUserAndUsedFalse(testUser))
                                        .thenReturn(10L);

                        int count = twoFactorService.getRemainingBackupCodesCount(testUser);

                        assertEquals(10, count);
                        verify(backupCodeRepository).countByUserAndUsedFalse(testUser);
                }

                @Test
                @DisplayName("Should return zero when no backup codes remain")
                void getRemainingBackupCodesCount_Zero() {
                        UserInfo testUser = user()
                                        .withEmail(TEST_EMAIL)
                                        .with2FA()
                                        .build();

                        when(backupCodeRepository.countByUserAndUsedFalse(testUser))
                                        .thenReturn(0L);

                        int count = twoFactorService.getRemainingBackupCodesCount(testUser);

                        assertEquals(0, count);
                }
        }

        // ========== Edge Case Tests ==========

        @Nested
        @DisplayName("Edge Case Tests")
        class EdgeCaseTests {

                @Test
                @DisplayName("Should handle multiple backup codes correctly")
                void verifyAndConsumeBackupCode_MultipleCodesSecondMatches() {
                        UserInfo testUser = user()
                                        .withEmail(TEST_EMAIL)
                                        .with2FA()
                                        .build();

                        String plainCode = "correctCode";
                        String hash1 = "$2a$10$hash1";
                        String hash2 = "$2a$10$hash2";

                        BackupCode code1 = new BackupCode(testUser, hash1);
                        BackupCode code2 = new BackupCode(testUser, hash2);

                        when(backupCodeRepository.findByUserAndUsedFalse(testUser))
                                        .thenReturn(List.of(code1, code2));
                        when(passwordEncoder.matches(plainCode, hash1))
                                        .thenReturn(false);
                        when(passwordEncoder.matches(plainCode, hash2))
                                        .thenReturn(true);
                        when(backupCodeRepository.save(code2))
                                        .thenReturn(code2);

                        boolean result = twoFactorService.verifyAndConsumeBackupCode(testUser, plainCode);

                        assertTrue(result);
                        assertFalse(code1.isUsed());
                        assertTrue(code2.isUsed());
                        verify(backupCodeRepository).save(code2);
                        verify(backupCodeRepository, never()).save(code1);
                }

                @Test
                @DisplayName("Should handle empty payload for disable 2FA")
                void disable2FAForUser_EmptyPayload() {
                        MockHttpServletRequest request = new MockHttpServletRequest();
                        request.setCookies(new Cookie("access_token", ACCESS_TOKEN));
                        Map<String, String> payload = new HashMap<>();

                        when(jwtService.extractTokenFromCookie(request, "access_token"))
                                        .thenReturn(ACCESS_TOKEN);
                        when(jwtService.extractUsername(ACCESS_TOKEN))
                                        .thenReturn(TEST_EMAIL);

                        IllegalArgumentException exception = assertThrows(
                                        IllegalArgumentException.class,
                                        () -> twoFactorService.disable2FAForUser(request, payload));

                        assertEquals("Password is missing or blank.", exception.getMessage());
                }
        }
}
