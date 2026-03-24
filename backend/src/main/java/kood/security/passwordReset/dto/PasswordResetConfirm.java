package kood.security.passwordReset.dto;

public record PasswordResetConfirm(String token, String newPassword) {
}