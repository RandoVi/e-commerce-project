package kood.security.util.enums;

public enum TwoFactorStatus {
    DISABLED, // 2FA not set up
    PENDING, // Secret generated, awaiting verification
    ENABLED; // Fully enabled and verified

    public boolean isEnabled() {
        return this == ENABLED;
    }

    public boolean isPending() {
        return this == PENDING;
    }

    public boolean isDisabled() {
        return this == DISABLED;
    }
}