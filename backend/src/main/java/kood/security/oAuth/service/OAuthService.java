package kood.security.oAuth.service;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.BodyInserters;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import kood.security.exceptions.AuthenticationException;
import kood.security.oAuth.dto.OAuthTokenResponse;
import kood.security.oAuth.dto.OAuthUserResponse;

@Service
public class OAuthService {

    @Value("${google.client-id}")
    private String clientId;

    @Value("${google.client-secret}")
    private String clientSecret;

    @Value("${google.redirect-uri}")
    private String redirectUri;

    private final WebClient webClient = WebClient.create();

    public OAuthUserResponse exchangeCodeForGoogleData(String code) {

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("code", code);
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);
        form.add("redirect_uri", redirectUri);
        form.add("grant_type", "authorization_code");

        try {
            OAuthTokenResponse googleTokens = webClient.post()
                    .uri("https://oauth2.googleapis.com/token")
                    .contentType(Objects.requireNonNull(MediaType.APPLICATION_FORM_URLENCODED))
                    .body(BodyInserters.fromFormData(form))
                    .retrieve()
                    .bodyToMono(OAuthTokenResponse.class)
                    .block();

            if (googleTokens == null || googleTokens.getId_token() == null) {
                throw new AuthenticationException("No token received from GOOGLE");
            }

            Map<String, Object> decodedToken = decodeIdToken(googleTokens.getId_token());
            if (decodedToken == null || decodedToken.isEmpty()) {
                throw new AuthenticationException("Failed to decode GOOGLE token: empty payload");
            }
            
            String email = (String) decodedToken.get("email");
            Object emailVerifiedObj = decodedToken.get("email_verified");
            boolean emailVerified = emailVerifiedObj instanceof Boolean ? (Boolean) emailVerifiedObj : false;
            String fullName = (String) decodedToken.get("name");
            String pictureURL = (String) decodedToken.get("picture");
            String providerId = (String) decodedToken.get("sub");

            if (email == null || email.isBlank() || providerId == null || providerId.isBlank()) {
                throw new AuthenticationException("Missing required fields from GOOGLE token");
            }

            return new OAuthUserResponse(email, emailVerified, fullName, pictureURL, "GOOGLE", providerId);

        } catch (Exception e) {
            throw new AuthenticationException("Code exchange failed for GOOGLE");
        }
    }

    public Map<String, Object> decodeIdToken(String idToken) {
        try {
            String[] parts = idToken.split("\\.");
            if (parts.length != 3) {
                throw new IllegalArgumentException("Invalid ID token format");
            }

            String payloadJson = new String(
                    Base64.getUrlDecoder().decode(parts[1]),
                    StandardCharsets.UTF_8);

            ObjectMapper mapper = new ObjectMapper();
            return mapper.readValue(payloadJson, new TypeReference<Map<String, Object>>() {
            });

        } catch (Exception e) {
            throw new RuntimeException("Failed to decode ID token", e);
        }
    }
}
