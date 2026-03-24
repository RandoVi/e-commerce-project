package kood.security.common.util;

import java.util.ArrayList;
import java.util.List;

import kood.security.auth.dto.LoginRequest;
import kood.security.auth.dto.LoginResult;
import kood.security.auth.dto.TokenPair;
import kood.security.auth.entity.UserInfo;
import kood.security.util.enums.AuthType;
import kood.security.util.enums.TwoFactorStatus;

/**
 * Builder class for creating test data objects
 */
public class TestDataBuilder {

    public static class UserInfoBuilder {
        private Long id = 1L;
        private String email = "test@example.com";
        private String password = "$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG";
        private AuthType authType = AuthType.PASSWORD;
        private boolean enabled = true;
        private boolean accountNonExpired = true;
        private boolean accountNonLocked = true;
        private boolean credentialsNonExpired = true;
        private boolean emailVerified = true;
        private TwoFactorStatus twoFactorStatus = TwoFactorStatus.DISABLED;
        private String oauthProvider = null;
        private List<String> roles = new ArrayList<>(List.of("USER"));

        public UserInfoBuilder withId(Long id) {
            this.id = id;
            return this;
        }

        public UserInfoBuilder withEmail(String email) {
            this.email = email;
            return this;
        }

        public UserInfoBuilder withPassword(String password) {
            this.password = password;
            return this;
        }

        public UserInfoBuilder withAuthType(AuthType authType) {
            this.authType = authType;
            return this;
        }

        public UserInfoBuilder withOAuthProvider(String provider) {
            this.oauthProvider = provider;
            this.authType = AuthType.OAUTH;
            this.password = null;
            return this;
        }

        public UserInfoBuilder disabled() {
            this.enabled = false;
            return this;
        }

        public UserInfoBuilder locked() {
            this.accountNonLocked = false;
            return this;
        }

        public UserInfoBuilder expired() {
            this.accountNonExpired = false;
            return this;
        }

        public UserInfoBuilder credentialsExpired() {
            this.credentialsNonExpired = false;
            return this;
        }

        public UserInfoBuilder emailNotVerified() {
            this.emailVerified = false;
            return this;
        }

        public UserInfoBuilder with2FA() {
            this.twoFactorStatus = TwoFactorStatus.ENABLED;
            return this;
        }

        public UserInfoBuilder with2FAPending() {
            this.twoFactorStatus = TwoFactorStatus.PENDING;
            return this;
        }

        public UserInfoBuilder withRoles(String... roles) {
            this.roles = new ArrayList<>(List.of(roles));
            return this;
        }

        public UserInfo build() {
            UserInfo user = new UserInfo();
            user.setId(id);
            user.setEmail(email);
            user.setPassword(password);
            user.setAuthType(authType);
            user.setEnabled(enabled);
            user.setAccountNonExpired(accountNonExpired);
            user.setAccountNonLocked(accountNonLocked);
            user.setCredentialsNonExpired(credentialsNonExpired);
            user.setEmailVerified(emailVerified);
            user.setTwoFactorStatus(twoFactorStatus);
            user.setOauthProvider(oauthProvider);
            user.setRoles(roles);
            return user;
        }
    }

    public static class LoginRequestBuilder {
        private String email = "test@example.com";
        private String password = "password123";

        public LoginRequestBuilder withEmail(String email) {
            this.email = email;
            return this;
        }

        public LoginRequestBuilder withPassword(String password) {
            this.password = password;
            return this;
        }

        public LoginRequest build() {
            return new LoginRequest(email, password);
        }
    }

    public static class TokenPairBuilder {
        private String accessToken = "access_token_123";
        private String refreshToken = "refresh_token_456";

        public TokenPairBuilder withAccessToken(String accessToken) {
            this.accessToken = accessToken;
            return this;
        }

        public TokenPairBuilder withRefreshToken(String refreshToken) {
            this.refreshToken = refreshToken;
            return this;
        }

        public TokenPair build() {
            return new TokenPair(accessToken, refreshToken);
        }
    }

    public static class LoginResultBuilder {
        private boolean requires2FA = false;
        private String tempToken = null;
        private TokenPair tokens = null;

        public LoginResultBuilder withSuccess(TokenPair tokens) {
            this.requires2FA = false;
            this.tokens = tokens;
            this.tempToken = null;
            return this;
        }

        public LoginResultBuilder withRequires2FA(String tempToken) {
            this.requires2FA = true;
            this.tempToken = tempToken;
            this.tokens = null;
            return this;
        }

        public LoginResult build() {
            if (requires2FA) {
                return LoginResult.requires2FA(tempToken);
            } else {
                return LoginResult.success(tokens, user().roles);
            }
        }
    }

    // Static factory methods for convenience

    public static UserInfoBuilder user() {
        return new UserInfoBuilder();
    }

    public static LoginRequestBuilder loginRequest() {
        return new LoginRequestBuilder();
    }

    public static TokenPairBuilder tokens() {
        return new TokenPairBuilder();
    }

    public static LoginResultBuilder loginResult() {
        return new LoginResultBuilder();
    }

    public static UserInfo defaultUser() {
        return new UserInfoBuilder().build();
    }

    public static LoginRequest defaultLoginRequest() {
        return new LoginRequestBuilder().build();
    }

    public static TokenPair defaultTokens() {
        return new TokenPairBuilder().build();
    }

    public static LoginResult successfulLogin() {
        return LoginResult.success(defaultTokens(), user().roles);
    }

    public static LoginResult login2FARequired() {
        return LoginResult.requires2FA("temp_token_123");
    }
}
