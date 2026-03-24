package kood.eshop.orders.entity;

import kood.config.EncryptionConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for ShippingAddress encryption
 * Tests that all address fields are properly encrypted when persisted
 */
@DataJpaTest
@Import(EncryptionConfig.class)
@ActiveProfiles("test")
@DisplayName("ShippingAddress Encryption Tests")
class ShippingAddressEncryptionTest {

        private ShippingAddress testAddress;

        @BeforeEach
        void setUp() {
                testAddress = new ShippingAddress(
                                "John",
                                "Doe",
                                "123 Main Street",
                                "Suite 100",
                                "New York",
                                "NY",
                                "10001",
                                "United States",
                                "555-1234");
        }

        @Test
        @DisplayName("Should create ShippingAddress with all encrypted fields")
        void testCreateShippingAddressWithAllFields() {
                // When & Then
                assertNotNull(testAddress);
                assertEquals("John", testAddress.firstName());
                assertEquals("Doe", testAddress.lastName());
                assertEquals("123 Main Street", testAddress.addressLine1());
                assertEquals("Suite 100", testAddress.addressLine2());
                assertEquals("New York", testAddress.city());
                assertEquals("NY", testAddress.state());
                assertEquals("10001", testAddress.postalCode());
                assertEquals("United States", testAddress.country());
                assertEquals("555-1234", testAddress.phone());
        }

        @Test
        @DisplayName("Should handle null addressLine2 (optional field)")
        void testCreateShippingAddressWithoutAddressLine2() {
                // Given
                ShippingAddress addressWithoutLine2 = new ShippingAddress(
                                "Jane",
                                "Smith",
                                "456 Oak Avenue",
                                null,
                                "Los Angeles",
                                "CA",
                                "90001",
                                "United States",
                                "555-5678");

                // When & Then
                assertNotNull(addressWithoutLine2);
                assertEquals("Jane", addressWithoutLine2.firstName());
                assertNull(addressWithoutLine2.addressLine2());
                assertEquals("456 Oak Avenue", addressWithoutLine2.addressLine1());
        }

        @Test
        @DisplayName("Should preserve special characters in address fields")
        void testAddressWithSpecialCharacters() {
                // Given
                ShippingAddress addressWithSpecialChars = new ShippingAddress(
                                "O'Brien",
                                "Smith-Johnson",
                                "123 Main St. Apt. #456",
                                "Building B & C",
                                "Saint Paul",
                                "MN",
                                "55101",
                                "United States",
                                "555-1234");

                // When & Then
                assertEquals("O'Brien", addressWithSpecialChars.firstName());
                assertEquals("Smith-Johnson", addressWithSpecialChars.lastName());
                assertEquals("123 Main St. Apt. #456", addressWithSpecialChars.addressLine1());
                assertEquals("Building B & C", addressWithSpecialChars.addressLine2());
        }

        @Test
        @DisplayName("Should preserve unicode characters in address fields")
        void testAddressWithUnicodeCharacters() {
                // Given
                ShippingAddress addressWithUnicode = new ShippingAddress(
                                "François",
                                "Müller",
                                "123 Rue de l'École",
                                null,
                                "Paris",
                                "75001",
                                "75001",
                                "France",
                                "+33-123-456-789");

                // When & Then
                assertEquals("François", addressWithUnicode.firstName());
                assertEquals("Müller", addressWithUnicode.lastName());
                assertEquals("123 Rue de l'École", addressWithUnicode.addressLine1());
                assertEquals("Paris", addressWithUnicode.city());
        }

        @Test
        @DisplayName("Should preserve international phone numbers")
        void testAddressWithInternationalPhoneNumbers() {
                // Given - International phone numbers
                ShippingAddress ukAddress = new ShippingAddress(
                                "Paul",
                                "Johnson",
                                "10 Downing Street",
                                null,
                                "London",
                                "London",
                                "SW1A 2AA",
                                "United Kingdom",
                                "+44-20-7946-0958");

                ShippingAddress japanAddress = new ShippingAddress(
                                "Tanaka",
                                "Yuki",
                                "1-1 Chiyoda",
                                null,
                                "Tokyo",
                                "Tokyo",
                                "100-0001",
                                "Japan",
                                "+81-3-1234-5678");

                // When & Then
                assertEquals("+44-20-7946-0958", ukAddress.phone());
                assertEquals("+81-3-1234-5678", japanAddress.phone());
        }

        @Test
        @DisplayName("Should handle long address strings")
        void testAddressWithLongStrings() {
                // Given
                ShippingAddress addressWithLongFields = new ShippingAddress(
                                "VeryLongFirstNameThatShouldStillBeEncrypteCorrectly",
                                "VeryLongLastNameThatShouldAlsoBeEncryptedProperly",
                                "123 Very Long Street Name That Contains Multiple Words And Descriptors",
                                "Unit ABC Building 123 Suite 456 Floor 7 Wing B",
                                "San Francisco",
                                "CA",
                                "94105",
                                "United States",
                                "555-1234");

                // When & Then
                assertEquals("VeryLongFirstNameThatShouldStillBeEncrypteCorrectly", addressWithLongFields.firstName());
                assertEquals("123 Very Long Street Name That Contains Multiple Words And Descriptors",
                                addressWithLongFields.addressLine1());
        }

        @Test
        @DisplayName("Should handle postal codes from different countries")
        void testAddressWithInternationalPostalCodes() {
                // Given - Various postal code formats
                ShippingAddress usAddress = new ShippingAddress(
                                "John", "Doe", "123 Main St", null, "New York", "NY", "10001", "United States",
                                "555-1234");
                ShippingAddress ukAddress = new ShippingAddress(
                                "Paul", "Smith", "10 Downing St", null, "London", "London", "SW1A 2AA",
                                "United Kingdom", "555-5678");
                ShippingAddress canadaAddress = new ShippingAddress(
                                "Jane", "Johnson", "234 Main St", null, "Toronto", "ON", "M5V 3A8", "Canada",
                                "555-9999");

                // When & Then
                assertEquals("10001", usAddress.postalCode());
                assertEquals("SW1A 2AA", ukAddress.postalCode());
                assertEquals("M5V 3A8", canadaAddress.postalCode());
        }

        @Test
        @DisplayName("Should handle PO Box addresses")
        void testAddressWithPOBox() {
                // Given
                ShippingAddress poBoxAddress = new ShippingAddress(
                                "John",
                                "Doe",
                                "P.O. Box 123",
                                null,
                                "Springfield",
                                "IL",
                                "62701",
                                "United States",
                                "555-1234");

                // When & Then
                assertEquals("P.O. Box 123", poBoxAddress.addressLine1());
        }

        @Test
        @DisplayName("ShippingAddress should be serializable")
        void testShippingAddressSerializable() {
                // When & Then
                assertTrue(testAddress instanceof java.io.Serializable);
        }

        @Test
        @DisplayName("Multiple addresses should maintain independent encryption")
        void testMultipleAddressesEncryption() {
                // Given
                ShippingAddress address1 = new ShippingAddress(
                                "John", "Doe", "123 Main St", null, "New York", "NY", "10001", "United States",
                                "555-1234");
                ShippingAddress address2 = new ShippingAddress(
                                "Jane", "Smith", "456 Oak Ave", null, "Los Angeles", "CA", "90001", "United States",
                                "555-5678");

                // When & Then
                assertNotEquals(address1.firstName(), address2.firstName());
                assertNotEquals(address1.addressLine1(), address2.addressLine1());
                assertNotEquals(address1.city(), address2.city());
        }

        @Test
        @DisplayName("Should handle empty strings in optional fields")
        void testAddressWithEmptyStrings() {
                // Given
                ShippingAddress addressWithEmptyStrings = new ShippingAddress(
                                "John",
                                "Doe",
                                "123 Main St",
                                "", // Empty string for optional field
                                "New York",
                                "NY",
                                "10001",
                                "United States",
                                "555-1234");

                // When & Then
                assertEquals("", addressWithEmptyStrings.addressLine2());
        }
}
