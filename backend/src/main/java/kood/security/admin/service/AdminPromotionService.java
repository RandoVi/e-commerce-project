package kood.security.admin.service;

import kood.security.admin.dto.AdminAuditLogDTO;
import kood.security.admin.dto.PromoteUserRequest;
import kood.security.admin.entity.AdminAuditLog;
import kood.security.admin.repository.AdminAuditLogRepository;
import kood.config.EncryptedFieldHelper;
import kood.security.auth.entity.UserInfo;
import kood.security.auth.repository.UserRepository;
import kood.security.exceptions.UnauthorizedException;
import kood.security.util.enums.AdminTier;
import kood.security.util.enums.TwoFactorStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Service for managing admin promotions and audit logging
 */
@Service
@Transactional
public class AdminPromotionService {

    private final UserRepository userRepository;
    private final AdminAuditLogRepository auditLogRepository;
    private final EncryptedFieldHelper encryptedFieldHelper;

    public AdminPromotionService(UserRepository userRepository, AdminAuditLogRepository auditLogRepository,
            EncryptedFieldHelper encryptedFieldHelper) {
        this.userRepository = userRepository;
        this.auditLogRepository = auditLogRepository;
        this.encryptedFieldHelper = encryptedFieldHelper;
    }

    /**
     * Promote a user to admin
     * Only admins can promote users, and they cannot promote themselves
     * User must have 2FA enabled to be promoted
     */
    public UserInfo promoteUserToAdmin(PromoteUserRequest request, String ipAddress) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String authenticatedEmail = auth.getName();

        // Check if promoter is authenticated
        if (authenticatedEmail == null || authenticatedEmail.isEmpty()) {
            throw new UnauthorizedException("Not authenticated");
        }

        // Get the promoter
        UserInfo promoter = encryptedFieldHelper.findUserByEmail(authenticatedEmail, userRepository)
                .orElseThrow(() -> new UnauthorizedException("Promoter not found"));

        // Check if promoter has admin privileges
        if (!promoter.canPromoteToAdmin()) {
            throw new UnauthorizedException("You don't have permission to promote users to admin");
        }

        // Get the target user
        UserInfo targetUser = userRepository.findById(Objects.requireNonNull(request.getUserId()))
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        // Prevent self-promotion
        if (promoter.getId().equals(targetUser.getId())) {
            throw new IllegalArgumentException("You cannot promote yourself to admin");
        }

        // Prevent promoting someone who is already admin
        if (targetUser.isAdmin()) {
            throw new IllegalArgumentException("User is already an admin");
        }

        // CRITICAL: Check if target user has 2FA enabled
        if (targetUser.getTwoFactorStatus() != TwoFactorStatus.ENABLED) {
            throw new IllegalArgumentException("User must have 2FA enabled to be promoted to admin. Current status: " +
                    (targetUser.getTwoFactorStatus() != null ? targetUser.getTwoFactorStatus() : "DISABLED"));
        }

        // Set admin tier and setup requirements
        targetUser.setAdminTier(AdminTier.ADMIN);
        // For regular admin promotions, user will use their original password + 2FA (no
        // setup required)
        targetUser.setRequiresAdminSetup(false);
        // Do NOT generate temporary password for regular promoted users
        // They will use their original password with 2FA authentication
        targetUser.setTempPassword(null);
        targetUser.setTempPasswordExpiresAt(null);
        targetUser.setPromotedAt(LocalDateTime.now());
        targetUser.setPromotedByUserId(promoter.getId());

        // Add ADMIN role if not already present
        if (targetUser.getRoles() == null || !targetUser.getRoles().contains("ADMIN")) {
            List<String> roles = targetUser.getRoles();
            if (roles == null) {
                roles = List.of("ADMIN", "USER");
            } else {
                roles = roles.stream()
                        .filter(r -> !r.equals("USER"))
                        .collect(Collectors.toList());
                roles.add("ADMIN");
                roles.add("USER");
            }
            targetUser.setRoles(roles);
        }

        UserInfo savedUser = userRepository.save(targetUser);

        // Create audit log
        AdminAuditLog auditLog = new AdminAuditLog(
                promoter.getId(),
                promoter.getEmail(),
                targetUser.getId(),
                targetUser.getEmail(),
                AdminAuditLog.AdminAuditAction.PROMOTED_TO_ADMIN,
                "Reason: " + (request.getReason() != null ? request.getReason() : "No reason provided"),
                ipAddress);
        auditLogRepository.save(auditLog);

        return savedUser;
    }

    /**
     * Get audit logs for a specific user (promotions, demotions, etc.)
     */
    public List<AdminAuditLogDTO> getUserAuditLogs(Long userId) {
        return auditLogRepository.findByTargetUserId(userId).stream()
                .map(log -> new AdminAuditLogDTO(
                        log.getId(),
                        log.getPerformedByUserId(),
                        log.getPerformedByEmail(),
                        log.getTargetUserId(),
                        log.getTargetUserEmail(),
                        log.getAction().getDisplayName(),
                        log.getDetails(),
                        log.getTimestamp(),
                        log.getIpAddress()))
                .collect(Collectors.toList());
    }

    /**
     * Get audit logs performed by a specific admin
     */
    public List<AdminAuditLogDTO> getAdminAuditLogs(Long adminId) {
        return auditLogRepository.findByPerformedByUserId(adminId).stream()
                .map(log -> new AdminAuditLogDTO(
                        log.getId(),
                        log.getPerformedByUserId(),
                        log.getPerformedByEmail(),
                        log.getTargetUserId(),
                        log.getTargetUserEmail(),
                        log.getAction().getDisplayName(),
                        log.getDetails(),
                        log.getTimestamp(),
                        log.getIpAddress()))
                .collect(Collectors.toList());
    }

    /**
     * Log admin 2FA setup completion
     */
    public void logAdminTwoFactorSetup(UserInfo admin, String ipAddress) {
        UserInfo currentAdmin = encryptedFieldHelper
                .findUserByEmail(SecurityContextHolder.getContext().getAuthentication().getName(), userRepository)
                .orElse(admin);

        AdminAuditLog auditLog = new AdminAuditLog(
                currentAdmin.getId(),
                currentAdmin.getEmail(),
                admin.getId(),
                admin.getEmail(),
                AdminAuditLog.AdminAuditAction.ADMIN_2FA_SETUP,
                "Completed 2FA setup for admin account",
                "Internal");
        auditLogRepository.save(auditLog);
    }

    /**
     * Demote an admin back to regular user
     * Only Super Admin can demote, and they cannot demote another Super Admin
     */
    public UserInfo demoteAdminToUser(Long targetUserId, String reason, String ipAddress) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String authenticatedEmail = auth.getName();

        System.out.println(
                "[AdminPromotionService] demoteAdminToUser - Email: " + authenticatedEmail + ", Auth: " + auth);

        // Check if demoter is authenticated
        if (authenticatedEmail == null || authenticatedEmail.isEmpty()) {
            throw new UnauthorizedException("Not authenticated");
        }

        // Get the demoter
        UserInfo demoter = encryptedFieldHelper.findUserByEmail(authenticatedEmail, userRepository)
                .orElseThrow(() -> new UnauthorizedException("Demoter not found"));

        System.out.println("[AdminPromotionService] demoteAdminToUser - Demoter: " + demoter.getEmail() +
                ", isSuperAdmin: " + demoter.isSuperAdmin() + ", roles: " + demoter.getRoles());

        // Check if demoter is Super Admin
        if (!demoter.isSuperAdmin()) {
            System.out.println("[AdminPromotionService] demoteAdminToUser - DENIED: User is not Super Admin");
            throw new UnauthorizedException("Only Super Admin can demote users");
        }

        // Get the target user
        UserInfo targetUser = userRepository.findById(Objects.requireNonNull(targetUserId))
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        // Prevent demoting Super Admin
        if (targetUser.isSuperAdmin()) {
            throw new IllegalArgumentException("Cannot demote a Super Admin");
        }

        // Prevent demoting self
        if (demoter.getId().equals(targetUser.getId())) {
            throw new IllegalArgumentException("You cannot demote yourself");
        }

        // Check if user is actually an admin
        if (!targetUser.isAdmin()) {
            throw new IllegalArgumentException("User is not an admin");
        }

        // Set admin tier back to USER
        targetUser.setAdminTier(AdminTier.USER);
        targetUser.setRequiresAdminSetup(false);
        targetUser.setPromotedAt(null);
        targetUser.setPromotedByUserId(null);

        // Remove ADMIN role, keep only USER role
        List<String> roles = targetUser.getRoles();
        if (roles != null) {
            roles = roles.stream()
                    .filter(r -> !r.equals("ADMIN"))
                    .collect(Collectors.toList());
            if (roles.isEmpty() || !roles.contains("USER")) {
                roles.add("USER");
            }
            targetUser.setRoles(roles);
        } else {
            targetUser.setRoles(List.of("USER"));
        }

        UserInfo savedUser = userRepository.save(targetUser);

        // Create audit log
        AdminAuditLog auditLog = new AdminAuditLog(
                demoter.getId(),
                demoter.getEmail(),
                targetUser.getId(),
                targetUser.getEmail(),
                AdminAuditLog.AdminAuditAction.DEMOTED_FROM_ADMIN,
                "Reason: " + (reason != null && !reason.isEmpty() ? reason : "No reason provided"),
                ipAddress);
        auditLogRepository.save(auditLog);

        return savedUser;
    }

    /**
     * Check if super admin exists in the system
     */
    public boolean superAdminExists() {
        return userRepository.findAll().stream()
                .anyMatch(user -> user.isSuperAdmin());
    }

    /**
     * Validate if a temporary password is still valid
     */
    public boolean isTempPasswordValid(UserInfo user) {
        return user.getTempPassword() != null &&
                user.getTempPasswordExpiresAt() != null &&
                LocalDateTime.now().isBefore(user.getTempPasswordExpiresAt());
    }

    /**
     * Invalidate temporary password
     */
    public void invalidateTempPassword(UserInfo user) {
        user.setTempPassword(null);
        user.setTempPasswordExpiresAt(null);
        user.setRequiresAdminSetup(false);
        userRepository.save(user);
    }
}
