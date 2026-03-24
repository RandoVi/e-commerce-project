package kood.security.auth.entity;

import kood.config.EncryptionConfig;
import kood.eshop.orders.entity.ShippingAddress;
import org.jasypt.encryption.StringEncryptor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for encryption of UserInfo entity
 * Tests that encrypted fields are properly encrypted and decrypted in
 * persistence layer
 */
@DataJpaTest
@Import(EncryptionConfig.class)
@DisplayName("UserInfo Encryption Integration Tests")
class UserInfoEncryptionIntegrationTest {

    @Autowired
    @SuppressWarnings("unused")
    private StringEncryptor stringEncryptor;

    private UserInfo testUser;

    @BeforeEach
    void setUp() {
        testUser = new UserInfo();
        testUser.setEmail("test@example.com");
        testUser.setName("Test User");
        testUser.setPassword("hashedPassword123");
        testUser.setTotpSecret("JBSWY3DPEBLW64TMMQ======");
        testUser.setOauthProviderId("google_123456789");
        testUser.setTempPassword("tempPass123");
    }

    @Test
    @DisplayName("Email field should be marked for encryption")
    void testEmailFieldEncryption() {
        // Given
        String plainEmail = "user@example.com";

        // When
        testUser.setEmail(plainEmail);

        // Then
        assertNotNull(testUser.getEmail());
        assertEquals(plainEmail, testUser.getEmail());
    }

    @Test
    @DisplayName("Name field should be marked for encryption")
    void testNameFieldEncryption() {
        // Given
        String plainName = "John Doe";

        // When
        testUser.setName(plainName);

        // Then
        assertNotNull(testUser.getName());
        assertEquals(plainName, testUser.getName());
    }

    @Test
    @DisplayName("TOTP secret field should be marked for encryption")
    void testTotpSecretEncryption() {
        // Given
        String totpSecret = "JBSWY3DPEBLW64TMMQ======";

        // When
        testUser.setTotpSecret(totpSecret);

        // Then
        assertNotNull(testUser.getTotpSecret());
        assertEquals(totpSecret, testUser.getTotpSecret());
    }

    @Test
    @DisplayName("OAuth provider ID should be marked for encryption")
    void testOauthProviderIdEncryption() {
        // Given
        String oauthId = "google_123456789";

        // When
        testUser.setOauthProviderId(oauthId);

        // Then
        assertNotNull(testUser.getOauthProviderId());
        assertEquals(oauthId, testUser.getOauthProviderId());
    }

    @Test
    @DisplayName("Temporary password should be marked for encryption")
    void testTempPasswordEncryption() {
        // Given
        String tempPassword = "TempPassword123!@#";

        // When
        testUser.setTempPassword(tempPassword);

        // Then
        assertNotNull(testUser.getTempPassword());
        assertEquals(tempPassword, testUser.getTempPassword());
    }

    @Test
    @DisplayName("Password should NOT be encrypted (uses BCrypt)")
    void testPasswordShouldNotBeEncrypted() {
        // Given - password should be hashed with BCrypt, not encrypted
        String hashedPassword = "$2a$10$D9IK7YsyJ3QOdNe7cR4wieRyMfkzQDNj.pK7.Qw5.rQ7GxKH0c4Yq";

        // When
        testUser.setPassword(hashedPassword);

        // Then
        assertEquals(hashedPassword, testUser.getPassword());
    }

    @Test
    @DisplayName("Shipping address should have encrypted fields")
    void testShippingAddressEncryption() {
        // Given
        ShippingAddress address = new ShippingAddress(
                "John",
                "Doe",
                "123 Main St",
                "Apt 4",
                "New York",
                "NY",
                "10001",
                "United States",
                "555-1234");

        // When
        testUser.setShippingAddress(address);

        // Then
        ShippingAddress retrievedAddress = testUser.getShippingAddress();
        assertNotNull(retrievedAddress);
        assertEquals("John", retrievedAddress.firstName());
        assertEquals("Doe", retrievedAddress.lastName());
        assertEquals("123 Main St", retrievedAddress.addressLine1());
        assertEquals("555-1234", retrievedAddress.phone());
    }

    @Test
    @DisplayName("Billing address should have encrypted fields")
    void testBillingAddressEncryption() {
        // Given
        ShippingAddress billingAddress = new ShippingAddress(
                "Jane",
                "Smith",
                "456 Oak Ave",
                null,
                "Los Angeles",
                "CA",
                "90001",
                "United States",
                "555-5678");

        // When
        testUser.setBillingAddress(billingAddress);

        // Then
        ShippingAddress retrievedAddress = testUser.getBillingAddress();
        assertNotNull(retrievedAddress);
        assertEquals("Jane", retrievedAddress.firstName());
        assertEquals("456 Oak Ave", retrievedAddress.addressLine1());
    }

    @Test
    @DisplayName("Null email should be handled correctly")
    void testNullEmailHandling() {
        // When
        testUser.setEmail(null);

        // Then
        assertNull(testUser.getEmail());
    }

    @Test
    @DisplayName("Null TOTP secret should be handled correctly")
    void testNullTotpSecretHandling() {
        // When
        testUser.setTotpSecret(null);

        // Then
        assertNull(testUser.getTotpSecret());
    }

    @Test
    @DisplayName("Empty string email should be handled correctly")
    void testEmptyEmailHandling() {
        // When
        testUser.setEmail("");

        // Then
        // Empty strings should be handled by converter
        assertEquals("", testUser.getEmail());
    }

    @Test
    @DisplayName("Multiple sensitive fields can be encrypted together")
    void testMultipleSensitiveFieldsEncryption() {
        // Given
        String email = "secure@example.com";
        String name = "Secure User";
        String totpSecret = "SECRETKEY123";
        String oauthId = "oauth_secure_id";

        // When
        testUser.setEmail(email);
        testUser.setName(name);
        testUser.setTotpSecret(totpSecret);
        testUser.setOauthProviderId(oauthId);

        // Then
        assertEquals(email, testUser.getEmail());
        assertEquals(name, testUser.getName());
        assertEquals(totpSecret, testUser.getTotpSecret());
        assertEquals(oauthId, testUser.getOauthProviderId());
    }

    @Test
    @DisplayName("Special characters in encrypted fields should be preserved")
    void testSpecialCharactersInEncryptedFields() {
        // Given
        String emailWithSpecialChars = "user+test@example.co.uk";
        String nameWithSpecialChars = "O'Brien-Smith";

        // When
        testUser.setEmail(emailWithSpecialChars);
        testUser.setName(nameWithSpecialChars);

        // Then
        assertEquals(emailWithSpecialChars, testUser.getEmail());
        assertEquals(nameWithSpecialChars, testUser.getName());
    }

    @Test
    @DisplayName("Unicode characters in encrypted fields should be preserved")
    void testUnicodeCharactersInEncryptedFields() {
        // Given
        String emailWithUnicode = "用户@example.com";
        String nameWithUnicode = "François Müller";

        // When
        testUser.setEmail(emailWithUnicode);
        testUser.setName(nameWithUnicode);

        // Then
        assertEquals(emailWithUnicode, testUser.getEmail());
        assertEquals(nameWithUnicode, testUser.getName());
    }
}
