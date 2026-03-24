package kood.security.twoFactorAuth.dto;

import java.util.List;

public class TwoFactorSetupResponse {
    private final String qrCodeUri;
    private final String secret;
    private final List<String> backupCodes;

    public TwoFactorSetupResponse(String qrCodeUri, String secret, List<String> backupCodes) {
        this.qrCodeUri = qrCodeUri;
        this.secret = secret;
        this.backupCodes = backupCodes;
    }

    // Getters
    public String getQrCodeUri() {
        return qrCodeUri;
    }

    public String getSecret() {
        return secret;
    }

    public List<String> getBackupCodes() {
        return backupCodes;
    }
}