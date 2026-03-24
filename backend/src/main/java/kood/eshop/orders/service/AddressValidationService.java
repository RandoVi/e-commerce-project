package kood.eshop.orders.service;

import kood.eshop.orders.dto.AddressValidationRequest;
import kood.eshop.orders.dto.AddressValidationResponse;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Service for validating address fields
 * Validates only fields that InAadress widget delivers (Estonian addresses)
 */
@Service
@SuppressWarnings("unused") // Patterns may be used for future enhancements
public class AddressValidationService {

    // Validation regexes
    private static final Pattern NAME_PATTERN = Pattern.compile("^[a-zA-Z\\s\\-'äöüõÄÖÜÕ]{1,100}$");
    private static final Pattern HOUSE_NUMBER_PATTERN = Pattern.compile("^[0-9a-zA-Z/\\-]{1,20}$");
    private static final Pattern POSTAL_CODE_PATTERN = Pattern.compile("^[0-9]{5}$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^[+]?[0-9\\s\\-()]{7,20}$");
    private static final Pattern COUNTRY_CODE_PATTERN = Pattern.compile("^[A-Z]{2}$");

    /**
     * Validates address fields from InAadress widget
     * Supports partial validation - only validates fields that are provided.
     * This allows real-time validation of individual fields during user input.
     * 
     * @param request Address validation request with fields from InAadress
     * @return Validation response with status and any error messages
     */
    public AddressValidationResponse validateAddress(@NonNull AddressValidationRequest request) {
        List<String> errors = new ArrayList<>();

        // Validate street only if provided (not null)
        String street = request.street();
        if (street != null) {
            String trimmed = street.trim();
            if (trimmed.isEmpty()) {
                errors.add("Street name is required");
            } else if (!isValidLength(trimmed, 1, 200)) {
                errors.add("Street name must be between 1 and 200 characters");
            }
        }

        // Validate house number only if provided (not null)
        String houseNumber = request.houseNumber();
        if (houseNumber != null) {
            String trimmed = houseNumber.trim();
            if (trimmed.isEmpty()) {
                errors.add("House number is required");
            } else if (!HOUSE_NUMBER_PATTERN.matcher(trimmed).matches()) {
                errors.add("House number format is invalid");
            }
        }

        // Validate municipality only if provided (not null)
        String municipality = request.municipality();
        if (municipality != null) {
            String trimmed = municipality.trim();
            if (trimmed.isEmpty()) {
                errors.add("Municipality/City is required");
            } else if (!isValidLength(trimmed, 1, 100)) {
                errors.add("Municipality/City must be between 1 and 100 characters");
            }
        }

        // Validate postal code only if provided (not null)
        String postalCode = request.postalCode();
        if (postalCode != null) {
            String trimmed = postalCode.trim();
            if (trimmed.isEmpty()) {
                errors.add("Postal code is required");
            } else if (!POSTAL_CODE_PATTERN.matcher(trimmed).matches()) {
                errors.add("Postal code must be 5 digits");
            }
        }

        // Validate country only if provided (not null)
        String country = request.country();
        if (country != null) {
            String trimmed = country.trim();
            if (trimmed.isEmpty()) {
                errors.add("Country is required");
            } else if (!COUNTRY_CODE_PATTERN.matcher(trimmed).matches()) {
                errors.add("Country must be a 2-letter code (e.g., EE)");
            }
        }

        // Optional fields validation
        String buildingUnit = request.buildingUnit();
        if (buildingUnit != null && !isValidLength(buildingUnit.trim(), 1, 50)) {
            errors.add("Building unit must be between 1 and 50 characters");
        }

        String county = request.county();
        if (county != null && !isValidLength(county.trim(), 1, 100)) {
            errors.add("County/Region must be between 1 and 100 characters");
        }

        if (errors.isEmpty()) {
            return AddressValidationResponse.success();
        } else {
            String errorMessage = String.join("; ", errors);
            return AddressValidationResponse.failure(errorMessage);
        }
    }

    /**
     * Check if string length is within bounds
     */
    private boolean isValidLength(String value, int min, int max) {
        if (value == null) {
            return false;
        }
        int len = value.length();
        return len >= min && len <= max;
    }
}
