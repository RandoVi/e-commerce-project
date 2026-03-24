package kood.security.oAuth.service;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("OAuthService Tests")
public class OAuthServiceTests {
    private OAuthService oAuthService;

    @BeforeEach
    void setUp() {
        oAuthService = new OAuthService();
    }

    // ========================================
    // Only Test the JWT Decoding Logic
    // ========================================
    @Nested
    @DisplayName("JWT Decoding Tests")
    class JwtDecodingTests {

        @Test
        @DisplayName("Should decode valid JWT token")
        void decodeValidToken() {
            String token = createMockJwt("test@example.com", "Test User");

            Map<String, Object> result = oAuthService.decodeIdToken(token);

            assertEquals("test@example.com", result.get("email"));
            assertEquals("Test User", result.get("name"));
        }

        @Test
        @DisplayName("Should throw exception for invalid token format")
        void decodeInvalidToken() {
            assertThrows(RuntimeException.class,
                    () -> oAuthService.decodeIdToken("invalid.token"));
        }

        @Test
        @DisplayName("Should throw exception for malformed JWT")
        void decodeMalformedToken() {
            assertThrows(RuntimeException.class,
                    () -> oAuthService.decodeIdToken("header.invalid-base64.signature"));
        }
    }

    private String createMockJwt(String email, String name) {
        String payload = String.format(
                "{\"email\":\"%s\",\"name\":\"%s\",\"email_verified\":true,\"sub\":\"123\"}",
                email, name);
        String encodedPayload = java.util.Base64.getUrlEncoder()
                .encodeToString(payload.getBytes());
        return "header." + encodedPayload + ".signature";
    }
}
