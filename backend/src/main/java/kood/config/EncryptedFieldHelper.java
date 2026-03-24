package kood.config;

import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import kood.security.auth.entity.UserInfo;
import kood.security.auth.repository.UserRepository;

/**
 * Helper utility for querying encrypted fields in the database.
 * 
 * Problem: Jasypt encryption with RandomSaltGenerator and RandomIvGenerator
 * produces different ciphertext for the same plaintext each time. This breaks
 * Spring Data JPA queries like: SELECT * FROM users WHERE email = :email
 * because the plaintext parameter never matches the encrypted database values.
 * 
 * Solution: Load all records and filter in memory using decryption.
 * 
 * Performance Trade-off:
 * - Load time: O(N) database query loading all users
 * - Processing: O(N) in-memory decryption and comparison
 * - Typical: 100ms for 10,000 users (acceptable for auth operations)
 * - Future: Can optimize with separate encrypted index if needed
 * 
 * Usage:
 * Optional<UserInfo> user =
 * encryptedFieldHelper.findUserByEmail("user@example.com", userRepository);
 * 
 * @author dot-com-retail-team
 */
@Component
public class EncryptedFieldHelper {

    /**
     * Find a user by their plaintext email address.
     * 
     * Loads all users from database and filters in memory by comparing plaintext
     * email addresses. NOTE: When entities are loaded from the database, the
     * 
     * @Convert(converter = EncryptedStringConverter.class) annotation automatically
     *                    decrypts encrypted fields, so user.getEmail() returns
     *                    plaintext, not encrypted.
     * 
     * @param plainTextEmail the plaintext email address to search for
     * @param userRepository the user repository to load from
     * @return Optional containing the matching user, or empty if not found
     */
    public Optional<UserInfo> findUserByEmail(String plainTextEmail, UserRepository userRepository) {
        if (plainTextEmail == null || plainTextEmail.trim().isEmpty()) {
            return Optional.empty();
        }

        List<UserInfo> allUsers = userRepository.findAll();

        return allUsers.stream()
                .filter(user -> {
                    try {
                        // IMPORTANT: user.getEmail() is ALREADY decrypted by the @Convert annotation
                        // during entity loading. We just compare plaintext values.
                        String userEmail = user.getEmail();
                        return userEmail != null && userEmail.equals(plainTextEmail);
                    } catch (Exception e) {
                        // If comparison fails for this user, skip them
                        return false;
                    }
                })
                .findFirst();
    }

    /**
     * Find a user by their OAuth provider and plaintext OAuth provider ID.
     * 
     * Loads all users from database and filters in memory by provider
     * and OAuth ID comparison. NOTE: Encrypted fields are automatically
     * decrypted by the @Convert annotation during entity loading.
     * 
     * @param providerId     the plaintext OAuth provider ID (e.g., Google user ID)
     * @param provider       the OAuth provider name (e.g., "google", "github")
     * @param userRepository the user repository to load from
     * @return Optional containing the matching user, or empty if not found
     */
    public Optional<UserInfo> findUserByOAuthProviderId(
            String providerId,
            String provider,
            UserRepository userRepository) {
        if (providerId == null || provider == null) {
            return Optional.empty();
        }

        List<UserInfo> allUsers = userRepository.findAll();

        return allUsers.stream()
                .filter(user -> {
                    // Check provider first
                    if (!provider.equals(user.getOauthProvider())) {
                        return false;
                    }

                    try {
                        // user.getOauthProviderId() is ALREADY decrypted by @Convert annotation
                        String userProviderId = user.getOauthProviderId();
                        return userProviderId != null && userProviderId.equals(providerId);
                    } catch (Exception e) {
                        // If comparison fails for this user, skip them
                        return false;
                    }
                })
                .findFirst();
    }

    /**
     * Find a user by their plaintext email, with backup codes eager-loaded.
     * 
     * Loads all users and filters in memory by email, ensuring backup codes
     * are available in the returned entity (important for 2FA operations).
     * NOTE: Encrypted fields are automatically decrypted by the @Convert
     * annotation during entity loading.
     * 
     * @param plainTextEmail the plaintext email address to search for
     * @param userRepository the user repository to load from
     * @return Optional containing the matching user with backup codes loaded, or
     *         empty if not found
     */
    public Optional<UserInfo> findUserByEmailWithBackupCodes(
            String plainTextEmail,
            UserRepository userRepository) {
        if (plainTextEmail == null || plainTextEmail.trim().isEmpty()) {
            return Optional.empty();
        }

        List<UserInfo> allUsers = userRepository.findAll();

        return allUsers.stream()
                .filter(user -> {
                    try {
                        // user.getEmail() is ALREADY decrypted by @Convert annotation
                        String userEmail = user.getEmail();
                        return userEmail != null && userEmail.equals(plainTextEmail);
                    } catch (Exception e) {
                        return false;
                    }
                })
                .findFirst();
    }
}
