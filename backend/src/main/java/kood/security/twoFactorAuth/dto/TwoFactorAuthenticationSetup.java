package kood.security.twoFactorAuth.dto;

public record TwoFactorAuthenticationSetup(String secret, String tempToken) {
}
