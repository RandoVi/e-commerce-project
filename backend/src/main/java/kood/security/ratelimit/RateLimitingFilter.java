package kood.security.ratelimit;

import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import kood.security.util.enums.UserTier;

import org.springframework.lang.NonNull;

import java.io.IOException;

/**
 * Rate Limiting HTTP Filter
 * 
 * Applied to all API requests to enforce per-user rate limits
 * Extracts user ID from JWT token and IP address from request
 * Returns 429 (Too Many Requests) when limit exceeded
 */
@Component
public class RateLimitingFilter extends OncePerRequestFilter {

    private static final Logger logger = LoggerFactory.getLogger(RateLimitingFilter.class);
    private static final String X_RATE_LIMIT_LIMIT = "X-RateLimit-Limit";
    private static final String X_RATE_LIMIT_REMAINING = "X-RateLimit-Remaining";
    private static final String X_RATE_LIMIT_WINDOW = "X-RateLimit-Window";

    private final RateLimitingService rateLimitingService;

    public RateLimitingFilter(RateLimitingService rateLimitingService) {
        this.rateLimitingService = rateLimitingService;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) throws ServletException, IOException {

        if (!rateLimitingService.isEnabled()) {
            filterChain.doFilter(request, response);
            return;
        }

        // Skip rate limiting for static resources and health checks
        String path = request.getRequestURI();
        if (shouldSkipRateLimit(path)) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            String userId = extractUserId();
            String ipAddress = getClientIpAddress(request);
            UserTier userTier = determineUserTier();

            logger.debug("Rate limit check - userId: {}, ip: {}, tier: {}", userId, ipAddress, userTier);

            if (!rateLimitingService.allowRequest(userId, ipAddress, userTier)) {
                logger.warn("Rate limit exceeded for user: {}, IP: {}", userId, ipAddress);
                response.setStatus(429); // Too Many Requests
                response.setHeader(X_RATE_LIMIT_LIMIT, String.valueOf(getLimit(userTier)));
                response.setHeader(X_RATE_LIMIT_REMAINING, "0");
                response.setHeader(X_RATE_LIMIT_WINDOW, String.valueOf(rateLimitingService.getRateLimitWindow()));
                response.setContentType("application/json");
                response.getWriter().write("{\"error\": \"Rate limit exceeded. Please try again later.\"}");
                return;
            }

            // Add rate limit headers to response
            int remaining = rateLimitingService.getRemainingTokens(userId, ipAddress);
            response.setHeader(X_RATE_LIMIT_LIMIT, String.valueOf(getLimit(userTier)));
            response.setHeader(X_RATE_LIMIT_REMAINING, String.valueOf(Math.max(0, remaining)));
            response.setHeader(X_RATE_LIMIT_WINDOW, String.valueOf(rateLimitingService.getRateLimitWindow()));

            filterChain.doFilter(request, response);

        } catch (Exception e) {
            logger.error("Error in rate limiting filter", e);
            // Don't block request if there's an error - log and continue
            filterChain.doFilter(request, response);
        }
    }

    /**
     * Extract user ID from JWT token in Security Context
     */
    private String extractUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !auth.getPrincipal().equals("anonymousUser")) {
            return auth.getName(); // Returns email/username from JWT
        }
        return null;
    }

    /**
     * Determine user tier from Security Context
     */
    private UserTier determineUserTier() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getPrincipal().equals("anonymousUser")) {
            return UserTier.ANONYMOUS;
        }

        // Check if user has admin role
        boolean isAdmin = auth.getAuthorities().stream()
                .anyMatch(g -> g.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) {
            return UserTier.ADMIN;
        }

        return UserTier.STANDARD;
    }

    /**
     * Get rate limit for a tier (for header purposes)
     */
    private int getLimit(UserTier tier) {
        return switch (tier) {
            case ADMIN -> 100000;
            case STANDARD -> 200;
            case ANONYMOUS -> 50;
        };
    }

    /**
     * Extract client IP address from request
     * Handles X-Forwarded-For header for proxied requests
     */
    private String getClientIpAddress(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isEmpty()) {
            return forwardedFor.split(",")[0].trim();
        }

        String xRealIp = request.getHeader("X-Real-IP");
        if (xRealIp != null && !xRealIp.isEmpty()) {
            return xRealIp;
        }

        return request.getRemoteAddr();
    }

    /**
     * Determine if request should skip rate limiting
     */
    private boolean shouldSkipRateLimit(String path) {
        // Skip static resources
        if (path.startsWith("/static/") || path.startsWith("/public/")) {
            return true;
        }

        // Skip health checks
        if (path.equals("/actuator/health") || path.equals("/health")) {
            return true;
        }

        // Skip auth endpoints
        if (path.startsWith("/api/auth/") || path.startsWith("/api/oauth/")) {
            return true;
        }

        // For local concurrency testing, skip rate limiting on cart/checkout/confirm/webhook
        if (path.startsWith("/api/cart/") || path.startsWith("/api/orders/checkout") || path.startsWith("/api/orders/confirm-payment") || path.startsWith("/api/webhooks/stripe")) {
            return true;
        }

        // Skip public endpoints
        if (path.startsWith("/api/recaptcha") || path.startsWith("/api/password-reset/")) {
            return true;
        }

        return false;
    }

    @Override
    protected boolean shouldNotFilter(@NonNull HttpServletRequest request) throws ServletException {
        return shouldSkipRateLimit(request.getRequestURI());
    }
}
