package kood.security.auth.dto;

public record UserProfileDTO(
                String email,
                String firstName,
                String lastName,
                String street,
                String houseNumber,
                String buildingUnit,
                String municipality,
                String county,
                String postalCode,
                String country,
                String phone,
                String billingFirstName,
                String billingLastName,
                String billingStreet,
                String billingHouseNumber,
                String billingBuildingUnit,
                String billingMunicipality,
                String billingCounty,
                String billingPostalCode,
                String billingCountry,
                String billingPhone,
                boolean emailVerified) {
}
