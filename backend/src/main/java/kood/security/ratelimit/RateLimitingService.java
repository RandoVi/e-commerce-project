package kood.security.ratelimit;

import kood.security.util.enums.UserTier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.*;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

/**
 * Rate Limiting Service using Token Bucket Algorithm
 * 
 * Features:
 * - Per-user rate limiting
 * - Per-IP based rate limiting for anonymous users
 * - Token bucket algorithm for fairness
 * - Configurable limits per user tier (free/premium/admin)
 * - Automatic cleanup of inactive buckets
 * 
 * Default Configuration:
 * - Standard tier: 100 requests per minute
 * - Admin tier: Unlimited
 * - Anonymous (IP-based): 50 requests per minute
 */
@Service
public class RateLimitingService {

    private static final Logger logger = LoggerFactory.getLogger(RateLimitingService.class);

    @Value("${rate-limit.standard-tier.capacity:100}")
    private int standardCapacity;

    @Value("${rate-limit.standard-tier.refill-rate:100}")
    private int standardRefillRate;

    @Value("${rate-limit.anonymous.capacity:50}")
    private int anonCapacity;

    @Value("${rate-limit.anonymous.refill-rate:50}")
    private int anonRefillRate;

    @Value("${rate-limit.refill-window-ms:60000}")
    private long refillWindowMs;

    @Value("${rate-limit.cleanup-interval-ms:300000}")
    private long cleanupIntervalMs;

    @Value("${rate.limits.enabled:true}")
    private boolean enabled;

    private final ConcurrentHashMap<String, TokenBucket> buckets = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);

    public RateLimitingService() {
    }

    @PostConstruct
    public void init() {
        // Schedule cleanup task every 5 minutes
        scheduler.scheduleAtFixedRate(this::cleanupInactiveBuckets,
                cleanupIntervalMs, cleanupIntervalMs, TimeUnit.MILLISECONDS);
        logger.info("Rate limiting service initialized with cleanup interval: {}ms", cleanupIntervalMs);
    }

    @PreDestroy
    public void destroy() {
        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            scheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Check if user is allowed to make a request
     * 
     * @param userId    User ID (null for anonymous)
     * @param ipAddress Client IP address
     * @param userTier  User tier (FREE, PREMIUM, ADMIN)
     * @return true if request is allowed, false if rate limited
     */
    public boolean allowRequest(String userId, String ipAddress, UserTier userTier) {
        if (!enabled) {
            return true;
        }

        String key = getKey(userId, ipAddress);

        TokenBucket bucket = buckets.computeIfAbsent(key, k -> createBucketForTier(userTier));

        boolean allowed = bucket.allowRequest();

        if (!allowed) {
            logger.warn("Rate limit exceeded for: {} (tier: {})", key, userTier);
        } else if (bucket.getTokens() < bucket.getCapacity() * 0.2) {
            logger.debug("Rate limit approaching for: {} (tokens: {}/{})",
                    key, bucket.getTokens(), bucket.getCapacity());
        }

        return allowed;
    }

    /**
     * Get remaining tokens for a user/IP
     * 
     * @param userId    User ID (null for anonymous)
     * @param ipAddress Client IP address
     * @return Number of remaining tokens
     */
    public int getRemainingTokens(String userId, String ipAddress) {
        if (!enabled) {
            return Integer.MAX_VALUE;
        }

        String key = getKey(userId, ipAddress);
        TokenBucket bucket = buckets.get(key);
        return bucket != null ? bucket.getTokens() : -1;
    }

    /**
     * Get rate limit window (in seconds)
     * 
     * @return Window size in seconds
     */
    public long getRateLimitWindow() {
        return refillWindowMs / 1000;
    }

    /**
     * Create token bucket based on user tier
     */
    private TokenBucket createBucketForTier(UserTier tier) {
        return switch (tier) {
            case ADMIN -> new TokenBucket(Integer.MAX_VALUE, Integer.MAX_VALUE, refillWindowMs);
            case STANDARD -> new TokenBucket(standardCapacity, standardRefillRate, refillWindowMs);
            case ANONYMOUS -> new TokenBucket(anonCapacity, anonRefillRate, refillWindowMs);
        };
    }

    /**
     * Get unique key for user/IP combination
     */
    private String getKey(String userId, String ipAddress) {
        return userId != null ? "user:" + userId : "ip:" + ipAddress;
    }

    /**
     * Remove inactive buckets (not used for 5 minutes)
     */
    private void cleanupInactiveBuckets() {
        long now = System.currentTimeMillis();
        int beforeSize = buckets.size();

        buckets.entrySet().removeIf(entry -> (now - entry.getValue().getLastAccessTime()) > cleanupIntervalMs);

        int afterSize = buckets.size();
        if (beforeSize != afterSize) {
            logger.info("Rate limit cleanup: removed {} inactive buckets", beforeSize - afterSize);
        }
    }

    /**
     * Token Bucket implementation
     */
    public static class TokenBucket {
        private final int capacity;
        private final int refillRate;
        private final long refillWindowMs;
        private double tokens;
        private long lastRefillTime;

        public TokenBucket(int capacity, int refillRate, long refillWindowMs) {
            this.capacity = capacity;
            this.refillRate = refillRate;
            this.refillWindowMs = refillWindowMs;
            this.tokens = capacity;
            this.lastRefillTime = System.currentTimeMillis();
        }

        public synchronized boolean allowRequest() {
            refill();
            if (tokens >= 1) {
                tokens--;
                return true;
            }
            return false;
        }

        private void refill() {
            long now = System.currentTimeMillis();
            long timePassed = now - lastRefillTime;

            if (timePassed >= refillWindowMs) {
                tokens = capacity;
                lastRefillTime = now;
            } else {
                double tokensToAdd = (double) refillRate * timePassed / refillWindowMs;
                tokens = Math.min(capacity, tokens + tokensToAdd);
            }
        }

        public synchronized int getTokens() {
            refill();
            return (int) tokens;
        }

        public int getCapacity() {
            return capacity;
        }

        public long getLastAccessTime() {
            return lastRefillTime;
        }
    }

}
