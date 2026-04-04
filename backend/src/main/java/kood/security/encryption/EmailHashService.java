package kood.security.encryption;

import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Service for generating deterministic hashes of sensitive fields.
 * 
 * Used for efficient database lookups while maintaining encryption:
 * - Emails are encrypted for data at-rest compliance
 * - Email hashes are indexed for O(1) lookups
 * - Hashes are one-way (cannot reverse back to plaintext)
 * - Same email always produces same hash (deterministic)
 * 
 * Security: The hash secret is stored in application properties, making it
 * computationally infeasible to reverse hashes without access to the secret.
 */
@Service
public class EmailHashService {

    @Value("${app.encryption.hash-secret}")
    private String hashSecret;

    /**
     * Generate a deterministic SHA-256 hash for an email address.
     * 
     * @param plainEmail the plaintext email address
     * @return SHA-256 hash, or null if email is null/empty
     */
    public String generateEmailHash(String plainEmail) {
        if (plainEmail == null || plainEmail.trim().isEmpty()) {
            return null;
        }

        // Normalize email: lowercase and trim
        String normalized = plainEmail.toLowerCase().trim();
        String input = normalized + hashSecret;
        return DigestUtils.sha256Hex(input);
    }

    /**
     * Generate a deterministic SHA-256 hash for an OAuth provider ID.
     * Combined with provider name for added uniqueness.
     * 
     * @param providerId the OAuth provider ID
     * @param provider   the OAuth provider name (e.g., "google", "github")
     * @return SHA-256 hash, or null if inputs are null/empty
     */
    public String generateOAuthHash(String providerId, String provider) {
        if (providerId == null || providerId.trim().isEmpty() ||
                provider == null || provider.trim().isEmpty()) {
            return null;
        }

        String normalized = providerId.toLowerCase().trim();
        String providerName = provider.toLowerCase().trim();
        String input = providerName + ":" + normalized + hashSecret;
        return DigestUtils.sha256Hex(input);
    }

    public String generateTokenHash(String plainToken) {
        if (plainToken == null || plainToken.trim().isEmpty()) {
            return null;
        }

        String input = plainToken.trim() + hashSecret;
        return DigestUtils.sha256Hex(input);
    }
}
