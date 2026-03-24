package kood.eshop.orders.dto;

public record CheckoutResponse(
                OrderDTO order,
                String clientSecret,
                String paymentIntentId) {
        public String getClientSecret() {
                return clientSecret;
        }
}
