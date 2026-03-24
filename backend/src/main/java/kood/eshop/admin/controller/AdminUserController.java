package kood.eshop.admin.controller;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import kood.eshop.admin.dto.AdminUserDTO;
import kood.eshop.admin.dto.DemoteRequest;
import kood.eshop.admin.dto.RolesRequest;
import kood.eshop.admin.dto.StatusRequest;
import kood.eshop.common.dto.PaginatedResponse;
import kood.eshop.admin.service.AdminDashboardService;
import kood.security.admin.dto.AdminAuditLogDTO;
import kood.security.admin.dto.PromoteUserRequest;
import kood.security.admin.service.AdminPromotionService;

/**
 * Admin User Management
 * Requires ADMIN role and 2FA
 */
@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

	@Autowired
	private AdminDashboardService adminService;

	@Autowired
	private AdminPromotionService adminPromotionService;

	/**
	 * Get all users with pagination
	 */
	@GetMapping
	public ResponseEntity<PaginatedResponse<AdminUserDTO>> getAllUsers(
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size,
			@RequestParam(required = false) String search) {
		return ResponseEntity.ok(adminService.getAllUsers(page, size, search));
	}

	/**
	 * Get user by ID
	 */
	@GetMapping("/{id}")
	public ResponseEntity<AdminUserDTO> getUser(@PathVariable Long id) {
		return ResponseEntity.ok(adminService.getUserById(id));
	}

	/**
	 * Update user roles
	 */
	@PutMapping("/{id}/roles")
	public ResponseEntity<AdminUserDTO> updateRoles(@PathVariable Long id, @Valid @RequestBody RolesRequest request) {
		return ResponseEntity.ok(adminService.updateUserRoles(id, request.roles));
	}

	/**
	 * Enable/disable user account
	 * Uses @PreAuthorize("isAuthenticated()") to override
	 * class-level @PreAuthorize("hasRole('ADMIN')")
	 * Actual authorization is enforced in the service layer
	 */
	@PutMapping("/{id}/status")
	@PreAuthorize("isAuthenticated()")
	public ResponseEntity<AdminUserDTO> updateStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest request) {
		return ResponseEntity.ok(adminService.updateUserStatus(id, request.enabled));
	}

	/**
	 * Promote a user to admin
	 * Only existing admins can promote users, and they cannot promote themselves
	 * Uses @PreAuthorize("isAuthenticated()") to override
	 * class-level @PreAuthorize("hasRole('ADMIN')")
	 * Actual authorization is enforced in the service layer
	 */
	@PostMapping("/{id}/promote-to-admin")
	@PreAuthorize("isAuthenticated()")
	public ResponseEntity<?> promoteUserToAdmin(
			@PathVariable Long id,
			@Valid @RequestBody PromoteUserRequest request,
			HttpServletRequest httpRequest) {
		request.setUserId(id);
		String ipAddress = getClientIpAddress(httpRequest);
		var promotedUser = adminPromotionService.promoteUserToAdmin(request, ipAddress);
		return ResponseEntity.ok(Map.of(
				"message", "User promoted to admin successfully",
				"userId", promotedUser.getId(),
				"email", promotedUser.getEmail(),
				"adminTier", promotedUser.getAdminTier(),
				"requiresSetup", promotedUser.isRequiresAdminSetup()));
	}

	/**
	 * Demote an admin back to regular user
	 * Only Super Admin can demote, and they cannot demote another Super Admin
	 * Uses @PreAuthorize("isAuthenticated()") to override
	 * class-level @PreAuthorize("hasRole('ADMIN')")
	 * Actual authorization is enforced in the service layer
	 */
	@PostMapping("/{id}/demote-to-user")
	@PreAuthorize("isAuthenticated()")
	public ResponseEntity<?> demoteAdminToUser(
			@PathVariable Long id,
			@Valid @RequestBody DemoteRequest request,
			HttpServletRequest httpRequest) {
		System.out.println("[AdminUserController] demoteAdminToUser - User ID: " + id);
		String ipAddress = getClientIpAddress(httpRequest);
		var demotedUser = adminPromotionService.demoteAdminToUser(id, request.reason, ipAddress);
		return ResponseEntity.ok(Map.of(
				"message", "User demoted to regular user successfully",
				"userId", demotedUser.getId(),
				"email", demotedUser.getEmail(),
				"adminTier", demotedUser.getAdminTier()));
	}

	/**
	 * Get audit logs for a specific user
	 */
	@GetMapping("/{id}/audit-logs")
	public ResponseEntity<List<AdminAuditLogDTO>> getUserAuditLogs(@PathVariable Long id) {
		List<AdminAuditLogDTO> logs = adminPromotionService.getUserAuditLogs(id);
		return ResponseEntity.ok(logs);
	}

	/**
	 * Get audit logs performed by a specific admin
	 */
	@GetMapping("/admin/{adminId}/actions")
	public ResponseEntity<List<AdminAuditLogDTO>> getAdminActions(@PathVariable Long adminId) {
		List<AdminAuditLogDTO> logs = adminPromotionService.getAdminAuditLogs(adminId);
		return ResponseEntity.ok(logs);
	}

	/**
	 * Get client IP address from request
	 */
	private String getClientIpAddress(HttpServletRequest request) {
		String xForwardedFor = request.getHeader("X-Forwarded-For");
		if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
			return xForwardedFor.split(",")[0];
		}
		return request.getRemoteAddr();
	}
}
