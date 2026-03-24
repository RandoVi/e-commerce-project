package kood.eshop.orders.dto;

import java.util.List;

/**
 * Response DTO for address validation endpoint
 */
public record AddressValidationResponse(
        boolean valid,
        String message,
        List<String> suggestions) {

    public static AddressValidationResponse success() {
        return new AddressValidationResponse(true, "Address is valid", List.of());
    }

    public static AddressValidationResponse failure(String message) {
        return new AddressValidationResponse(false, message, List.of());
    }

    public static AddressValidationResponse failure(String message, List<String> suggestions) {
        return new AddressValidationResponse(false, message, suggestions);
    }
}
