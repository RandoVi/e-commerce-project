package kood.eshop.orders;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import kood.eshop.cart.entity.Cart;
import kood.eshop.cart.repository.CartRepository;
import kood.eshop.orders.repository.OrderRepository;
import kood.eshop.payment.service.StripePaymentService;
import kood.eshop.product.entity.Product;
import kood.eshop.product.repository.ProductRepository;
import kood.security.auth.entity.UserInfo;
import kood.security.auth.repository.UserRepository;

/**
 * OrderService unit tests.
 * 
 * Note: Full checkout integration tests are in OrderFlowIntegrationTest
 * which covers the complete order lifecycle with transaction management.
 * These mocks test isolated service logic without transaction context.
 */
@ExtendWith(MockitoExtension.class)
public class OrderServiceTest {

	@Mock
	private OrderRepository orderRepository;

	@Mock
	private CartRepository cartRepository;

	@Mock
	private ProductRepository productRepository;

	@Mock
	private UserRepository userRepository;

	@Mock
	private StripePaymentService stripePaymentService;

	private UserInfo testUser;
	private Cart testCart;
	private Product testProduct;

	@BeforeEach
	void setUp() {
		testUser = new UserInfo();
		testUser.setId(1L);
		testUser.setEmail("test@example.com");
		testUser.setName("John Doe");

		testProduct = new Product();
		testProduct.setId(100L);
		testProduct.setName("Test Product");
		testProduct.setPrice(java.math.BigDecimal.valueOf(29.99));
		testProduct.setQuantity(50);

		testCart = new Cart(testUser);
		testCart.setId(1L);
	}

	// Integration tests for OrderService are in OrderFlowIntegrationTest
	// Unit tests for individual methods can be added here
}
