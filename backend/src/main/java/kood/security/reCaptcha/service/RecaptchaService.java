package kood.security.reCaptcha.service;

import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import kood.security.auth.dto.ReCaptchaResponse;

@Service
public class RecaptchaService {

    private final String v3Secret;
    private final String v2Secret;
    private final RestTemplate restTemplate;

    public RecaptchaService(
            @Value("${recaptcha.v3.secret}") String v3Secret,
            @Value("${recaptcha.v2.secret}") String v2Secret,
            RestTemplate restTemplate) {
        if (v3Secret == null || v3Secret.isBlank()) {
            throw new IllegalArgumentException("reCAPTCHA v3 secret must not be null or blank");
        }
        // v2Secret can be null or blank if v2 is not used
        this.v3Secret = v3Secret;
        this.v2Secret = v2Secret;
        this.restTemplate = restTemplate;
    }

    private final String GOOGLE_VERIFY_URL = "https://www.google.com/recaptcha/api/siteverify";

    public ReCaptchaResponse verify(String token, String version) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("reCAPTCHA token must not be null or blank");
        }
        
        if (version == null || "v3".equalsIgnoreCase(version)) {
            version = "v3";
        } else if ("v2".equalsIgnoreCase(version)) {
            version = "v2";
        } else {
            throw new IllegalArgumentException("Invalid reCAPTCHA version: " + version);
        }
        
        String secret;
        if ("v3".equals(version)) {
            secret = v3Secret;
        } else if ("v2".equals(version)) {
            if (v2Secret == null || v2Secret.isBlank()) {
                throw new RuntimeException("reCAPTCHA v2 secret not configured but v2 was requested");
            }
            secret = v2Secret;
        } else {
            throw new IllegalArgumentException("Invalid reCAPTCHA version: " + version);
        }

        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("secret", secret);
        body.add("response", token);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(body, headers);

        ResponseEntity<ReCaptchaResponse> response = restTemplate.exchange(
                GOOGLE_VERIFY_URL,
                Objects.requireNonNull(HttpMethod.POST),
                entity,
                ReCaptchaResponse.class);

        ReCaptchaResponse captchaResponse = response.getBody();
        if (captchaResponse == null) {
            throw new RuntimeException("Failed to verify reCAPTCHA: No response from Google");
        }
        return captchaResponse;
    }
}
