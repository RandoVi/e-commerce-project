package kood.security.reCaptcha.dto;

public record RecaptchaRequest(
                String token,
                String version,
                String message) {
}
