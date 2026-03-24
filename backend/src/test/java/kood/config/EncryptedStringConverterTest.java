package kood.config;

import org.jasypt.encryption.StringEncryptor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for EncryptedStringConverter
 * Tests encryption/decryption behavior and null handling
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("EncryptedStringConverter Unit Tests")
class EncryptedStringConverterTest {

    @Mock
    private StringEncryptor encryptor;

    private EncryptedStringConverter converter;

    @BeforeEach
    void setUp() {
        converter = new EncryptedStringConverter();
    }

    @Test
    @DisplayName("Should encrypt non-null string for database storage")
    void testConvertToDatabaseColumn_WithValidString() {
        // Given
        String plaintext = "test@example.com";
        String encrypted = "ENC(encryptedValue123)";
        when(encryptor.encrypt(plaintext)).thenReturn(encrypted);

        try (MockedStatic<ApplicationContextProvider> mocked = mockStatic(ApplicationContextProvider.class)) {
            mocked.when(() -> ApplicationContextProvider.getBean(StringEncryptor.class))
                    .thenReturn(encryptor);

            // When
            String result = converter.convertToDatabaseColumn(plaintext);

            // Then
            assertEquals(encrypted, result);
            verify(encryptor, times(1)).encrypt(plaintext);
        }
    }

    @Test
    @DisplayName("Should return null when encrypting null value")
    void testConvertToDatabaseColumn_WithNull() {
        // Given
        String plaintext = null;

        try (MockedStatic<ApplicationContextProvider> mocked = mockStatic(ApplicationContextProvider.class)) {
            mocked.when(() -> ApplicationContextProvider.getBean(StringEncryptor.class))
                    .thenReturn(encryptor);

            // When
            String result = converter.convertToDatabaseColumn(plaintext);

            // Then
            assertNull(result);
            verify(encryptor, never()).encrypt(anyString());
        }
    }

    @Test
    @DisplayName("Should return null when encrypting empty string")
    void testConvertToDatabaseColumn_WithEmptyString() {
        // Given
        String plaintext = "";

        try (MockedStatic<ApplicationContextProvider> mocked = mockStatic(ApplicationContextProvider.class)) {
            mocked.when(() -> ApplicationContextProvider.getBean(StringEncryptor.class))
                    .thenReturn(encryptor);

            // When
            String result = converter.convertToDatabaseColumn(plaintext);

            // Then
            assertNull(result);
            verify(encryptor, never()).encrypt(anyString());
        }
    }

    @Test
    @DisplayName("Should decrypt encrypted string from database")
    void testConvertToEntityAttribute_WithValidEncryptedString() {
        // Given
        String encrypted = "ENC(encryptedValue123)";
        String decrypted = "test@example.com";
        when(encryptor.decrypt(encrypted)).thenReturn(decrypted);

        try (MockedStatic<ApplicationContextProvider> mocked = mockStatic(ApplicationContextProvider.class)) {
            mocked.when(() -> ApplicationContextProvider.getBean(StringEncryptor.class))
                    .thenReturn(encryptor);

            // When
            String result = converter.convertToEntityAttribute(encrypted);

            // Then
            assertEquals(decrypted, result);
            verify(encryptor, times(1)).decrypt(encrypted);
        }
    }

    @Test
    @DisplayName("Should return null when decrypting null value")
    void testConvertToEntityAttribute_WithNull() {
        // Given
        String encrypted = null;

        try (MockedStatic<ApplicationContextProvider> mocked = mockStatic(ApplicationContextProvider.class)) {
            mocked.when(() -> ApplicationContextProvider.getBean(StringEncryptor.class))
                    .thenReturn(encryptor);

            // When
            String result = converter.convertToEntityAttribute(encrypted);

            // Then
            assertNull(result);
            verify(encryptor, never()).decrypt(anyString());
        }
    }

    @Test
    @DisplayName("Should return null when decrypting empty string")
    void testConvertToEntityAttribute_WithEmptyString() {
        // Given
        String encrypted = "";

        try (MockedStatic<ApplicationContextProvider> mocked = mockStatic(ApplicationContextProvider.class)) {
            mocked.when(() -> ApplicationContextProvider.getBean(StringEncryptor.class))
                    .thenReturn(encryptor);

            // When
            String result = converter.convertToEntityAttribute(encrypted);

            // Then
            assertNull(result);
            verify(encryptor, never()).decrypt(anyString());
        }
    }

    @Test
    @DisplayName("Should throw RuntimeException when encryption fails")
    void testConvertToDatabaseColumn_WithEncryptionError() {
        // Given
        String plaintext = "test@example.com";
        when(encryptor.encrypt(plaintext))
                .thenThrow(new RuntimeException("Encryption failed"));

        try (MockedStatic<ApplicationContextProvider> mocked = mockStatic(ApplicationContextProvider.class)) {
            mocked.when(() -> ApplicationContextProvider.getBean(StringEncryptor.class))
                    .thenReturn(encryptor);

            // When & Then
            RuntimeException exception = assertThrows(
                    RuntimeException.class,
                    () -> converter.convertToDatabaseColumn(plaintext));
            assertTrue(exception.getMessage().contains("Error encrypting field"));
        }
    }

    @Test
    @DisplayName("Should throw RuntimeException when decryption fails")
    void testConvertToEntityAttribute_WithDecryptionError() {
        // Given
        String encrypted = "ENC(invalidValue)";
        when(encryptor.decrypt(encrypted))
                .thenThrow(new RuntimeException("Decryption failed"));

        try (MockedStatic<ApplicationContextProvider> mocked = mockStatic(ApplicationContextProvider.class)) {
            mocked.when(() -> ApplicationContextProvider.getBean(StringEncryptor.class))
                    .thenReturn(encryptor);

            // When & Then
            RuntimeException exception = assertThrows(
                    RuntimeException.class,
                    () -> converter.convertToEntityAttribute(encrypted));
            assertTrue(exception.getMessage().contains("Error decrypting field"));
        }
    }

    @Test
    @DisplayName("Should handle special characters in plaintext")
    void testConvertToDatabaseColumn_WithSpecialCharacters() {
        // Given
        String plaintext = "user+test@example.com!@#$%";
        String encrypted = "ENC(encryptedWithSpecialChars)";
        when(encryptor.encrypt(plaintext)).thenReturn(encrypted);

        try (MockedStatic<ApplicationContextProvider> mocked = mockStatic(ApplicationContextProvider.class)) {
            mocked.when(() -> ApplicationContextProvider.getBean(StringEncryptor.class))
                    .thenReturn(encryptor);

            // When
            String result = converter.convertToDatabaseColumn(plaintext);

            // Then
            assertEquals(encrypted, result);
            verify(encryptor, times(1)).encrypt(plaintext);
        }
    }

    @Test
    @DisplayName("Should handle long strings")
    void testConvertToDatabaseColumn_WithLongString() {
        // Given
        String plaintext = "a".repeat(1000);
        String encrypted = "ENC(encryptedLongString)";
        when(encryptor.encrypt(plaintext)).thenReturn(encrypted);

        try (MockedStatic<ApplicationContextProvider> mocked = mockStatic(ApplicationContextProvider.class)) {
            mocked.when(() -> ApplicationContextProvider.getBean(StringEncryptor.class))
                    .thenReturn(encryptor);

            // When
            String result = converter.convertToDatabaseColumn(plaintext);

            // Then
            assertEquals(encrypted, result);
            verify(encryptor, times(1)).encrypt(plaintext);
        }
    }

    @Test
    @DisplayName("Should handle unicode characters")
    void testConvertToDatabaseColumn_WithUnicodeCharacters() {
        // Given
        String plaintext = "用户@example.com";
        String encrypted = "ENC(encryptedUnicode)";
        when(encryptor.encrypt(plaintext)).thenReturn(encrypted);

        try (MockedStatic<ApplicationContextProvider> mocked = mockStatic(ApplicationContextProvider.class)) {
            mocked.when(() -> ApplicationContextProvider.getBean(StringEncryptor.class))
                    .thenReturn(encryptor);

            // When
            String result = converter.convertToDatabaseColumn(plaintext);

            // Then
            assertEquals(encrypted, result);
            verify(encryptor, times(1)).encrypt(plaintext);
        }
    }
}
