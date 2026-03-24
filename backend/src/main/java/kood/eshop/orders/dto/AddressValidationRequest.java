package kood.eshop.orders.dto;

import org.springframework.lang.Nullable;

/**
 * Request DTO for address validation endpoint
 * Fields match what InAadress widget delivers
 * All fields are nullable to support partial address validation
 */
public record AddressValidationRequest(
        @Nullable String street,
        @Nullable String houseNumber,
        @Nullable String buildingUnit,
        @Nullable String municipality,
        @Nullable String county,
        @Nullable String postalCode,
        @Nullable String country) {
}
