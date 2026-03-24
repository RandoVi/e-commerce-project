package kood.security.admin.entity;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * Audit log for admin actions, particularly promotions and demotions
 */
@Entity
@Table(name = "admin_audit_logs")
public class AdminAuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long performedByUserId;

    @Column(nullable = false)
    private String performedByEmail;

    @Column(nullable = false)
    private Long targetUserId;

    @Column(nullable = false)
    private String targetUserEmail;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private AdminAuditAction action;

    @Column(length = 500)
    private String details;

    @Column(nullable = false, updatable = false)
    private Instant timestamp = Instant.now();

    @Column(nullable = false)
    private String ipAddress;

    // Constructors
    public AdminAuditLog() {
    }

    public AdminAuditLog(Long performedByUserId, String performedByEmail, Long targetUserId,
            String targetUserEmail, AdminAuditAction action, String details, String ipAddress) {
        this.performedByUserId = performedByUserId;
        this.performedByEmail = performedByEmail;
        this.targetUserId = targetUserId;
        this.targetUserEmail = targetUserEmail;
        this.action = action;
        this.details = details;
        this.ipAddress = ipAddress;
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getPerformedByUserId() {
        return performedByUserId;
    }

    public void setPerformedByUserId(Long performedByUserId) {
        this.performedByUserId = performedByUserId;
    }

    public String getPerformedByEmail() {
        return performedByEmail;
    }

    public void setPerformedByEmail(String performedByEmail) {
        this.performedByEmail = performedByEmail;
    }

    public Long getTargetUserId() {
        return targetUserId;
    }

    public void setTargetUserId(Long targetUserId) {
        this.targetUserId = targetUserId;
    }

    public String getTargetUserEmail() {
        return targetUserEmail;
    }

    public void setTargetUserEmail(String targetUserEmail) {
        this.targetUserEmail = targetUserEmail;
    }

    public AdminAuditAction getAction() {
        return action;
    }

    public void setAction(AdminAuditAction action) {
        this.action = action;
    }

    public String getDetails() {
        return details;
    }

    public void setDetails(String details) {
        this.details = details;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }

    /**
     * Audit action types
     */
    public enum AdminAuditAction {
        PROMOTED_TO_ADMIN("Promoted to Admin"),
        DEMOTED_FROM_ADMIN("Demoted from Admin"),
        ADMIN_PASSWORD_RESET("Admin password reset"),
        ADMIN_2FA_SETUP("Admin 2FA setup"),
        ADMIN_DELETED("Admin account deleted");

        private final String displayName;

        AdminAuditAction(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }
}
