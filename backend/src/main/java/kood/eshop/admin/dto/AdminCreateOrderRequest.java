package kood.eshop.admin.dto;

import java.util.List;

public class AdminCreateOrderRequest {
    public String customerEmail;
    public AdminShippingAddressRequest shippingAddress;
    public List<OrderItemRequest> items;
    public String status;

    public static class AdminShippingAddressRequest {
        public String firstName;
        public String lastName;
        public String addressLine1;
        public String addressLine2;
        public String city;
        public String state;
        public String postalCode;
        public String country;
        public String phone;
    }

    public static class OrderItemRequest {
        public Long productId;
        public int quantity;
    }
}
