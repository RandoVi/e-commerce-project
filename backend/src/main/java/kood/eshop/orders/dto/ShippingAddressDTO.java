package kood.eshop.orders.dto;

/**
 * Shipping Address DTO for API responses and requests
 */
public record ShippingAddressDTO(
                String firstName,
                String lastName,
                String street,
                String houseNumber,
                String buildingUnit,
                String municipality,
                String county,
                String postalCode,
                String country,
                String phone) {
}
