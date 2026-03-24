package kood.security.auth.dto;

import java.util.List;

public class SessionVerificationDTO {
    private String email;
    private TokenStatus tokenStatus;
    private String message;
    private List<String> roles;

    public SessionVerificationDTO() {
    }

    public SessionVerificationDTO(String email, TokenStatus tokenStatus, String message, List<String> roles) {
        this.email = email;
        this.tokenStatus = tokenStatus;
        this.message = message;
        this.roles = roles;
    }

    public static SessionVerificationDTO valid(String email, List<String> roles) {
        return new SessionVerificationDTO(
                email,
                TokenStatus.IS_VALID,
                "User is verified",
                roles);
    }

    public static SessionVerificationDTO notValid(String email, String reason) {
        return new SessionVerificationDTO(
                email,
                TokenStatus.IS_NOT_VALID,
                reason,
                null);
    }

    public static SessionVerificationDTO needsRefresh(String email, String reason) {
        return new SessionVerificationDTO(
                email,
                TokenStatus.NEEDS_REFRESH,
                reason,
                null);
    }

    public List<String> getRoles() {
        return roles;
    }

    public void setRoles(List<String> roles) {
        this.roles = roles;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public TokenStatus getStatus() {
        return tokenStatus;
    }

    public void setStatus(TokenStatus status) {
        this.tokenStatus = status;
    }

    public TokenStatus getTokenStatus() {
        return tokenStatus;
    }

    public void setTokenStatus(TokenStatus tokenStatus) {
        this.tokenStatus = tokenStatus;
    }

    public boolean isValid() {
        return tokenStatus == TokenStatus.IS_VALID;
    }

    @Override
    public String toString() {
        return "SessionVerificationDTO{" +
                ", email='" + email + '\'' +
                ", tokenStatus=" + tokenStatus +
                ", message=" + message +
                ", roles=" + roles +
                '}';
    }
}
