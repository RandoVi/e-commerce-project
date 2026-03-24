package kood.security.admin.dto;

/**
 * Response DTO for admin setup - returns 2FA QR code and backup codes
 */
public record AdminSetupResponse(
                String message,
                String qrCode,
                String backupCodesMessage,
                boolean setupRequired) {
}
