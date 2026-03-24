package kood.security.twoFactorAuth.dto;

public record TwoFactorAuthenticationVerification(String code, String tempToken) {
}
