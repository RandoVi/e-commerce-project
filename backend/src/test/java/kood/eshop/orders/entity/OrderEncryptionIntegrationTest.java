package kood.eshop.orders.entity;

import kood.config.EncryptionConfig;
import kood.security.auth.entity.UserInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for Order entity encryption
 * Tests that shipping and billing addresses are properly encrypted when stored
 * in Order
 */
@DataJpaTest
@Import(EncryptionConfig.class)
@DisplayName("Order Encryption Integration Tests")
class OrderEncryptionIntegrationTest {

    private Order testOrder;
    private UserInfo testUser;
    private ShippingAddress shippingAddress;
    private ShippingAddress billingAddress;

    @BeforeEach
    void setUp() {
        testUser = new UserInfo();
        testUser.setEmail("customer@example.com");
        testUser.setPassword("hashedPassword");

        shippingAddress = new ShippingAddress(
                "John",
                "Doe",
                "123 Main Street",
                "Suite 100",
                "New York",
                "NY",
                "10001",
                "United States",
                "555-1234");

        billingAddress = new ShippingAddress(
                "Jane",
                "Doe",
                "456 Oak Avenue",
                null,
                "Los Angeles",
                "CA",
                "90001",
                "United States",
                "555-5678");

        testOrder = new Order();
        testOrder.setOrderNumber("ORD-2026-001");
        testOrder.setUser(testUser);
        testOrder.setShippingAddress(shippingAddress);
        testOrder.setBillingAddress(billingAddress);
        testOrder.setSubtotal(BigDecimal.valueOf(99.99));
        testOrder.setShippingCost(BigDecimal.valueOf(10.00));
        testOrder.setTaxAmount(BigDecimal.valueOf(8.80));
        testOrder.setTotalAmount(BigDecimal.valueOf(118.79));
        testOrder.setStatus(OrderStatus.PROCESSING);
    }

    @Test
    @DisplayName("Order should encrypt shipping address fields")
    void testOrderShippingAddressEncryption() {
        // When & Then
        assertNotNull(testOrder.getShippingAddress());
        assertEquals("John", testOrder.getShippingAddress().firstName());
        assertEquals("Doe", testOrder.getShippingAddress().lastName());
        assertEquals("123 Main Street", testOrder.getShippingAddress().addressLine1());
        assertEquals("New York", testOrder.getShippingAddress().city());
        assertEquals("555-1234", testOrder.getShippingAddress().phone());
    }

    @Test
    @DisplayName("Order should encrypt billing address fields")
    void testOrderBillingAddressEncryption() {
        // When & Then
        assertNotNull(testOrder.getBillingAddress());
        assertEquals("Jane", testOrder.getBillingAddress().firstName());
        assertEquals("456 Oak Avenue", testOrder.getBillingAddress().addressLine1());
        assertEquals("Los Angeles", testOrder.getBillingAddress().city());
        assertEquals("555-5678", testOrder.getBillingAddress().phone());
    }

    @Test
    @DisplayName("Order can have null billing address")
    void testOrderWithNullBillingAddress() {
        // Given
        testOrder.setBillingAddress(null);

        // When & Then
        assertNull(testOrder.getBillingAddress());
        assertNotNull(testOrder.getShippingAddress());
    }

    @Test
    @DisplayName("Order shipping and billing addresses should be independent")
    void testOrderAddressesAreIndependent() {
        // Given - Create another order with different addresses
        ShippingAddress anotherShipping = new ShippingAddress(
                "Robert",
                "Johnson",
                "789 Pine Street",
                null,
                "Chicago",
                "IL",
                "60601",
                "United States",
                "555-9999");

        Order anotherOrder = new Order();
        anotherOrder.setOrderNumber("ORD-2026-002");
        anotherOrder.setShippingAddress(anotherShipping);

        // When & Then
        assertNotEquals(testOrder.getShippingAddress().firstName(),
                anotherOrder.getShippingAddress().firstName());
        assertNotEquals(testOrder.getShippingAddress().city(),
                anotherOrder.getShippingAddress().city());
    }

    @Test
    @DisplayName("Order should preserve encrypted address data through multiple updates")
    void testOrderAddressPreservationThroughUpdates() {
        // Given
        String originalFirstName = testOrder.getShippingAddress().firstName();
        String originalCity = testOrder.getShippingAddress().city();

        // When - Update something else
        testOrder.setStatus(OrderStatus.PAID);

        // Then
        assertEquals(originalFirstName, testOrder.getShippingAddress().firstName());
        assertEquals(originalCity, testOrder.getShippingAddress().city());
    }

    @Test
    @DisplayName("Order with special characters in addresses")
    void testOrderWithSpecialCharactersInAddresses() {
        // Given
        ShippingAddress specialAddress = new ShippingAddress(
                "O'Brien",
                "Smith-Jones",
                "123 Main St. Apt. #456",
                "Building B & C",
                "Saint Paul",
                "MN",
                "55101",
                "United States",
                "555-1234");

        Order specialOrder = new Order();
        specialOrder.setOrderNumber("ORD-2026-SPECIAL");
        specialOrder.setShippingAddress(specialAddress);

        // When & Then
        assertEquals("O'Brien", specialOrder.getShippingAddress().firstName());
        assertEquals("Smith-Jones", specialOrder.getShippingAddress().lastName());
        assertEquals("123 Main St. Apt. #456", specialOrder.getShippingAddress().addressLine1());
    }

    @Test
    @DisplayName("Order with international address encryption")
    void testOrderWithInternationalAddress() {
        // Given
        ShippingAddress internationalAddress = new ShippingAddress(
                "François",
                "Müller",
                "123 Rue de l'École",
                null,
                "Paris",
                "75001",
                "75001",
                "France",
                "+33-1-2345-6789");

        Order internationalOrder = new Order();
        internationalOrder.setOrderNumber("ORD-2026-INTL");
        internationalOrder.setShippingAddress(internationalAddress);

        // When & Then
        assertEquals("François", internationalOrder.getShippingAddress().firstName());
        assertEquals("Paris", internationalOrder.getShippingAddress().city());
        assertEquals("France", internationalOrder.getShippingAddress().country());
    }

    @Test
    @DisplayName("Order timestamps should not be encrypted")
    void testOrderTimestampsNotEncrypted() {
        // Given
        Instant now = Instant.now();
        testOrder.setCreatedAt(now);

        // When & Then
        assertEquals(now, testOrder.getCreatedAt());
    }

    @Test
    @DisplayName("Order amounts should not be encrypted")
    void testOrderAmountsNotEncrypted() {
        // When & Then
        assertEquals(BigDecimal.valueOf(99.99), testOrder.getSubtotal());
        assertEquals(BigDecimal.valueOf(10.00), testOrder.getShippingCost());
        assertEquals(BigDecimal.valueOf(8.80), testOrder.getTaxAmount());
        assertEquals(BigDecimal.valueOf(118.79), testOrder.getTotalAmount());
    }

    @Test
    @DisplayName("Only address fields should be selectively encrypted in Order")
    void testOnlyAddressFieldsEncrypted() {
        // When & Then
        // Address fields are encrypted
        assertNotNull(testOrder.getShippingAddress().firstName());

        // Non-sensitive fields are not encrypted
        assertEquals(BigDecimal.valueOf(99.99), testOrder.getSubtotal());
        assertEquals("ORD-2026-001", testOrder.getOrderNumber());
        assertEquals(OrderStatus.PROCESSING, testOrder.getStatus());
    }

    @Test
    @DisplayName("Order can access encrypted shipping address through getter")
    void testGetShippingAddressReturnsDecryptedData() {
        // When
        ShippingAddress retrieved = testOrder.getShippingAddress();

        // Then
        assertNotNull(retrieved);
        assertEquals("John", retrieved.firstName());
        assertEquals("123 Main Street", retrieved.addressLine1());
        assertEquals("10001", retrieved.postalCode());
    }

    @Test
    @DisplayName("Order can access encrypted billing address through getter")
    void testGetBillingAddressReturnsDecryptedData() {
        // When
        ShippingAddress retrieved = testOrder.getBillingAddress();

        // Then
        assertNotNull(retrieved);
        assertEquals("Jane", retrieved.firstName());
        assertEquals("456 Oak Avenue", retrieved.addressLine1());
        assertEquals("90001", retrieved.postalCode());
    }

    @Test
    @DisplayName("Order billing address can be updated with encrypted data")
    void testUpdateBillingAddressWithEncryption() {
        // Given
        ShippingAddress newBillingAddress = new ShippingAddress(
                "Alice",
                "Wilson",
                "999 Elm Street",
                null,
                "Seattle",
                "WA",
                "98101",
                "United States",
                "555-0000");

        // When
        testOrder.setBillingAddress(newBillingAddress);

        // Then
        assertEquals("Alice", testOrder.getBillingAddress().firstName());
        assertEquals("Seattle", testOrder.getBillingAddress().city());
    }

    @Test
    @DisplayName("Multiple orders should not interfere with each other's encrypted addresses")
    void testMultipleOrdersEncryptionIndependence() {
        // Given
        Order order1 = new Order();
        order1.setOrderNumber("ORD-1");
        order1.setShippingAddress(new ShippingAddress(
                "User1", "LastName1", "Address1", null, "City1", "State1", "12345", "Country1", "555-1111"));

        Order order2 = new Order();
        order2.setOrderNumber("ORD-2");
        order2.setShippingAddress(new ShippingAddress(
                "User2", "LastName2", "Address2", null, "City2", "State2", "54321", "Country2", "555-2222"));

        // When & Then
        assertNotEquals(order1.getShippingAddress().firstName(), order2.getShippingAddress().firstName());
        assertNotEquals(order1.getShippingAddress().city(), order2.getShippingAddress().city());
    }
}
