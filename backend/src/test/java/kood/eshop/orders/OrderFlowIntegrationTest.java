package kood.eshop.orders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.ObjectMapper;

import kood.eshop.orders.controller.OrderController;
import kood.eshop.orders.dto.CheckoutRequest;
import kood.eshop.orders.dto.OrderDTO;
import kood.eshop.orders.dto.ShippingAddressDTO;
import kood.eshop.orders.entity.OrderStatus;
import kood.eshop.orders.entity.ShippingAddress;
import kood.eshop.orders.service.OrderService;
import kood.eshop.orders.dto.CheckoutResponse;
import kood.security.auth.repository.UserRepository;
import kood.security.auth.service.JwtService;
import kood.security.ratelimit.RateLimitingService;
import kood.security.ratelimit.RateLimitService;

@SuppressWarnings("null")
@WebMvcTest(OrderController.class)
@AutoConfigureMockMvc(addFilters = false)
public class OrderFlowIntegrationTest {

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private ObjectMapper objectMapper;

        @MockitoBean
        private OrderService orderService;

        @MockitoBean
        private JwtService jwtService;

        @MockitoBean
        private UserRepository userRepository;

        @MockitoBean
        private RateLimitingService rateLimitingService;

        @MockitoBean
        private RateLimitService rateLimitService;

        @Test
        @DisplayName("Should initiate checkout successfully")
        @WithMockUser
        void initiateCheckout_Success() throws Exception {
                CheckoutRequest request = new CheckoutRequest();
                request.setCartId(1L);
                request.setGuestEmail("test@example.com");
                request.setCustomerNotes("Leave at door");
                request.setSameAsShipping(false);
                ShippingAddress shippingAddress = new ShippingAddress(
                                "John", "Doe", "123 Main St", "Apt 1", "City", "State", "12345", "Country",
                                "1234567890");
                ShippingAddress billingAddress = new ShippingAddress(
                                "Jane", "Doe", "456 Side St", "Apt 2", "Town", "Province", "67890", "Country",
                                "0987654321");
                request.setShippingAddress(shippingAddress);
                request.setBillingAddress(billingAddress);

                OrderDTO orderDTO = new OrderDTO(
                                1L,
                                "order_123",
                                OrderStatus.PENDING,
                                List.of(),
                                BigDecimal.ZERO,
                                BigDecimal.ZERO,
                                BigDecimal.ZERO,
                                BigDecimal.ZERO,
                                0,
                                new ShippingAddressDTO("John", "Doe", "123 Main St", "", "Apt 1",
                                                "City", "State",
                                                "12345", "Country", "1234567890"),
                                new ShippingAddressDTO("Jane", "Doe", "456 Side St", "", "Apt 2",
                                                "Town", "Province",
                                                "67890", "Country", "0987654321"),
                                null,
                                null,
                                null,
                                null,
                                java.time.Instant.now(),
                                null,
                                null,
                                null);
                CheckoutResponse response = new CheckoutResponse(orderDTO, "client_secret_123", "pi_123");

                when(orderService.initiateCheckout(any(CheckoutRequest.class), any())).thenReturn(response);

                mockMvc.perform(post("/api/orders/checkout")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(Objects.requireNonNull(objectMapper.writeValueAsString(request))))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.clientSecret").value("client_secret_123"))
                                .andExpect(jsonPath("$.order.orderNumber").value("order_123"));
        }

        @Test
        @DisplayName("Should confirm payment successfully")
        void confirmPayment_Success() throws Exception {
                OrderDTO orderDTO = new OrderDTO(
                                1L,
                                "ORDER-123",
                                kood.eshop.orders.entity.OrderStatus.PAID,
                                List.of(),
                                java.math.BigDecimal.ZERO,
                                java.math.BigDecimal.ZERO,
                                java.math.BigDecimal.ZERO,
                                java.math.BigDecimal.ZERO,
                                0,
                                new kood.eshop.orders.dto.ShippingAddressDTO("John", "Doe", "123 Main St", "", "Apt 1",
                                                "City", "State",
                                                "12345", "Country", "1234567890"),
                                new kood.eshop.orders.dto.ShippingAddressDTO("Jane", "Doe", "456 Side St", "", "Apt 2",
                                                "Town", "Province",
                                                "67890", "Country", "0987654321"),
                                null,
                                null,
                                null,
                                null,
                                java.time.Instant.now(),
                                null,
                                null,
                                null);

                when(orderService.confirmPayment("pi_123")).thenReturn(orderDTO);

                mockMvc.perform(post("/api/orders/confirm-payment")
                                .param("paymentIntentId", "pi_123"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.orderNumber").value("ORDER-123"))
                                .andExpect(jsonPath("$.status").value("PAID"));
        }

        @Test
        @DisplayName("Should get order by ID")
        @WithMockUser
        void getOrderById_Success() throws Exception {
                OrderDTO orderDTO = new OrderDTO(
                                1L,
                                "ORDER-123",
                                kood.eshop.orders.entity.OrderStatus.PENDING,
                                List.of(),
                                java.math.BigDecimal.ZERO,
                                java.math.BigDecimal.ZERO,
                                java.math.BigDecimal.ZERO,
                                java.math.BigDecimal.ZERO,
                                0,
                                new kood.eshop.orders.dto.ShippingAddressDTO("John", "Doe", "123 Main St", "", "Apt 1",
                                                "City", "State",
                                                "12345", "Country", "1234567890"),
                                new kood.eshop.orders.dto.ShippingAddressDTO("Jane", "Doe", "456 Side St", "", "Apt 2",
                                                "Town", "Province",
                                                "67890", "Country", "0987654321"),
                                null,
                                null,
                                null,
                                null,
                                java.time.Instant.now(),
                                null,
                                null,
                                null);

                when(orderService.getOrderById(1L)).thenReturn(orderDTO);

                mockMvc.perform(get("/api/orders/1"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.orderNumber").value("ORDER-123"));
        }

        @Test
        @DisplayName("Should get order by number (Guest)")
        void getOrderByNumber_Success() throws Exception {
                OrderDTO orderDTO = new OrderDTO(
                                1L,
                                "ORDER-123",
                                kood.eshop.orders.entity.OrderStatus.PENDING,
                                List.of(),
                                java.math.BigDecimal.ZERO,
                                java.math.BigDecimal.ZERO,
                                java.math.BigDecimal.ZERO,
                                java.math.BigDecimal.ZERO,
                                0,
                                new kood.eshop.orders.dto.ShippingAddressDTO("John", "Doe", "123 Main St", "", "Apt 1",
                                                "City", "State",
                                                "12345", "Country", "1234567890"),
                                new kood.eshop.orders.dto.ShippingAddressDTO("Jane", "Doe", "456 Side St", "", "Apt 2",
                                                "Town", "Province",
                                                "67890", "Country", "0987654321"),
                                null,
                                null,
                                null,
                                null,
                                java.time.Instant.now(),
                                null,
                                null,
                                null);

                when(orderService.getOrderByNumber("ORDER-123")).thenReturn(orderDTO);

                mockMvc.perform(get("/api/orders/number/ORDER-123"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.orderNumber").value("ORDER-123"));
        }
}
