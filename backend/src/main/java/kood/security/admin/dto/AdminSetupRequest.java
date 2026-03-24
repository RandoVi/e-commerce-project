package kood.security.admin.dto;

/**
 * Request DTO for setting up admin password and 2FA
 */
public class AdminSetupRequest {
    private String newPassword;
    private String confirmPassword;

    public AdminSetupRequest() {
    }

    public AdminSetupRequest(String newPassword, String confirmPassword) {
        this.newPassword = newPassword;
        this.confirmPassword = confirmPassword;
    }

    public String getNewPassword() {
        return newPassword;
    }

    public void setNewPassword(String newPassword) {
        this.newPassword = newPassword;
    }

    public String getConfirmPassword() {
        return confirmPassword;
    }

    public void setConfirmPassword(String confirmPassword) {
        this.confirmPassword = confirmPassword;
    }
}
