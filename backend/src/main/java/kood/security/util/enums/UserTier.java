package kood.security.util.enums;

/**
 * UserTier - Defines user access tiers for rate limiting.
 * ADMIN: Unlimited access
 * STANDARD: 100 req/min
 * ANONYMOUS: 50 req/min (IP-based)
 */
public enum UserTier {
    ADMIN, // Unlimited access
    STANDARD, // 100 req/min
    ANONYMOUS // 50 req/min (IP-based)
}
