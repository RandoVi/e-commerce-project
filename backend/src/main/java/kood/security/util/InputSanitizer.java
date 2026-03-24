package kood.security.util;

import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Utility class for sanitizing and validating user input
 * Provides protection against XSS, SQL injection, and other common attacks
 */
public class InputSanitizer {
    private static final Logger logger = LoggerFactory.getLogger(InputSanitizer.class);

    // Regex patterns for validation
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@(.+)$");
    private static final Pattern POSTAL_CODE_PATTERN = Pattern.compile("^\\d{5}$");
    private static final Pattern SQL_INJECTION_PATTERN = Pattern
            .compile("('|(\\-\\-)|(;)|(\\*)|(/\\*)|(\\*/)|(xp_)|(sp_)|(exec)|(execute))");

    /**
     * Sanitize string input by removing/escaping dangerous characters
     * 
     * @param input User input string
     * @return Sanitized string safe for storage and display
     */
    public static String sanitizeInput(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }

        // Remove HTML/XML tags
        String sanitized = input.replaceAll("<[^>]*>", "");

        // Escape HTML special characters
        sanitized = sanitized
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#x27;")
                .replace("/", "&#x2F;");

        return sanitized;
    }

    /**
     * Escape SQL special characters for SQL injection prevention
     * Should be used in conjunction with parameterized queries
     * 
     * @param input User input for SQL context
     * @return Escaped string
     */
    public static String escapeSql(String input) {
        if (input == null) {
            return "";
        }
        // Escape single quotes by doubling them
        return input.replace("'", "''");
    }

    /**
     * Validate email address format
     * 
     * @param email Email to validate
     * @return true if valid email format
     */
    public static boolean isValidEmail(String email) {
        if (email == null || email.isEmpty() || email.length() > 254) {
            return false;
        }
        return EMAIL_PATTERN.matcher(email).matches();
    }

    /**
     * Validate postal code (5 digits for Estonia)
     * 
     * @param postalCode Postal code to validate
     * @return true if valid Estonian postal code format
     */
    public static boolean isValidPostalCode(String postalCode) {
        if (postalCode == null || postalCode.isEmpty()) {
            return false;
        }
        return POSTAL_CODE_PATTERN.matcher(postalCode).matches();
    }

    /**
     * Check if string contains potential SQL injection attempts
     * 
     * @param input Input string to check
     * @return true if input contains suspicious SQL patterns
     */
    public static boolean containsSqlInjectionAttempt(String input) {
        if (input == null || input.isEmpty()) {
            return false;
        }
        return SQL_INJECTION_PATTERN.matcher(input.toLowerCase()).find();
    }

    /**
     * Sanitize street/address name - allow letters, numbers, spaces, hyphens,
     * slashes
     * 
     * @param input Street name or address component
     * @return Sanitized string
     */
    public static String sanitizeAddress(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }

        // Remove potentially dangerous characters but allow address-specific ones
        String sanitized = input.replaceAll("[^a-zA-Z0-9\\s\\-./äöüõÄÖÜÕ]", "");

        // Limit length to prevent abuse
        if (sanitized.length() > 100) {
            sanitized = sanitized.substring(0, 100);
        }

        return sanitized.trim();
    }

    /**
     * Sanitize text input (like review content, comments)
     * Allows more characters than address but still protects against XSS
     * 
     * @param input User text input
     * @return Sanitized string safe for display
     */
    public static String sanitizeTextInput(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }

        String sanitized = sanitizeInput(input);

        // Limit length
        int maxLength = 5000;
        if (sanitized.length() > maxLength) {
            sanitized = sanitized.substring(0, maxLength);
        }

        return sanitized;
    }

    /**
     * Validate string length
     * 
     * @param input     String to validate
     * @param minLength Minimum allowed length
     * @param maxLength Maximum allowed length
     * @return true if length is within bounds
     */
    public static boolean isValidLength(String input, int minLength, int maxLength) {
        if (input == null) {
            return minLength == 0;
        }
        int length = input.trim().length();
        return length >= minLength && length <= maxLength;
    }

    /**
     * Sanitize number input (product ID, quantity, etc.)
     * 
     * @param input Input that should be a number
     * @return true if valid number
     */
    public static boolean isValidNumberInput(String input) {
        if (input == null || input.isEmpty()) {
            return false;
        }
        try {
            Long.parseLong(input.trim());
            return true;
        } catch (NumberFormatException e) {
            logger.warn("Invalid number input detected: {}", input);
            return false;
        }
    }

    /**
     * Prevent path traversal attacks
     * 
     * @param path Path to validate
     * @return true if path does not contain traversal patterns
     */
    public static boolean isValidPath(String path) {
        if (path == null || path.isEmpty()) {
            return false;
        }
        return !path.contains("..") && !path.contains("//") && !path.startsWith("/");
    }

    /**
     * Validate and sanitize search query
     * 
     * @param query Search query string
     * @return Sanitized query
     */
    public static String sanitizeSearchQuery(String query) {
        if (query == null || query.isEmpty()) {
            return "";
        }

        // Remove potentially dangerous characters
        String sanitized = query.replaceAll("[*+~()\"'<>:/]", "");

        // Limit length
        if (sanitized.length() > 100) {
            sanitized = sanitized.substring(0, 100);
        }

        return sanitized.trim();
    }
}
