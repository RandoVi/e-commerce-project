package kood.security.passwordReset.service;

import static kood.security.common.util.TestDataBuilder.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import kood.security.auth.repository.UserRepository;
import kood.security.auth.entity.UserInfo;
import kood.security.auth.service.JwtService;
import kood.security.exceptions.AuthenticationException;
import kood.security.passwordReset.entity.PasswordResetToken;
import kood.security.passwordReset.repository.ResetTokenRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("PasswordResetService Tests")
public class PasswordResetServiceTests {

        @Mock
        private ResetTokenRepository resetTokenRepository;

        @Mock
        private UserRepository userRepository;

        @Mock
        private PasswordEncoder passwordEncoder;

        @Mock
        private JwtService jwtService;

        @InjectMocks
        private PasswordResetService passwordResetService;

        // ========================================
        // Verify Reset Token Tests
        // ========================================
        @Nested
        @DisplayName("Verify Reset Token Tests")
        class VerifyResetTokenTests {

                @Test
                @DisplayName("Should throw exception when token is null")
                void verifyToken_NullToken() {
                        IllegalArgumentException exception = assertThrows(
                                        IllegalArgumentException.class,
                                        () -> passwordResetService.verifyResetTokenValidity(null));

                        assertEquals("Token is required", exception.getMessage());
                        verify(resetTokenRepository, never()).findByToken(anyString());
                }

                @Test
                @DisplayName("Should throw exception when token is empty")
                void verifyToken_EmptyToken() {
                        IllegalArgumentException exception = assertThrows(
                                        IllegalArgumentException.class,
                                        () -> passwordResetService.verifyResetTokenValidity(""));

                        assertEquals("Token is required", exception.getMessage());
                        verify(resetTokenRepository, never()).findByToken(anyString());
                }

                @Test
                @DisplayName("Should throw exception when token is blank")
                void verifyToken_BlankToken() {
                        IllegalArgumentException exception = assertThrows(
                                        IllegalArgumentException.class,
                                        () -> passwordResetService.verifyResetTokenValidity("   "));

                        assertEquals("Token is required", exception.getMessage());
                }

                @Test
                @DisplayName("Should throw exception when token not found in database")
                void verifyToken_NotFound() {
                        when(resetTokenRepository.findByToken("invalidToken"))
                                        .thenReturn(Optional.empty());

                        AuthenticationException exception = assertThrows(
                                        AuthenticationException.class,
                                        () -> passwordResetService.verifyResetTokenValidity("invalidToken"));

                        assertEquals("Invalid token", exception.getMessage());
                }

                @Test
                @DisplayName("Should throw exception when token is expired")
                void verifyToken_Expired() {
                        PasswordResetToken expiredToken = new PasswordResetToken();
                        expiredToken.setToken("expiredToken");
                        expiredToken.setExpiresAt(LocalDateTime.now().minusHours(1));

                        when(resetTokenRepository.findByToken("expiredToken"))
                                        .thenReturn(Optional.of(expiredToken));

                        AuthenticationException exception = assertThrows(
                                        AuthenticationException.class,
                                        () -> passwordResetService.verifyResetTokenValidity("expiredToken"));

                        assertEquals("Token has expired", exception.getMessage());
                }

                @Test
                @DisplayName("Should throw exception when token is already used")
                void verifyToken_AlreadyUsed() {
                        PasswordResetToken usedToken = new PasswordResetToken();
                        usedToken.setToken("usedToken");
                        usedToken.setExpiresAt(LocalDateTime.now().plusHours(1));
                        usedToken.markAsUsed();

                        when(resetTokenRepository.findByToken("usedToken"))
                                        .thenReturn(Optional.of(usedToken));

                        AuthenticationException exception = assertThrows(
                                        AuthenticationException.class,
                                        () -> passwordResetService.verifyResetTokenValidity("usedToken"));

                        assertEquals("Token has already been used", exception.getMessage());
                }

                @Test
                @DisplayName("Should pass when token is valid")
                void verifyToken_Valid() {
                        PasswordResetToken validToken = new PasswordResetToken();
                        validToken.setToken("validToken");
                        validToken.setExpiresAt(LocalDateTime.now().plusHours(1));

                        when(resetTokenRepository.findByToken("validToken"))
                                        .thenReturn(Optional.of(validToken));

                        // Should not throw
                        assertDoesNotThrow(
                                        () -> passwordResetService.verifyResetTokenValidity("validToken"));
                }
        }

        // ========================================
        // Reset Password Tests
        // ========================================
        @Nested
        @DisplayName("Reset Password Tests")
        class ResetPasswordTests {

                private UserInfo testUser;
                private PasswordResetToken validToken;

                @BeforeEach
                void setUp() {
                        testUser = user().withEmail("test@email.com").build();

                        validToken = new PasswordResetToken();
                        validToken.setToken("validToken");
                        validToken.setUser(testUser);
                        validToken.setExpiresAt(LocalDateTime.now().plusHours(1));
                }

                @Test
                @DisplayName("Should throw exception when token is blank")
                void resetPassword_BlankToken() {
                        IllegalArgumentException exception = assertThrows(
                                        IllegalArgumentException.class,
                                        () -> passwordResetService.resetPasswordForUser("", "newPassword123"));

                        assertEquals("Reset token not found.", exception.getMessage());
                }

                @Test
                @DisplayName("Should throw exception when password is blank")
                void resetPassword_BlankPassword() {
                        IllegalArgumentException exception = assertThrows(
                                        IllegalArgumentException.class,
                                        () -> passwordResetService.resetPasswordForUser("validToken", ""));

                        assertEquals("New password not found.", exception.getMessage());
                }

                @Test
                @DisplayName("Should throw exception when password is too short")
                void resetPassword_PasswordTooShort() {
                        IllegalArgumentException exception = assertThrows(
                                        IllegalArgumentException.class,
                                        () -> passwordResetService.resetPasswordForUser("validToken", "123"));

                        assertEquals("Requested password is too short.", exception.getMessage());
                }

                @Test
                @DisplayName("Should throw exception when token not found")
                void resetPassword_TokenNotFound() {
                        when(resetTokenRepository.findByToken("invalidToken"))
                                        .thenReturn(Optional.empty());

                        IllegalArgumentException exception = assertThrows(
                                        IllegalArgumentException.class,
                                        () -> passwordResetService.resetPasswordForUser("invalidToken",
                                                        "validPassword"));

                        assertEquals("Reset token not found.", exception.getMessage());
                }

                @Test
                @DisplayName("Should throw exception when token expired")
                void resetPassword_TokenExpired() {
                        PasswordResetToken expiredToken = new PasswordResetToken();
                        expiredToken.setToken("expiredToken");
                        expiredToken.setExpiresAt(LocalDateTime.now().minusHours(1));

                        when(resetTokenRepository.findByToken("expiredToken"))
                                        .thenReturn(Optional.of(expiredToken));

                        AuthenticationException exception = assertThrows(
                                        AuthenticationException.class,
                                        () -> passwordResetService.resetPasswordForUser("expiredToken",
                                                        "validPassword"));

                        assertEquals("Reset token has expired.", exception.getMessage());
                        verify(resetTokenRepository).delete(expiredToken);
                }

                @Test
                @DisplayName("Should successfully reset password")
                void resetPassword_Success() {
                        when(resetTokenRepository.findByToken("validToken"))
                                        .thenReturn(Optional.of(validToken));
                        when(passwordEncoder.encode("newPassword123"))
                                        .thenReturn("encodedPassword");

                        assertDoesNotThrow(
                                        () -> passwordResetService.resetPasswordForUser("validToken",
                                                        "newPassword123"));

                        verify(passwordEncoder).encode("newPassword123");
                        verify(userRepository).save(Objects.requireNonNull(testUser));
                        verify(jwtService).revokeAllUserTokens(testUser.getId());
                        verify(resetTokenRepository).delete(Objects.requireNonNull(validToken));
                }
        }
}