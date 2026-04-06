package kood.security.ratelimit;

import java.io.IOException;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Uses client IP address as the rate limit key
 * Returns 429 Too Many Requests when limit exceeded
 */
@Component
@Order(1)
@ConditionalOnProperty(name = "rate.limits.legacy-filter.enabled", havingValue = "true", matchIfMissing = false)
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimitService rateLimitService;

    public RateLimitFilter(RateLimitService rateLimitService) {
        this.rateLimitService = rateLimitService;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) throws ServletException, IOException {

        String clientIp = getClientIP(request);
        String path = request.getRequestURI();

        // If rate limiting is globally disabled, bypass entirely (used for heavy load
        // tests)
        if (!rateLimitService.isEnabled()) {
            filterChain.doFilter(request, response);
            return;
        }

        // Bypass rate limiting for local concurrency testing on
        // cart/checkout/confirm/webhook
        if (path.startsWith("/api/cart/") || path.startsWith("/api/orders/checkout")
                || path.startsWith("/api/orders/confirm-payment") || path.startsWith("/api/webhooks/stripe")) {
            filterChain.doFilter(request, response);
            return;
        }

        boolean allowed;
        RateLimitService.RateLimitType type;

        // Apply different rate limits based on endpoint
        if (path.contains("/api/auth/login")) {
            allowed = rateLimitService.isLoginAllowed(clientIp);
            type = RateLimitService.RateLimitType.LOGIN;
        } else if (path.equals("/api/password-reset/request")) {
            allowed = rateLimitService.isPasswordResetAllowed(clientIp);
            type = RateLimitService.RateLimitType.PASSWORD_RESET;
        } else if (path.contains("/api/checkout")) {
            allowed = rateLimitService.isCheckoutAllowed(clientIp);
            type = RateLimitService.RateLimitType.CHECKOUT;
        } else if (path.startsWith("/api/")) {
            allowed = rateLimitService.isAllowed(clientIp);
            type = RateLimitService.RateLimitType.GENERAL;
        } else {
            // Non-API requests pass through
            filterChain.doFilter(request, response);
            return;
        }

        if (allowed) {
            // Add rate limit headers
            long remaining = rateLimitService.getRemainingTokens(clientIp, type);
            response.setHeader("X-RateLimit-Remaining", String.valueOf(remaining));
            response.setHeader("X-RateLimit-Type", type.name());

            filterChain.doFilter(request, response);
        } else {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType("application/json");
            response.getWriter().write("""
                    {
                        "error": "Too Many Requests",
                        "message": "Rate limit exceeded. Please try again later.",
                        "status": 429
                    }
                    """);
        }
    }

    /**
     * Extract client IP, handling proxies
     */
    private String getClientIP(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }

        String xRealIP = request.getHeader("X-Real-IP");
        if (xRealIP != null && !xRealIP.isEmpty()) {
            return xRealIP;
        }

        return request.getRemoteAddr();
    }
}
