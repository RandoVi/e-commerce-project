package kood.security.auth.dto;

import java.util.List;

public class LoginResult {
    private final boolean success;
    private final boolean requires2FA;
    private final boolean requiresAdminSetup;
    private final TokenPair tokens;
    private final String tempToken;
    private final List<String> roles;

    private LoginResult(boolean success, boolean requires2FA, boolean requiresAdminSetup, TokenPair tokens,
            String tempToken, List<String> roles) {
        this.success = success;
        this.requires2FA = requires2FA;
        this.requiresAdminSetup = requiresAdminSetup;
        this.tokens = tokens;
        this.tempToken = tempToken;
        this.roles = roles;
    }

    public static LoginResult success(TokenPair tokens, List<String> roles) {
        return new LoginResult(true, false, false, tokens, null, roles);
    }

    public static LoginResult requires2FA(String tempToken) {
        return new LoginResult(false, true, false, null, tempToken, null);
    }

    public static LoginResult requiresAdminSetup(TokenPair tokens, List<String> roles) {
        return new LoginResult(false, false, true, tokens, null, roles);
    }

    public boolean isSuccess() {
        return success;
    }

    public boolean isRequires2FA() {
        return requires2FA;
    }

    public boolean isRequiresAdminSetup() {
        return requiresAdminSetup;
    }

    public TokenPair getTokens() {
        return tokens;
    }

    public String getTempToken() {
        return tempToken;
    }

    public List<String> getRoles() {
        return roles;
    }
}
