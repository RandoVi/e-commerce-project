package kood.security.auth.controller;

import static kood.security.common.util.TestDataBuilder.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.Objects;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.fasterxml.jackson.databind.ObjectMapper;

import kood.security.auth.repository.UserRepository;
import kood.security.auth.dto.LoginRequest;
import kood.security.auth.dto.LoginResult;
import kood.security.auth.dto.ReCaptchaResponse;
import kood.security.auth.dto.RegistrationRequest;
import kood.security.auth.dto.TokenPair;
import kood.security.auth.service.AuthService;
import kood.security.auth.service.JwtService;
import kood.security.exceptions.AuthenticationException;
import kood.security.exceptions.InvalidTokenException;
import kood.security.oAuth.service.OAuthService;
import kood.security.passwordReset.service.PasswordResetService;
import kood.security.reCaptcha.service.RecaptchaService;

@SuppressWarnings("null")
@ExtendWith(MockitoExtension.class)
@DisplayName("AuthController Tests")
class AuthControllerTest {

        @Mock
        private AuthService authService;

        @Mock
        private RecaptchaService recaptchaService;

        @Mock
        private OAuthService oAuthService;

        @Mock
        private JwtService jwtService;

        @Mock
        private UserRepository userRepository;

        @Mock
        private PasswordResetService passwordResetService;

        @InjectMocks
        private AuthController authController;

        private MockMvc mockMvc;
        private ObjectMapper objectMapper;

        @BeforeEach
        void setUp() {
                mockMvc = MockMvcBuilders.standaloneSetup(authController).build();
                objectMapper = new ObjectMapper();
        }

        @Test
        @DisplayName("Should successfully register new user")
        void registerUser_Success() throws Exception {
                RegistrationRequest request = new RegistrationRequest("new@example.com", "password", "token", "v3");
                TokenPair tokens = tokens().build();
                lenient().when(recaptchaService.verify(any(), any()))
                                .thenReturn(new ReCaptchaResponse(
                                                true, 0.9, "register", null, "localhost", null));
                lenient().when(authService.registerUser(anyString(), anyString())).thenReturn(tokens);

                mockMvc.perform(post("/api/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(Objects.requireNonNull(objectMapper.writeValueAsString(request))))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.success").value(true))
                                .andExpect(jsonPath("$.message").exists());
                verify(authService).registerUser(anyString(), anyString());
        }

        @Test
        @DisplayName("Should return 400 when user already exists")
        void registerUser_AlreadyExists() throws Exception {
                RegistrationRequest request = new RegistrationRequest("existing@example.com", "password", "token",
                                "v3");
                lenient().when(recaptchaService.verify(any(), any()))
                                .thenReturn(new kood.security.auth.dto.ReCaptchaResponse(
                                                true, 0.9, "register", null, "localhost", null));
                lenient().when(authService.registerUser(anyString(), anyString())).thenThrow(
                                new IllegalArgumentException("User with email existing@example.com already exists"));

                mockMvc.perform(post("/api/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(Objects.requireNonNull(objectMapper.writeValueAsString(request))))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.error").exists());
                verify(authService).registerUser(anyString(), anyString());
        }

        @Test
        @DisplayName("Should return 2FA required response")
        void loginUser_Requires2FA() throws Exception {
                LoginRequest request = new LoginRequest("user-with-2fa@example.com", "password");
                LoginResult result = LoginResult.requires2FA("temp_token_123");

                when(authService.authenticateUser(anyString(), anyString()))
                                .thenReturn(result);
                doNothing().when(jwtService).setTempCookies(eq("temp_token_123"), any());

                mockMvc.perform(post("/api/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(Objects.requireNonNull(objectMapper.writeValueAsString(request))))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.requires2FA").value(true))
                                .andExpect(jsonPath("$.message").exists());

                verify(authService).authenticateUser(anyString(), anyString());
                verify(jwtService).setTempCookies(eq("temp_token_123"), any());
        }

        @Test
        @DisplayName("Should return 401 when credentials are invalid")
        void loginUser_InvalidCredentials() throws Exception {
                LoginRequest request = new LoginRequest("test@example.com", "wrong_password");

                when(authService.authenticateUser(anyString(), anyString()))
                                .thenThrow(new AuthenticationException("Invalid credentials"));

                mockMvc.perform(post("/api/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(Objects.requireNonNull(objectMapper.writeValueAsString(request))))
                                .andExpect(status().isUnauthorized())
                                .andExpect(jsonPath("$.error").value("Invalid credentials"));

                verify(authService).authenticateUser(anyString(), anyString());
        }

        @Test
        @DisplayName("Should return 401 when account is locked")
        void loginUser_AccountLocked() throws Exception {
                LoginRequest request = new LoginRequest("test@example.com", "password");

                when(authService.authenticateUser(anyString(), anyString()))
                                .thenThrow(new AuthenticationException("Account is locked"));

                mockMvc.perform(post("/api/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(Objects.requireNonNull(objectMapper.writeValueAsString(request))))
                                .andExpect(status().isUnauthorized())
                                .andExpect(jsonPath("$.error").value("Account is locked"));
        }

        @Test
        @DisplayName("Should return 401 when account is disabled")
        void loginUser_AccountDisabled() throws Exception {
                LoginRequest request = new LoginRequest("test@example.com", "password");

                when(authService.authenticateUser(anyString(), anyString()))
                                .thenThrow(new AuthenticationException("Account is disabled"));

                mockMvc.perform(post("/api/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(Objects.requireNonNull(objectMapper.writeValueAsString(request))))
                                .andExpect(status().isUnauthorized())
                                .andExpect(jsonPath("$.error").value("Account is disabled"));
        }

        @Test
        @DisplayName("Should successfully logout user")
        void logoutUser_Success() throws Exception {
                when(jwtService.extractTokenFromCookie(any(), eq("access_token")))
                                .thenReturn("access_token_123");
                doNothing().when(authService).logoutUser(anyString());
                doNothing().when(jwtService).clearAllTokenCookies(any());

                mockMvc.perform(post("/api/auth/logout"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.message").value("Logged out successfully"));

                verify(jwtService).clearAllTokenCookies(any());
        }

        @Test
        @DisplayName("Should successfully refresh tokens")
        void refreshToken_Success() throws Exception {
                String refreshToken = "refresh_token_123";
                TokenPair newTokens = tokens()
                                .withAccessToken("new_access_token")
                                .withRefreshToken("new_refresh_token")
                                .build();

                when(jwtService.extractTokenFromCookie(any(), eq("refresh_token")))
                                .thenReturn(refreshToken);
                when(jwtService.refreshAccessToken(refreshToken))
                                .thenReturn(newTokens);
                doNothing().when(jwtService).setTokenCookies(any(), any());

                mockMvc.perform(post("/api/auth/refresh"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.message").exists());

                verify(jwtService).refreshAccessToken(refreshToken);
                verify(jwtService).setTokenCookies(eq(newTokens), any());
        }

        @Test
        @DisplayName("Should return 400 when refresh token is missing")
        void refreshToken_MissingToken() throws Exception {
                when(jwtService.extractTokenFromCookie(any(), eq("refresh_token")))
                                .thenReturn(null);

                mockMvc.perform(post("/api/auth/refresh"))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.error").value("Refresh token is required"));
        }

        @Test
        @DisplayName("Should return 401 when refresh token is invalid")
        void refreshToken_InvalidToken() throws Exception {
                String invalidToken = "invalid_refresh_token";

                when(jwtService.extractTokenFromCookie(any(), eq("refresh_token")))
                                .thenReturn(invalidToken);
                when(jwtService.refreshAccessToken(invalidToken))
                                .thenThrow(new InvalidTokenException("Invalid refresh token"));

                mockMvc.perform(post("/api/auth/refresh"))
                                .andExpect(status().isUnauthorized())
                                .andExpect(jsonPath("$.error").exists());
        }
}
