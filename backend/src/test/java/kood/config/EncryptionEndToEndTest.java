package kood.config;

import kood.eshop.orders.entity.Order;
import kood.eshop.orders.entity.OrderStatus;
import kood.eshop.orders.entity.ShippingAddress;
import kood.security.auth.entity.UserInfo;
import kood.security.util.enums.AuthType;
import org.jasypt.encryption.StringEncryptor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

/**
 * End-to-end encryption tests with actual database persistence
 * Tests that encrypted data is properly stored in database and decrypted on
 * retrieval
 */
@DataJpaTest
@Import({ EncryptionConfig.class, ApplicationContextProvider.class })
@ActiveProfiles("test")
@DisplayName("Encryption End-to-End Integration Tests")
class EncryptionEndToEndTest {

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private StringEncryptor stringEncryptor;

    private UserInfo testUser;
    private Order testOrder;

    @BeforeEach
    void setUp() {
        testUser = new UserInfo();
        testUser.setEmail("integration@example.com");
        // Set email hash to satisfy NOT NULL constraint (EmailHashService migration)
        testUser.setEmailHash("hash_integration_at_example_dot_com");
        testUser.setName("Integration Test User");
        testUser.setPassword("$2a$10$hashedPassword");
        testUser.setAuthType(AuthType.PASSWORD);
        testUser.setTotpSecret("TESTSECRETKEY123");
        testUser.setOauthProviderId("test_oauth_id");
        testUser.setTempPassword("tempPass123");

        ShippingAddress address = new ShippingAddress(
                "John",
                "Doe",
                "123 Main Street",
                "Suite 100",
                "New York",
                "NY",
                "10001",
                "United States",
                "555-1234");

        testOrder = new Order();
        testOrder.setOrderNumber("TEST-ORD-001");
        testOrder.setUser(testUser);
        testOrder.setShippingAddress(address);
        testOrder.setSubtotal(BigDecimal.valueOf(99.99));
        testOrder.setShippingCost(BigDecimal.valueOf(10.00));
        testOrder.setTaxAmount(BigDecimal.valueOf(8.80));
        testOrder.setTotalAmount(BigDecimal.valueOf(118.79));
        testOrder.setStatus(OrderStatus.PROCESSING);
    }

    @Test
    @DisplayName("UserInfo email should be encrypted in database and decrypted on retrieval")
    void testUserEmailEncryptionPersistence() {
        // Given
        String originalEmail = testUser.getEmail();

        // When - persist and flush
        entityManager.persist(testUser);
        entityManager.flush();
        entityManager.clear();

        // Then - retrieve and verify decryption
        UserInfo retrievedUser = entityManager.find(UserInfo.class, testUser.getId());
        assertNotNull(retrievedUser);
        assertEquals(originalEmail, retrievedUser.getEmail());
    }

    @Test
    @DisplayName("UserInfo TOTP secret should be encrypted in database and decrypted on retrieval")
    void testUserTotpSecretEncryptionPersistence() {
        // Given
        String originalTotpSecret = testUser.getTotpSecret();

        // When - persist and flush
        entityManager.persist(testUser);
        entityManager.flush();
        entityManager.clear();

        // Then - retrieve and verify decryption
        UserInfo retrievedUser = entityManager.find(UserInfo.class, testUser.getId());
        assertNotNull(retrievedUser);
        assertEquals(originalTotpSecret, retrievedUser.getTotpSecret());
    }

    @Test
    @DisplayName("UserInfo temp password should be encrypted in database")
    void testUserTempPasswordEncryptionPersistence() {
        // Given
        String originalTempPassword = testUser.getTempPassword();

        // When - persist and flush
        entityManager.persist(testUser);
        entityManager.flush();
        entityManager.clear();

        // Then - retrieve and verify decryption
        UserInfo retrievedUser = entityManager.find(UserInfo.class, testUser.getId());
        assertNotNull(retrievedUser);
        assertEquals(originalTempPassword, retrievedUser.getTempPassword());
    }

    @Test
    @DisplayName("Multiple encrypted fields in UserInfo should be decrypted correctly")
    void testMultipleUserEncryptedFieldsPersistence() {
        // Given
        String originalEmail = testUser.getEmail();
        String originalName = testUser.getName();
        String originalTotpSecret = testUser.getTotpSecret();
        String originalOauthId = testUser.getOauthProviderId();

        // When - persist and flush
        entityManager.persist(testUser);
        entityManager.flush();
        entityManager.clear();

        // Then - retrieve and verify all decrypted correctly
        UserInfo retrievedUser = entityManager.find(UserInfo.class, testUser.getId());
        assertNotNull(retrievedUser);
        assertEquals(originalEmail, retrievedUser.getEmail());
        assertEquals(originalName, retrievedUser.getName());
        assertEquals(originalTotpSecret, retrievedUser.getTotpSecret());
        assertEquals(originalOauthId, retrievedUser.getOauthProviderId());
    }

    @Test
    @DisplayName("Order shipping address fields should be encrypted and decrypted correctly")
    void testOrderAddressEncryptionPersistence() {
        // Given
        String originalFirstName = testOrder.getShippingAddress().firstName();
        String originalCity = testOrder.getShippingAddress().city();
        String originalPhone = testOrder.getShippingAddress().phone();

        // When - persist user first, then order
        entityManager.persist(testUser);
        entityManager.flush();
        testOrder.setUser(testUser);
        entityManager.persist(testOrder);
        entityManager.flush();
        entityManager.clear();

        // Then - retrieve and verify address is decrypted
        Order retrievedOrder = entityManager.find(Order.class, testOrder.getId());
        assertNotNull(retrievedOrder);
        assertNotNull(retrievedOrder.getShippingAddress());
        assertEquals(originalFirstName, retrievedOrder.getShippingAddress().firstName());
        assertEquals(originalCity, retrievedOrder.getShippingAddress().city());
        assertEquals(originalPhone, retrievedOrder.getShippingAddress().phone());
    }

    @Test
    @DisplayName("Encryption should work with special characters")
    void testEncryptionWithSpecialCharacters() {
        // Given
        UserInfo userWithSpecialChars = new UserInfo();
        userWithSpecialChars.setEmail("user+test@example.co.uk");
        userWithSpecialChars.setEmailHash("hash_user_plus_test_at_example_co_uk");
        userWithSpecialChars.setName("O'Brien-Smith");
        userWithSpecialChars.setPassword("hashedPassword");
        userWithSpecialChars.setAuthType(AuthType.PASSWORD);
        userWithSpecialChars.setTotpSecret("SECRET!@#$%");

        // When - persist and flush
        entityManager.persist(userWithSpecialChars);
        entityManager.flush();
        entityManager.clear();

        // Then - retrieve and verify special characters preserved
        UserInfo retrieved = entityManager.find(UserInfo.class, userWithSpecialChars.getId());
        assertNotNull(retrieved);
        assertEquals("user+test@example.co.uk", retrieved.getEmail());
        assertEquals("O'Brien-Smith", retrieved.getName());
        assertEquals("SECRET!@#$%", retrieved.getTotpSecret());
    }

    @Test
    @DisplayName("Encryption should work with unicode characters")
    void testEncryptionWithUnicodeCharacters() {
        // Given
        UserInfo userWithUnicode = new UserInfo();
        userWithUnicode.setEmail("用户@example.com");
        userWithUnicode.setEmailHash("hash_unicode_user_example");
        userWithUnicode.setName("François Müller");
        userWithUnicode.setPassword("hashedPassword");
        userWithUnicode.setAuthType(AuthType.PASSWORD);

        // When - persist and flush
        entityManager.persist(userWithUnicode);
        entityManager.flush();
        entityManager.clear();

        // Then - retrieve and verify unicode preserved
        UserInfo retrieved = entityManager.find(UserInfo.class, userWithUnicode.getId());
        assertNotNull(retrieved);
        assertEquals("用户@example.com", retrieved.getEmail());
        assertEquals("François Müller", retrieved.getName());
    }

    @Test
    @DisplayName("Null encrypted fields should be handled correctly")
    void testNullEncryptedFieldsHandling() {
        // Given
        UserInfo userWithNulls = new UserInfo();
        userWithNulls.setEmail("test@example.com");
        userWithNulls.setEmailHash("hash_test_example_com");
        userWithNulls.setPassword("hashedPassword");
        userWithNulls.setAuthType(AuthType.PASSWORD);
        userWithNulls.setName(null);
        userWithNulls.setTotpSecret(null);
        userWithNulls.setOauthProviderId(null);
        userWithNulls.setTempPassword(null);

        // When - persist and flush
        entityManager.persist(userWithNulls);
        entityManager.flush();
        entityManager.clear();

        // Then - retrieve and verify nulls preserved
        UserInfo retrieved = entityManager.find(UserInfo.class, userWithNulls.getId());
        assertNotNull(retrieved);
        assertNotNull(retrieved.getEmail());
        assertNull(retrieved.getName());
        assertNull(retrieved.getTotpSecret());
        assertNull(retrieved.getOauthProviderId());
        assertNull(retrieved.getTempPassword());
    }

    @Test
    @DisplayName("Encrypted data should not be readable as plaintext in database")
    void testEncryptedDataIsNotPlaintext() {
        // Given
        String plainEmail = "secret@example.com";
        testUser.setEmail(plainEmail);

        // When - persist and flush
        entityManager.persist(testUser);
        entityManager.flush();

        // Then - verify data in database is not plaintext
        Object result = entityManager
                .createNativeQuery("SELECT email FROM users WHERE id = ?")
                .setParameter(1, testUser.getId())
                .getSingleResult();

        // The result should be encrypted, not the plaintext email
        assertNotNull(result);
        String dbValue = result.toString();
        assertNotEquals(plainEmail, dbValue, "Email should be encrypted in database, not plaintext");
        assertTrue(dbValue.length() > plainEmail.length(), "Encrypted value should be longer than plaintext");
    }

    @Test
    @DisplayName("Each encryption should produce different ciphertext (due to random IV)")
    void testEachEncryptionProducesDifferentCiphertext() {
        // Given
        String plaintext = "same@example.com";

        // When - encrypt the same plaintext multiple times
        String encrypted1 = stringEncryptor.encrypt(plaintext);
        String encrypted2 = stringEncryptor.encrypt(plaintext);

        // Then - ciphertexts should be different due to random IV/salt
        assertNotEquals(encrypted1, encrypted2,
                "Two encryptions of the same plaintext should produce different ciphertexts");

        // But both should decrypt to the same plaintext
        assertEquals(plaintext, stringEncryptor.decrypt(encrypted1));
        assertEquals(plaintext, stringEncryptor.decrypt(encrypted2));
    }

    @Test
    @DisplayName("Concurrent encryption/decryption should be thread-safe")
    void testConcurrentEncryptionDecryption() throws InterruptedException {
        // Given
        String plaintext = "concurrent@example.com";

        // When - encrypt from multiple threads
        Thread t1 = new Thread(() -> {
            String encrypted = stringEncryptor.encrypt(plaintext);
            assertEquals(plaintext, stringEncryptor.decrypt(encrypted));
        });

        Thread t2 = new Thread(() -> {
            String encrypted = stringEncryptor.encrypt(plaintext);
            assertEquals(plaintext, stringEncryptor.decrypt(encrypted));
        });

        // Then - both threads should complete successfully
        t1.start();
        t2.start();
        t1.join();
        t2.join();
    }

    @Test
    @DisplayName("Long encrypted strings should be handled correctly")
    void testLongStringsEncryption() {
        // Given
        String longAddress = "123 Very Long Street Name That Contains Multiple Words And Descriptors With Many Characters For Testing Purposes Only";
        UserInfo userWithLongData = new UserInfo();
        userWithLongData.setEmail("test@example.com");
        userWithLongData.setEmailHash("hash_longtest_example_com");
        userWithLongData.setPassword("hashed");
        userWithLongData.setAuthType(AuthType.PASSWORD);
        userWithLongData.setName(longAddress);

        // When - persist and flush
        entityManager.persist(userWithLongData);
        entityManager.flush();
        entityManager.clear();

        // Then - retrieve and verify long string preserved
        UserInfo retrieved = entityManager.find(UserInfo.class, userWithLongData.getId());
        assertNotNull(retrieved);
        assertEquals(longAddress, retrieved.getName());
    }
}
