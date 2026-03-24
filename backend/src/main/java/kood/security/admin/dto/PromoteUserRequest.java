package kood.security.admin.dto;

/**
 * Request DTO for promoting a user to admin
 */
public class PromoteUserRequest {
    private Long userId;
    private String reason;

    public PromoteUserRequest() {
    }

    public PromoteUserRequest(Long userId, String reason) {
        this.userId = userId;
        this.reason = reason;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
