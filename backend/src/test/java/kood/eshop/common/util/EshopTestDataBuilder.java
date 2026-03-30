package kood.eshop.common.util;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

import kood.eshop.cart.entity.Cart;
import kood.eshop.cart.entity.CartItem;
import kood.eshop.orders.entity.Order;
import kood.eshop.orders.entity.OrderItem;
import kood.eshop.orders.entity.OrderStatus;
import kood.eshop.orders.entity.ShippingAddress;
import kood.eshop.product.entity.Product;
import kood.eshop.product.entity.ProductBrand;
import kood.eshop.product.entity.ProductCategory;
import kood.eshop.product.entity.ProductType;
import kood.security.auth.entity.UserInfo;

/**
 * Builder class for creating e-shop test data objects
 */
public class EshopTestDataBuilder {

    public static class ProductBuilder {
        private Long id = 1L;
        private String name = "Test Product";
        private String description = "Test product description";
        private BigDecimal price = new BigDecimal("99.99");
        private Integer quantity = 100;
        private Integer reservedQuantity = 0;
        private String sku = "TEST-SKU-001";
        private Double rating = 4.5;
        private Integer reviewCount = 10;
        private Instant createdAt = Instant.now();
        private ProductBrand brand = null;
        private ProductCategory category = null;
        private Set<ProductType> types = new HashSet<>();

        public ProductBuilder withId(Long id) {
            this.id = id;
            return this;
        }

        public ProductBuilder withName(String name) {
            this.name = name;
            return this;
        }

        public ProductBuilder withDescription(String description) {
            this.description = description;
            return this;
        }

        public ProductBuilder withPrice(BigDecimal price) {
            this.price = price;
            return this;
        }

        public ProductBuilder withQuantity(Integer quantity) {
            this.quantity = quantity;
            return this;
        }

        public ProductBuilder withSku(String sku) {
            this.sku = sku;
            return this;
        }

        public ProductBuilder withRating(Double rating) {
            this.rating = rating;
            return this;
        }

        public ProductBuilder withReviewCount(Integer reviewCount) {
            this.reviewCount = reviewCount;
            return this;
        }

        public ProductBuilder withBrand(ProductBrand brand) {
            this.brand = brand;
            return this;
        }

        public ProductBuilder withCategory(ProductCategory category) {
            this.category = category;
            return this;
        }

        public ProductBuilder withProductType(ProductType type) {
            this.types.add(type);
            return this;
        }

        public Product build() {
            Product product = new Product();
            product.setId(id);
            product.setName(name);
            product.setDescription(description);
            product.setPrice(price);
            product.setQuantity(quantity);
            product.setReservedQuantity(reservedQuantity);
            product.setSku(sku);
            product.setRating(rating);
            product.setReviewCount(reviewCount);
            product.setCreatedAt(createdAt);
            product.setProductBrand(brand);
            product.setProductCategory(category);
            product.setProductTypes(types);
            return product;
        }
    }

    public static class ProductCategoryBuilder {
        private Long id = 1L;
        private String name = "Electronics";
        private String slug = "electronics";

        public ProductCategoryBuilder withId(Long id) {
            this.id = id;
            return this;
        }

        public ProductCategoryBuilder withName(String name) {
            this.name = name;
            return this;
        }

        public ProductCategoryBuilder withSlug(String slug) {
            this.slug = slug;
            return this;
        }

        public ProductCategory build() {
            ProductCategory category = new ProductCategory();
            category.setId(id);
            category.setName(name);
            category.setSlug(slug);
            return category;
        }
    }

    public static class ProductBrandBuilder {
        private Long id = 1L;
        private String name = "Test Brand";

        public ProductBrandBuilder withId(Long id) {
            this.id = id;
            return this;
        }

        public ProductBrandBuilder withName(String name) {
            this.name = name;
            return this;
        }

        public ProductBrand build() {
            ProductBrand brand = new ProductBrand();
            brand.setId(id);
            brand.setName(name);
            return brand;
        }
    }

    public static class ProductTypeBuilder {
        private Long id = 1L;
        private String name = "Laptop";

        public ProductTypeBuilder withId(Long id) {
            this.id = id;
            return this;
        }

        public ProductTypeBuilder withName(String name) {
            this.name = name;
            return this;
        }

        public ProductType build() {
            ProductType type = new ProductType();
            type.setId(id);
            type.setName(name);
            return type;
        }
    }

    public static class CartBuilder {
        private Long id = 1L;
        private String sessionId = "test-session-123";
        private UserInfo user = null;
        private Instant createdAt = Instant.now();
        private Instant updatedAt = Instant.now();

        public CartBuilder withId(Long id) {
            this.id = id;
            return this;
        }

        public CartBuilder withSessionId(String sessionId) {
            this.sessionId = sessionId;
            return this;
        }

        public CartBuilder withUser(UserInfo user) {
            this.user = user;
            this.sessionId = null;
            return this;
        }

        public CartBuilder withCreatedAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public Cart build() {
            Cart cart = new Cart();
            cart.setId(id);
            cart.setSessionId(sessionId);
            cart.setUser(user);
            cart.setCreatedAt(createdAt);
            cart.setUpdatedAt(updatedAt);
            return cart;
        }
    }

    public static class CartItemBuilder {
        private Long id = 1L;
        private Cart cart = null;
        private Product product = null;
        private int quantity = 1;
        private BigDecimal unitPrice = new BigDecimal("99.99");
        private Instant addedAt = Instant.now();

        public CartItemBuilder withId(Long id) {
            this.id = id;
            return this;
        }

        public CartItemBuilder withCart(Cart cart) {
            this.cart = cart;
            return this;
        }

        public CartItemBuilder withProduct(Product product) {
            this.product = product;
            if (product != null && product.getPrice() != null) {
                this.unitPrice = product.getPrice();
            }
            return this;
        }

        public CartItemBuilder withQuantity(int quantity) {
            this.quantity = quantity;
            return this;
        }

        public CartItemBuilder withUnitPrice(BigDecimal unitPrice) {
            this.unitPrice = unitPrice;
            return this;
        }

        public CartItem build() {
            CartItem cartItem = new CartItem();
            cartItem.setId(id);
            cartItem.setCart(cart);
            cartItem.setProduct(product);
            cartItem.setQuantity(quantity);
            cartItem.setUnitPrice(unitPrice);
            cartItem.setAddedAt(addedAt);
            return cartItem;
        }
    }

    public static class OrderBuilder {
        private Long id = 1L;
        private String orderNumber = "ORD-12345";
        private UserInfo user = null;
        private String guestEmail = "guest@example.com";
        private OrderStatus status = OrderStatus.PROCESSING;
        private BigDecimal subtotal = new BigDecimal("99.99");
        private BigDecimal shippingCost = new BigDecimal("10.00");
        private BigDecimal taxAmount = new BigDecimal("9.99");
        private BigDecimal totalAmount = new BigDecimal("119.98");
        private ShippingAddress shippingAddress = null;
        private ShippingAddress billingAddress = null;
        private Instant createdAt = Instant.now();

        public OrderBuilder withId(Long id) {
            this.id = id;
            return this;
        }

        public OrderBuilder withOrderNumber(String orderNumber) {
            this.orderNumber = orderNumber;
            return this;
        }

        public OrderBuilder withUser(UserInfo user) {
            this.user = user;
            return this;
        }

        public OrderBuilder withGuestEmail(String guestEmail) {
            this.guestEmail = guestEmail;
            return this;
        }

        public OrderBuilder withStatus(OrderStatus status) {
            this.status = status;
            return this;
        }

        public OrderBuilder withSubtotal(BigDecimal subtotal) {
            this.subtotal = subtotal;
            return this;
        }

        public OrderBuilder withShippingCost(BigDecimal shippingCost) {
            this.shippingCost = shippingCost;
            return this;
        }

        public OrderBuilder withTaxAmount(BigDecimal taxAmount) {
            this.taxAmount = taxAmount;
            return this;
        }

        public OrderBuilder withTotalAmount(BigDecimal totalAmount) {
            this.totalAmount = totalAmount;
            return this;
        }

        public OrderBuilder withShippingAddress(ShippingAddress address) {
            this.shippingAddress = address;
            return this;
        }

        public OrderBuilder withBillingAddress(ShippingAddress address) {
            this.billingAddress = address;
            return this;
        }

        public Order build() {
            Order order = new Order();
            order.setId(id);
            order.setOrderNumber(orderNumber);
            order.setUser(user);
            order.setGuestEmail(guestEmail);
            order.setStatus(status);
            order.setSubtotal(subtotal);
            order.setShippingCost(shippingCost);
            order.setTaxAmount(taxAmount);
            order.setTotalAmount(totalAmount);
            order.setShippingAddress(shippingAddress);
            order.setBillingAddress(billingAddress);
            order.setCreatedAt(createdAt);
            return order;
        }
    }

    public static class OrderItemBuilder {
        private Long id = 1L;
        private Order order = null;
        private Product product = null;
        private int quantity = 1;
        private BigDecimal unitPrice = new BigDecimal("99.99");

        public OrderItemBuilder withId(Long id) {
            this.id = id;
            return this;
        }

        public OrderItemBuilder withOrder(Order order) {
            this.order = order;
            return this;
        }

        public OrderItemBuilder withProduct(Product product) {
            this.product = product;
            if (product != null && product.getPrice() != null) {
                this.unitPrice = product.getPrice();
            }
            return this;
        }

        public OrderItemBuilder withQuantity(int quantity) {
            this.quantity = quantity;
            return this;
        }

        public OrderItemBuilder withPriceAtPurchase(BigDecimal unitPrice) {
            this.unitPrice = unitPrice;
            return this;
        }

        public OrderItem build() {
            OrderItem orderItem = new OrderItem();
            orderItem.setId(id);
            orderItem.setOrder(order);
            orderItem.setProduct(product);
            orderItem.setQuantity(quantity);
            orderItem.setUnitPrice(unitPrice);
            if (product != null) {
                orderItem.setProductName(product.getName());
                orderItem.setProductSku(product.getSku());
            }
            return orderItem;
        }
    }

    public static class ShippingAddressBuilder {
        private String firstName = "John";
        private String lastName = "Doe";
        private String addressLine1 = "123 Main St";
        private String addressLine2 = "Apt 1";
        private String city = "New York";
        private String state = "NY";
        private String postalCode = "10001";
        private String country = "USA";
        private String phone = "2125551234";

        public ShippingAddressBuilder withFirstName(String firstName) {
            this.firstName = firstName;
            return this;
        }

        public ShippingAddressBuilder withLastName(String lastName) {
            this.lastName = lastName;
            return this;
        }

        public ShippingAddressBuilder withAddressLine1(String addressLine1) {
            this.addressLine1 = addressLine1;
            return this;
        }

        public ShippingAddressBuilder withAddressLine2(String addressLine2) {
            this.addressLine2 = addressLine2;
            return this;
        }

        public ShippingAddressBuilder withCity(String city) {
            this.city = city;
            return this;
        }

        public ShippingAddressBuilder withState(String state) {
            this.state = state;
            return this;
        }

        public ShippingAddressBuilder withPostalCode(String postalCode) {
            this.postalCode = postalCode;
            return this;
        }

        public ShippingAddressBuilder withCountry(String country) {
            this.country = country;
            return this;
        }

        public ShippingAddressBuilder withPhone(String phone) {
            this.phone = phone;
            return this;
        }

        public ShippingAddress build() {
            return new ShippingAddress(firstName, lastName, addressLine1, addressLine2,
                    city, state, postalCode, country, phone);
        }
    }

    // Static factory methods for convenience
    public static ProductBuilder product() {
        return new ProductBuilder();
    }

    public static ProductCategoryBuilder category() {
        return new ProductCategoryBuilder();
    }

    public static ProductBrandBuilder brand() {
        return new ProductBrandBuilder();
    }

    public static ProductTypeBuilder type() {
        return new ProductTypeBuilder();
    }

    public static CartBuilder cart() {
        return new CartBuilder();
    }

    public static CartItemBuilder cartItem() {
        return new CartItemBuilder();
    }

    public static OrderBuilder order() {
        return new OrderBuilder();
    }

    public static OrderItemBuilder orderItem() {
        return new OrderItemBuilder();
    }

    public static ShippingAddressBuilder shippingAddress() {
        return new ShippingAddressBuilder();
    }

    public static Product defaultProduct() {
        return product().build();
    }

    public static ProductCategory defaultCategory() {
        return category().build();
    }

    public static Cart defaultCart() {
        return cart().build();
    }

    public static Order defaultOrder() {
        return order().build();
    }

    public static ShippingAddress defaultShippingAddress() {
        return shippingAddress().build();
    }
}
