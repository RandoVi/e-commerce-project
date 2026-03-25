package kood.security.twoFactorAuth.controller;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.fasterxml.jackson.databind.ObjectMapper;

import dev.samstevens.totp.exceptions.QrGenerationException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import kood.security.auth.service.AuthService;
import kood.security.exceptions.AuthenticationException;
import kood.security.exceptions.InvalidTokenException;
import kood.security.twoFactorAuth.dto.TwoFactorSetupResponse;
import kood.security.twoFactorAuth.service.TwoFactorService;

@SuppressWarnings("null")
@ExtendWith(MockitoExtension.class)
@DisplayName("2FA Controller Tests")
public class twoFactorAuthControllerTests {

        @Mock
        private AuthService authService;

        @Mock
        private TwoFactorService twoFactorService;

        @InjectMocks
        private TwoFactorController twoFactorController;

        private MockMvc mockMvc;
        private ObjectMapper objectMapper;

        @BeforeEach
        void setUp() {
                mockMvc = MockMvcBuilders.standaloneSetup(twoFactorController).build();
                objectMapper = new ObjectMapper();
        }
        // ========== 2FA Setup tests ==========

        @Nested
        @DisplayName("2FA Setup tests")
        class twoFactorSetupTests {

                @Test
                @DisplayName("Should successfully activate(setup) 2FA for user")
                void setup2FA_Success() throws Exception {

                        TwoFactorSetupResponse response = new TwoFactorSetupResponse("testQrCode", "secretKey",
                                        List.of("backupCode1, backupCode2"));

                        when(authService.setup2FA(any(HttpServletRequest.class))).thenReturn(response);

                        mockMvc.perform(post("/api/2fa/setup")
                                        .contentType(MediaType.APPLICATION_JSON))
                                        .andExpect(status().isOk())
                                        .andExpect(jsonPath("$.qrCodeUri").exists());

                        verify(authService, times(1)).setup2FA(any(HttpServletRequest.class));
                }

                @Test
                @DisplayName("Should return 500 when failing to generate QR Code")
                void setup2FA_FailureQrCodeGenerationFailure() throws Exception {

                        when(authService.setup2FA(any(HttpServletRequest.class))).thenThrow(
                                        new QrGenerationException("Failed to generate QR code", null));

                        mockMvc.perform(post("/api/2fa/setup")
                                        .contentType(MediaType.APPLICATION_JSON))
                                        .andExpect(status().isInternalServerError())
                                        .andExpect(jsonPath("$.error").exists());

                        verify(authService, times(1)).setup2FA(any(HttpServletRequest.class));
                }

                @Test
                @DisplayName("Should return 401 when unauthorized")
                void setup2FA_FailureUnauthorized() throws Exception {

                        when(authService.setup2FA(any(HttpServletRequest.class))).thenThrow(
                                        new AuthenticationException(
                                                        "2FA is already enabled. Disable it first to re-setup."));

                        mockMvc.perform(post("/api/2fa/setup")
                                        .contentType(MediaType.APPLICATION_JSON))
                                        .andExpect(status().isUnauthorized())
                                        .andExpect(jsonPath("$.error").exists());

                        verify(authService, times(1)).setup2FA(any(HttpServletRequest.class));
                }

                @Test
                @DisplayName("Should return 400 when failing to generate QR Code")
                void setup2FA_Failure() throws Exception {

                        when(authService.setup2FA(any(HttpServletRequest.class))).thenThrow(
                                        new IllegalArgumentException("User not found"));

                        mockMvc.perform(post("/api/2fa/setup")
                                        .contentType(MediaType.APPLICATION_JSON))
                                        .andExpect(status().isBadRequest())
                                        .andExpect(jsonPath("$.error").exists());

                        verify(authService, times(1)).setup2FA(any(HttpServletRequest.class));
                }

        }

        // ========== 2FA Setup verification tests ==========

        @Nested
        @DisplayName("2FA Setup verification tests")
        class twoFactorSetupVerificationTests {

                @Test
                @DisplayName("Should verify setup successfully with a valid code")
                void verify2FASetup_Success() throws Exception {
                        Map<String, String> payload = new HashMap<>();
                        payload.put("code", "123test456");

                        when(authService.verify2FASetup(any(HttpServletRequest.class), anyMap())).thenReturn(true);

                        mockMvc.perform(post("/api/2fa/setup/verify")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(Objects.requireNonNull(objectMapper.writeValueAsString(payload))))
                                        .andExpect(status().isOk())
                                        .andExpect(jsonPath("$.message").exists());

                        verify(authService, times(1)).verify2FASetup(any(HttpServletRequest.class), anyMap());
                }

                @Test
                @DisplayName("Should return 401 UNAUTHORIZED when invalid code")
                void verify2FASetup_FailureUnauthorized() throws Exception {
                        Map<String, String> payload = new HashMap<>();
                        payload.put("code", "111");

                        when(authService.verify2FASetup(any(HttpServletRequest.class), anyMap()))
                                        .thenThrow(new AuthenticationException("Invalid verification code."));

                        mockMvc.perform(post("/api/2fa/setup/verify")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(Objects.requireNonNull(objectMapper.writeValueAsString(payload))))
                                        .andExpect(status().isUnauthorized())
                                        .andExpect(jsonPath("$.error").exists());

                        verify(authService, times(1)).verify2FASetup(any(HttpServletRequest.class), anyMap());
                }

                @Test
                @DisplayName("Should return 400 BAD REQUEST when missing code")
                void verify2FASetup_FailureMissingCode() throws Exception {
                        Map<String, String> payload = new HashMap<>();
                        payload.put("code", null);

                        when(authService.verify2FASetup(any(HttpServletRequest.class), anyMap()))
                                        .thenThrow(new IllegalArgumentException("Verification code is missing."));

                        mockMvc.perform(post("/api/2fa/setup/verify")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(Objects.requireNonNull(objectMapper.writeValueAsString(payload))))
                                        .andExpect(status().isBadRequest())
                                        .andExpect(jsonPath("$.error").exists());

                        verify(authService, times(1)).verify2FASetup(any(HttpServletRequest.class), anyMap());
                }
        }

        // ========== 2FA Login tests ==========

        @Nested
        @DisplayName("2FA Login tests")
        class twoFactorLoginVerificationTests {

                @Test
                @DisplayName("Should successfully login with a valid code")
                void login2FA_Success() throws Exception {
                        Map<String, String> payload = new HashMap<>();
                        payload.put("code", "123456");

                        doNothing().when(authService).verify2FAAndCompleteLogin(any(HttpServletRequest.class), anyMap(),
                                        any(HttpServletResponse.class));

                        mockMvc.perform(post("/api/2fa/login/verify")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(Objects.requireNonNull(objectMapper.writeValueAsString(payload))))
                                        .andExpect(status().isOk())
                                        .andExpect(jsonPath("$.message").exists());

                        verify(authService, times(1)).verify2FAAndCompleteLogin(any(HttpServletRequest.class), anyMap(),
                                        any(HttpServletResponse.class));
                }

                @Test
                @DisplayName("Should return 401 UNAUTHORIZED when invalid code")
                void login2FA_FailureUnauthorized() throws Exception {
                        Map<String, String> payload = new HashMap<>();
                        payload.put("code", "123456");

                        doThrow(new AuthenticationException("Invalid 2FA code.")).when(authService)
                                        .verify2FAAndCompleteLogin(
                                                        any(HttpServletRequest.class), anyMap(),
                                                        any(HttpServletResponse.class));

                        mockMvc.perform(post("/api/2fa/login/verify")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(Objects.requireNonNull(objectMapper.writeValueAsString(payload))))
                                        .andExpect(status().isUnauthorized())
                                        .andExpect(jsonPath("$.error").exists());

                        verify(authService, times(1)).verify2FAAndCompleteLogin(any(HttpServletRequest.class), anyMap(),
                                        any(HttpServletResponse.class));
                }

                @Test
                @DisplayName("Should return 401 UNAUTHORIZED when invalid code")
                void login2FA_FailureInvalidToken() throws Exception {
                        Map<String, String> payload = new HashMap<>();
                        payload.put("code", "123456");

                        doThrow(new InvalidTokenException("Invalid 2FA code.")).when(authService)
                                        .verify2FAAndCompleteLogin(
                                                        any(HttpServletRequest.class), anyMap(),
                                                        any(HttpServletResponse.class));

                        mockMvc.perform(post("/api/2fa/login/verify")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(Objects.requireNonNull(objectMapper.writeValueAsString(payload))))
                                        .andExpect(status().isUnauthorized())
                                        .andExpect(jsonPath("$.error").exists());

                        verify(authService, times(1)).verify2FAAndCompleteLogin(any(HttpServletRequest.class), anyMap(),
                                        any(HttpServletResponse.class));
                }

                @Test
                @DisplayName("Should return 400 BAD REQUEST when user does not exist")
                void login2FA_FailureNotFound() throws Exception {
                        Map<String, String> payload = new HashMap<>();
                        payload.put("code", "123456");

                        doThrow(new IllegalArgumentException("User not found.")).when(authService)
                                        .verify2FAAndCompleteLogin(
                                                        any(HttpServletRequest.class), anyMap(),
                                                        any(HttpServletResponse.class));

                        mockMvc.perform(post("/api/2fa/login/verify")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(Objects.requireNonNull(objectMapper.writeValueAsString(payload))))
                                        .andExpect(status().isBadRequest())
                                        .andExpect(jsonPath("$.error").exists());

                        verify(authService, times(1)).verify2FAAndCompleteLogin(any(HttpServletRequest.class), anyMap(),
                                        any(HttpServletResponse.class));
                }

                @Test
                @DisplayName("Should return 401 when backup code already used")
                void login2FA_BackupCodeAlreadyUsed() throws Exception {
                        Map<String, String> payload = new HashMap<>();
                        payload.put("code", "backup-123");

                        doThrow(new AuthenticationException("Backup code already used")).when(authService)
                                        .verify2FAAndCompleteLogin(any(HttpServletRequest.class), anyMap(),
                                                        any(HttpServletResponse.class));

                        mockMvc.perform(post("/api/2fa/login/verify")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(Objects.requireNonNull(objectMapper.writeValueAsString(payload))))
                                        .andExpect(status().isUnauthorized())
                                        .andExpect(jsonPath("$.error").value("Backup code already used"));

                        verify(authService, times(1)).verify2FAAndCompleteLogin(any(HttpServletRequest.class), anyMap(),
                                        any(HttpServletResponse.class));
                }
        }

        // ========== 2FA Disable procedure tests ==========

        @Nested
        @DisplayName("2FA Disabling tests")
        class twoFactorDisableTests {

                @Test
                @DisplayName("Should successfully disable 2FA for the user")
                void disable2FA_Success() throws Exception {
                        Map<String, String> payload = new HashMap<>();
                        payload.put("code", "validCode");

                        doNothing().when(twoFactorService).disable2FAForUser(any(HttpServletRequest.class), anyMap());

                        mockMvc.perform(post("/api/2fa/disable")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(Objects.requireNonNull(objectMapper.writeValueAsString(payload))))
                                        .andExpect(status().isOk())
                                        .andExpect(jsonPath("$.message").exists());

                        verify(twoFactorService, times(1)).disable2FAForUser(any(HttpServletRequest.class), anyMap());
                }

                @Test
                @DisplayName("Should return 401 UNAUTHORIZED when code is invalid")
                void disable2FA_FailureInvalidCode() throws Exception {
                        Map<String, String> payload = new HashMap<>();
                        payload.put("code", "invalidCode");

                        doThrow(new AuthenticationException("null")).when(twoFactorService)
                                        .disable2FAForUser(any(HttpServletRequest.class), anyMap());

                        mockMvc.perform(post("/api/2fa/disable")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(Objects.requireNonNull(objectMapper.writeValueAsString(payload))))
                                        .andExpect(status().isUnauthorized())
                                        .andExpect(jsonPath("$.error").exists());

                        verify(twoFactorService, times(1)).disable2FAForUser(any(HttpServletRequest.class), anyMap());
                }

                @Test
                @DisplayName("Should return 400 BAD REQUEST when code is missing")
                void disable2FA_SuccessCodeMissing() throws Exception {
                        Map<String, String> payload = new HashMap<>();
                        payload.put("code", null);

                        doThrow(new IllegalArgumentException("Verification code is missing or blank."))
                                        .when(twoFactorService)
                                        .disable2FAForUser(any(HttpServletRequest.class), anyMap());

                        mockMvc.perform(post("/api/2fa/disable")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(Objects.requireNonNull(objectMapper.writeValueAsString(payload))))
                                        .andExpect(status().isBadRequest())
                                        .andExpect(jsonPath("$.error").exists());

                        verify(twoFactorService, times(1)).disable2FAForUser(any(HttpServletRequest.class), anyMap());
                }
        }
}
