package kood.security.passwordReset.controller;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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

import kood.security.exceptions.AuthenticationException;
import kood.security.passwordReset.dto.PasswordResetConfirm;
import kood.security.passwordReset.dto.PasswordResetRequest;
import kood.security.passwordReset.dto.PasswordResetVerification;
import kood.security.passwordReset.service.PasswordResetService;

@SuppressWarnings("null")
@ExtendWith(MockitoExtension.class)
@DisplayName("Email Password Reset Controller Tests")
public class passwordResetControllerTests {
        @Mock
        private PasswordResetService passwordResetService;

        @InjectMocks
        private PasswordResetController passwordResetController;

        private MockMvc mockMvc;
        private ObjectMapper objectMapper;

        @BeforeEach
        void setUp() {
                mockMvc = MockMvcBuilders.standaloneSetup(passwordResetController).build();
                objectMapper = new ObjectMapper();
        }

        @Nested
        @DisplayName("Password Reset tests")
        public class PasswordResetTests {

                // ========== Request Reset Tests ==========

                @Test
                @DisplayName("Should request password reset successfully")
                void requestPasswordReset_Success() throws Exception {
                        String testEmail = "testUser123@mail.com";
                        PasswordResetRequest testRequest = new PasswordResetRequest(testEmail);

                        doNothing().when(passwordResetService).processPasswordResetRequest(testEmail);

                        mockMvc.perform(post("/api/password-reset/request")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(Objects.requireNonNull(objectMapper.writeValueAsString(testRequest))))
                                        .andExpect(status().isOk())
                                        .andExpect(jsonPath("$.message").exists());

                        verify(passwordResetService, times(1)).processPasswordResetRequest(testEmail);
                }

                @Test
                @DisplayName("Should return 400 BAD REQUEST - User not found")
                void requestPasswordReset_FailureNotFound() throws Exception {
                        String testEmail = "testUser123@mail.com";
                        PasswordResetRequest testRequest = new PasswordResetRequest(testEmail);

                        doThrow(new IllegalArgumentException("User not found with email"))
                                        .when(passwordResetService).processPasswordResetRequest(testEmail);

                        mockMvc.perform(post("/api/password-reset/request")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(Objects.requireNonNull(objectMapper.writeValueAsString(testRequest))))
                                        .andExpect(status().isBadRequest())
                                        .andExpect(jsonPath("$.error").exists());

                        verify(passwordResetService, times(1)).processPasswordResetRequest(testEmail);
                }

                @Test
                @DisplayName("Should return 401 UNAUTHORIZED - User account disabled")
                void requestPasswordReset_FailureDisabled() throws Exception {
                        String testEmail = "testUser123@mail.com";
                        PasswordResetRequest testRequest = new PasswordResetRequest(testEmail);

                        doThrow(new AuthenticationException("Account is disabled."))
                                        .when(passwordResetService).processPasswordResetRequest(testEmail);

                        mockMvc.perform(post("/api/password-reset/request")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(Objects.requireNonNull(objectMapper.writeValueAsString(testRequest))))
                                        .andExpect(status().isUnauthorized())
                                        .andExpect(jsonPath("$.error").exists());

                        verify(passwordResetService, times(1)).processPasswordResetRequest(testEmail);
                }

                // ========== Verify Reset Token Tests ==========
                @Test
                @DisplayName("Should successfully verify that Reset token is valid")
                void verifyPasswordResetToken_Success() throws Exception {

                        PasswordResetVerification testVerification = new PasswordResetVerification("validToken");

                        doNothing().when(passwordResetService).verifyResetTokenValidity(testVerification.token());

                        mockMvc.perform(post("/api/password-reset/verify")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(Objects.requireNonNull(
                                                        objectMapper.writeValueAsString(testVerification))))
                                        .andExpect(status().isOk())
                                        .andExpect(jsonPath("$.message").exists());

                        verify(passwordResetService, times(1)).verifyResetTokenValidity(testVerification.token());
                }

                @Test
                @DisplayName("Should return 400 BAD REQUEST - Reset token is missing")
                void verifyPasswordResetToken_FailureMissing() throws Exception {

                        PasswordResetVerification testVerification = new PasswordResetVerification("");

                        doThrow(new IllegalArgumentException("Token is required")).when(passwordResetService)
                                        .verifyResetTokenValidity(testVerification.token());

                        mockMvc.perform(post("/api/password-reset/verify")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(Objects.requireNonNull(
                                                        objectMapper.writeValueAsString(testVerification))))
                                        .andExpect(status().isBadRequest())
                                        .andExpect(jsonPath("$.error").exists());

                        verify(passwordResetService, times(1)).verifyResetTokenValidity(testVerification.token());
                }

                // ========== Confirm Reset Tests ==========

                @Test
                @DisplayName("Should successfully reset the user's password")
                void confirmPasswordReset_Success() throws Exception {
                        PasswordResetConfirm testConfirm = new PasswordResetConfirm("validToken", "validNewPassword");

                        doNothing()
                                        .when(passwordResetService)
                                        .resetPasswordForUser(testConfirm.token(), testConfirm.newPassword());

                        mockMvc.perform(post("/api/password-reset/confirm")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(Objects.requireNonNull(objectMapper.writeValueAsString(testConfirm))))
                                        .andExpect(status().isOk())
                                        .andExpect(jsonPath("$.message").exists());

                        verify(passwordResetService, times(1)).resetPasswordForUser(testConfirm.token(),
                                        testConfirm.newPassword());
                }

                @Test
                @DisplayName("Should return 400 BAD REQUEST when reset token is missing")
                void confirmPasswordReset_FailureTokenNotFound() throws Exception {
                        PasswordResetConfirm testConfirm = new PasswordResetConfirm(null, "validNewPassword");

                        doThrow(new IllegalArgumentException("Reset token not found."))
                                        .when(passwordResetService)
                                        .resetPasswordForUser(testConfirm.token(), testConfirm.newPassword());

                        mockMvc.perform(post("/api/password-reset/confirm")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(Objects.requireNonNull(objectMapper.writeValueAsString(testConfirm))))
                                        .andExpect(status().isBadRequest())
                                        .andExpect(jsonPath("$.error").exists());

                        verify(passwordResetService, times(1)).resetPasswordForUser(testConfirm.token(),
                                        testConfirm.newPassword());
                }
        }
}
