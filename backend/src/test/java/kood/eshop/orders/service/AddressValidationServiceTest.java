package kood.eshop.orders.service;

import kood.eshop.orders.dto.AddressValidationRequest;
import kood.eshop.orders.dto.AddressValidationResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("AddressValidationService Tests")
class AddressValidationServiceTest {

    private AddressValidationService addressValidationService;

    @BeforeEach
    void setUp() {
        addressValidationService = new AddressValidationService();
    }

    @Nested
    @DisplayName("Valid Address Validation")
    class ValidAddressTests {

        @Test
        @DisplayName("Should validate a complete valid address")
        void validateCompleteValidAddress() {
            AddressValidationRequest request = new AddressValidationRequest(
                    "Pikk",
                    "1",
                    "42",
                    "Tallinn",
                    "Harjumaa",
                    "10133",
                    "EE");

            AddressValidationResponse response = addressValidationService.validateAddress(request);

            assertTrue(response.valid());
            assertEquals("Address is valid", response.message());
            assertTrue(response.suggestions().isEmpty());
        }

        @Test
        @DisplayName("Should validate address without optional building unit")
        void validateAddressWithoutBuildingUnit() {
            AddressValidationRequest request = new AddressValidationRequest(
                    "Viru",
                    "64",
                    null,
                    "Tallinn",
                    "Harjumaa",
                    "10140",
                    "EE");

            AddressValidationResponse response = addressValidationService.validateAddress(request);

            assertTrue(response.valid());
        }

        @Test
        @DisplayName("Should validate address without optional county")
        void validateAddressWithoutCounty() {
            AddressValidationRequest request = new AddressValidationRequest(
                    "Karu",
                    "12",
                    null,
                    "Tallinn",
                    null,
                    "10120",
                    "EE");

            AddressValidationResponse response = addressValidationService.validateAddress(request);

            assertTrue(response.valid());
        }

        @Test
        @DisplayName("Should validate address with complex house number")
        void validateAddressWithComplexHouseNumber() {
            AddressValidationRequest request = new AddressValidationRequest(
                    "Pikk",
                    "64/1a",
                    null,
                    "Tallinn",
                    "Harjumaa",
                    "10133",
                    "EE");

            AddressValidationResponse response = addressValidationService.validateAddress(request);

            assertTrue(response.valid());
        }
    }

    @Nested
    @DisplayName("Invalid Address Validation")
    class InvalidAddressTests {

        @Test
        @DisplayName("Should reject address with empty street")
        void rejectAddressWithEmptyStreet() {
            AddressValidationRequest request = new AddressValidationRequest(
                    "   ",
                    "1",
                    null,
                    "Tallinn",
                    "Harjumaa",
                    "10133",
                    "EE");

            AddressValidationResponse response = addressValidationService.validateAddress(request);

            assertFalse(response.valid());
            assertTrue(response.message().contains("Street name is required"));
        }

        @Test
        @DisplayName("Should reject address with invalid house number format")
        void rejectAddressWithInvalidHouseNumberFormat() {
            AddressValidationRequest request = new AddressValidationRequest(
                    "Pikk",
                    "abc!@#",
                    null,
                    "Tallinn",
                    "Harjumaa",
                    "10133",
                    "EE");

            AddressValidationResponse response = addressValidationService.validateAddress(request);

            assertFalse(response.valid());
            assertTrue(response.message().contains("House number format is invalid"));
        }

        @Test
        @DisplayName("Should reject address with invalid postal code format (too short)")
        void rejectAddressWithInvalidPostalCodeFormatTooShort() {
            AddressValidationRequest request = new AddressValidationRequest(
                    "Pikk",
                    "1",
                    null,
                    "Tallinn",
                    "Harjumaa",
                    "1234",
                    "EE");

            AddressValidationResponse response = addressValidationService.validateAddress(request);

            assertFalse(response.valid());
            assertTrue(response.message().contains("Postal code must be 5 digits"));
        }

        @Test
        @DisplayName("Should reject address with invalid postal code format (non-numeric)")
        void rejectAddressWithInvalidPostalCodeFormatNonNumeric() {
            AddressValidationRequest request = new AddressValidationRequest(
                    "Pikk",
                    "1",
                    null,
                    "Tallinn",
                    "Harjumaa",
                    "ABCDE",
                    "EE");

            AddressValidationResponse response = addressValidationService.validateAddress(request);

            assertFalse(response.valid());
            assertTrue(response.message().contains("Postal code must be 5 digits"));
        }

        @Test
        @DisplayName("Should reject address with invalid country code")
        void rejectAddressWithInvalidCountryCode() {
            AddressValidationRequest request = new AddressValidationRequest(
                    "Pikk",
                    "1",
                    null,
                    "Tallinn",
                    "Harjumaa",
                    "10133",
                    "Estonia");

            AddressValidationResponse response = addressValidationService.validateAddress(request);

            assertFalse(response.valid());
            assertTrue(response.message().contains("Country must be a 2-letter code"));
        }

        @Test
        @DisplayName("Should reject address with invalid building unit length")
        void rejectAddressWithInvalidBuildingUnitLength() {
            AddressValidationRequest request = new AddressValidationRequest(
                    "Pikk",
                    "1",
                    "a".repeat(51),
                    "Tallinn",
                    "Harjumaa",
                    "10133",
                    "EE");

            AddressValidationResponse response = addressValidationService.validateAddress(request);

            assertFalse(response.valid());
            assertTrue(response.message().contains("Building unit must be between 1 and 50 characters"));
        }

        @Test
        @DisplayName("Should accept partial address with only valid fields (partial validation)")
        void acceptPartialAddressValidation() {
            // Only postal code, municipality, and country provided - should validate and
            // pass
            AddressValidationRequest request = new AddressValidationRequest(
                    null,
                    null,
                    null,
                    "Tallinn",
                    null,
                    "10133",
                    "EE");

            AddressValidationResponse response = addressValidationService.validateAddress(request);

            assertTrue(response.valid(), "Partial address with valid provided fields should pass");
        }
    }
}
