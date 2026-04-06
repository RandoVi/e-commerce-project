package kood.security.oAuth.controller;

import static kood.security.common.util.TestDataBuilder.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.Objects;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import kood.security.auth.dto.TokenPair;
import kood.security.auth.service.AuthService;
import kood.security.auth.service.JwtService;
import kood.security.exceptions.AuthenticationException;

@ExtendWith(MockitoExtension.class)
@DisplayName("OAuthController Tests")
public class OAuthControllerTests {

    @Mock
    private AuthService authService;

    @Mock
    private JwtService jwtService;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private OAuthController oAuthController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        oAuthController = new OAuthController(authService, jwtService, "client-id", "redirect-uri", redisTemplate);
        mockMvc = MockMvcBuilders.standaloneSetup(oAuthController).build();
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Nested
    @DisplayName("OAuth Login Tests")
    class OAuthLoginTests {

        @Test
        @DisplayName("Should redirect to Google for login")
        void login_ShouldRedirect() throws Exception {
            mockMvc.perform(get("/api/oauth/google/login"))
                    .andExpect(status().isFound()) // 302
                    .andExpect(header().string("Location",
                            Objects.requireNonNull(Matchers.containsString("accounts.google.com/o/oauth2/v2/auth"))));
        }

        @Test
        @DisplayName("Should handle Google callback successfully")
        void callback_Success() throws Exception {
            String code = "valid_code";
            String state = "test_state";
            TokenPair tokens = tokens().build();

            when(authService.loginWithOauth(code)).thenReturn(tokens);
            doNothing().when(jwtService).setTokenCookies(eq(tokens), any());
            when(valueOperations.get("OAUTH_STATE:" + state)).thenReturn(state);
            doNothing().when(redisTemplate).delete("OAUTH_STATE:" + state);

            mockMvc.perform(get("/api/oauth/google/callback")
                    .param("code", code)
                    .param("state", state))
                    .andExpect(status().isFound()) // 302
                    .andExpect(header().string("Location", "https://localhost/shop"));

            verify(authService).loginWithOauth(code);
            verify(jwtService).setTokenCookies(eq(tokens), any());
        }

        @Test
        @DisplayName("Should redirect to login with error on failure")
        void callback_Failure() throws Exception {
            String code = "invalid_code";
            String state = "test_state";

            when(authService.loginWithOauth(code))
                    .thenThrow(new AuthenticationException("Code exchange failed"));
            when(valueOperations.get("OAUTH_STATE:" + state)).thenReturn(state);
            doNothing().when(redisTemplate).delete("OAUTH_STATE:" + state);

            mockMvc.perform(get("/api/oauth/google/callback")
                    .param("code", code)
                    .param("state", state))
                    .andExpect(status().isFound())
                    .andExpect(header().string("Location",
                            Objects.requireNonNull(Matchers.containsString("/login?error="))));

            verify(authService).loginWithOauth(code);
        }

        @Test
        @DisplayName("Should fail when state is invalid")
        void callback_InvalidState() throws Exception {
            String state = "wrong_state";
            when(valueOperations.get("OAUTH_STATE:" + state)).thenReturn(null);
            doNothing().when(redisTemplate).delete("OAUTH_STATE:" + state);

            mockMvc.perform(get("/api/oauth/google/callback")
                    .param("code", "code")
                    .param("state", state))
                    .andExpect(status().isFound())
                    .andExpect(header().string("Location",
                            Objects.requireNonNull(Matchers.containsString("OAuth+state+not+found+or+expired"))));
        }
    }
}
