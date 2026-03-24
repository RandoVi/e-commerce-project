package kood.security.util.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.NonNull;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import kood.security.auth.entity.UserInfo;
import kood.security.util.enums.TwoFactorStatus;

import java.io.IOException;

/**
 * AdminTwoFactorEnforcementFilter - Enforces mandatory 2FA for all admin users
 * 
 * How it works:
 * 1. Intercepts all requests to /api/admin/* endpoints
 * 2. Checks if the authenticated user has the ADMIN role
 * 3. If admin but 2FA NOT enabled (status != ENABLED), rejects with 403
 * 4. Exempts the setup 2FA endpoints so admins can enable it
 * 
 * This is called on every request BEFORE the controller is invoked.
 * 
 * Authentication Flow:
 * - User logs in successfully → gets JWT token
 * - User tries to access /api/admin/dashboard
 * - This filter intercepts and checks their 2FA status
 * - If not enabled → HTTP 403 Forbidden with message
 * - Frontend redirects to 2FA setup page
 */
@Component
public class AdminTwoFactorEnforcementFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) throws ServletException, IOException {

        String requestPath = request.getRequestURI();
        String method = request.getMethod();

        // Only check admin endpoints
        if (!requestPath.startsWith("/api/admin/")) {
            filterChain.doFilter(request, response);
            return;
        }

        // EXEMPT: Allow admin setup endpoints during initial setup
        // /api/admin/setup/status - for checking if setup is required
        // /api/admin/setup/password - for setting permanent password
        // /api/admin/setup/complete - for finalizing setup after 2FA verification
        if (requestPath.startsWith("/api/admin/setup/status") ||
                requestPath.startsWith("/api/admin/setup/password") ||
                requestPath.startsWith("/api/admin/setup/complete")) {
            filterChain.doFilter(request, response);
            return;
        }

        // EXEMPT: Allow Super Admin to demote admins even during initial setup
        // Super Admin needs to manage other admins' status during initial system setup
        // Pattern: POST /api/admin/users/{id}/demote-to-user
        if (method.equals("POST") && requestPath.matches(".*/api/admin/users/\\d+/demote-to-user")) {
            filterChain.doFilter(request, response);
            return;
        }

        // Get currently authenticated user
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        // User must be authenticated (JWT token valid)
        if (authentication == null || !authentication.isAuthenticated()) {
            filterChain.doFilter(request, response);
            return;
        }

        Object principal = authentication.getPrincipal();
        if (!(principal instanceof UserInfo)) {
            filterChain.doFilter(request, response);
            return;
        }

        UserInfo user = (UserInfo) principal;

        // Check if user has ADMIN role
        boolean isAdmin = user.getRoles() != null &&
                user.getRoles().stream()
                        .anyMatch(role -> role.equals("ADMIN") || role.equals("ROLE_ADMIN"));

        // If not admin, allow (other authorization filters will handle this)
        if (!isAdmin) {
            filterChain.doFilter(request, response);
            return;
        }

        // ===== CRITICAL CHECK: Admin must have 2FA enabled =====
        if (user.getTwoFactorStatus() != TwoFactorStatus.ENABLED) {
            // Admin is trying to access admin endpoint but 2FA not enabled
            System.out.println("[AdminTwoFactorEnforcementFilter] REJECTING: Admin tried to access " + requestPath +
                    " but 2FA status is " + user.getTwoFactorStatus() + " (not ENABLED)");
            response.setStatus(HttpServletResponse.SC_FORBIDDEN); // 403
            response.setContentType("application/json");
            response.getWriter().write("{\"error\": \"2FA required for admin access\", \"action\": \"setup_2fa\"}");
            return;
        }

        // All checks passed - continue to controller
        filterChain.doFilter(request, response);
    }

    @Override
    protected boolean shouldNotFilter(@NonNull HttpServletRequest request) throws ServletException {
        // This filter should run on ALL requests (we'll selectively check admin
        // endpoints inside)
        return false;
    }
}
