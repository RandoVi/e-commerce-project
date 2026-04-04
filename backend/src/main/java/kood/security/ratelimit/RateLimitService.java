package kood.security.ratelimit;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Rate Limiting Service using Bucket4j
 * 
 * Implements token bucket algorithm for:
 * - API endpoint protection
 * - Login attempt limiting
 * - Password reset limiting
 * - General request throttling
 * 
 * The service can be globally enabled/disabled via the `rate.limits.enabled`
 * property
 * (default true). This allows heavy load tests to temporarily disable rate
 * limiting
 * without changing production configuration files.
 */
@Service
public class RateLimitService {

    // Store buckets per IP/user
    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();

    // Rate limit configurations
    private static final int GENERAL_REQUESTS_PER_MINUTE = 100;
    private static final int LOGIN_ATTEMPTS_PER_MINUTE = 5;
    private static final int PASSWORD_RESET_PER_HOUR = 5;
    private static final int CONTACT_FORM_PER_HOUR = 3;
    private static final int CHECKOUT_PER_MINUTE = 10;
    private static final int API_REQUESTS_PER_SECOND = 20;

    private volatile boolean enabled;

    public RateLimitService(@Value("${rate.limits.enabled:true}") boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isAllowed(String key) {
        if (!enabled)
            return true;
        return resolveBucket(key, RateLimitType.GENERAL).tryConsume(1);
    }

    public boolean isLoginAllowed(String key) {
        if (!enabled)
            return true;
        return resolveBucket("login:" + key, RateLimitType.LOGIN).tryConsume(1);
    }

    public boolean isPasswordResetAllowed(String key) {
        if (!enabled)
            return true;
        return resolveBucket("password-reset:" + key, RateLimitType.PASSWORD_RESET).tryConsume(1);
    }

    public boolean isContactFormAllowed(String key) {
        if (!enabled)
            return true;
        return resolveBucket("contact:" + key, RateLimitType.CONTACT_FORM).tryConsume(1);
    }

    public boolean isCheckoutAllowed(String key) {
        if (!enabled)
            return true;
        return resolveBucket("checkout:" + key, RateLimitType.CHECKOUT).tryConsume(1);
    }

    public boolean isApiRequestAllowed(String key) {
        if (!enabled)
            return true;
        return resolveBucket("api:" + key, RateLimitType.API).tryConsume(1);
    }

    public long getRemainingTokens(String key, RateLimitType type) {
        if (!enabled)
            return Long.MAX_VALUE;
        String fullKey = switch (type) {
            case LOGIN -> "login:" + key;
            case PASSWORD_RESET -> "password-reset:" + key;
            case CHECKOUT -> "checkout:" + key;
            case API -> "api:" + key;
            default -> key;
        };
        return resolveBucket(fullKey, type).getAvailableTokens();
    }

    /**
     * Reset rate limit for a key (e.g., after successful login)
     */
    public void resetLimit(String key, RateLimitType type) {
        String fullKey = switch (type) {
            case LOGIN -> "login:" + key;
            case PASSWORD_RESET -> "password-reset:" + key;
            case CONTACT_FORM -> "contact:" + key;
            case CHECKOUT -> "checkout:" + key;
            case API -> "api:" + key;
            default -> key;
        };
        buckets.remove(fullKey);
    }

    private Bucket resolveBucket(String key, RateLimitType type) {
        return buckets.computeIfAbsent(key, k -> createBucket(type));
    }

    private Bucket createBucket(RateLimitType type) {
        Bandwidth limit = switch (type) {
            case GENERAL -> Bandwidth.classic(
                    GENERAL_REQUESTS_PER_MINUTE,
                    Refill.greedy(GENERAL_REQUESTS_PER_MINUTE, Duration.ofMinutes(1)));
            case LOGIN -> Bandwidth.classic(
                    LOGIN_ATTEMPTS_PER_MINUTE,
                    Refill.intervally(LOGIN_ATTEMPTS_PER_MINUTE, Duration.ofMinutes(1)));
            case PASSWORD_RESET -> Bandwidth.classic(
                    PASSWORD_RESET_PER_HOUR,
                    Refill.greedy(PASSWORD_RESET_PER_HOUR, Duration.ofHours(1)));
            case CONTACT_FORM -> Bandwidth.classic(
                    CONTACT_FORM_PER_HOUR,
                    Refill.greedy(CONTACT_FORM_PER_HOUR, Duration.ofHours(1)));
            case CHECKOUT -> Bandwidth.classic(
                    CHECKOUT_PER_MINUTE,
                    Refill.greedy(CHECKOUT_PER_MINUTE, Duration.ofMinutes(1)));
            case API -> Bandwidth.classic(
                    API_REQUESTS_PER_SECOND,
                    Refill.greedy(API_REQUESTS_PER_SECOND, Duration.ofSeconds(1)));
        };

        return Bucket.builder().addLimit(limit).build();
    }

    public enum RateLimitType {
        GENERAL,
        LOGIN,
        PASSWORD_RESET,
        CONTACT_FORM,
        CHECKOUT,
        API
    }
}
