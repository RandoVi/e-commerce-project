package kood.eshop.admin.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import kood.eshop.cart.repository.CartItemRepository;
import kood.eshop.orders.repository.OrderItemRepository;
import kood.eshop.orders.repository.OrderRepository;
import kood.eshop.orders.service.OrderService;
import kood.eshop.product.entity.Product;
import kood.eshop.product.entity.ProductImage;
import kood.eshop.product.repository.ProductBrandRepository;
import kood.eshop.product.repository.ProductCategoryRepository;
import kood.eshop.product.repository.ProductRepository;
import kood.eshop.product.repository.ProductTypeRepository;
import kood.eshop.review.repository.ReviewRepository;
import kood.eshop.review.repository.ReviewVoteRepository;
import kood.eshop.upload.service.FileUploadService;
import kood.security.auth.repository.UserRepository;
import kood.security.encryption.EmailHashService;

@ExtendWith(MockitoExtension.class)
class AdminDashboardServiceDeleteProductTest {

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private ProductRepository productRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ReviewRepository reviewRepository;
    @Mock
    private ProductCategoryRepository categoryRepository;
    @Mock
    private ProductBrandRepository brandRepository;
    @Mock
    private ProductTypeRepository typeRepository;
    @Mock
    private OrderService orderService;
    @Mock
    private EmailHashService emailHashService;
    @Mock
    private FileUploadService fileUploadService;
    @Mock
    private CartItemRepository cartItemRepository;
    @Mock
    private OrderItemRepository orderItemRepository;
    @Mock
    private ReviewVoteRepository reviewVoteRepository;

    private AdminDashboardService adminDashboardService;

    @BeforeEach
    void setUp() {
        adminDashboardService = new AdminDashboardService(
                orderRepository,
                productRepository,
                userRepository,
                reviewRepository,
                categoryRepository,
                brandRepository,
                typeRepository,
                orderService,
                emailHashService,
                fileUploadService,
                cartItemRepository,
                orderItemRepository,
                reviewVoteRepository);
    }

    @Test
    @DisplayName("deleteProduct removes dependent data and detaches order history")
    void deleteProduct_removesDependenciesAndDetachesOrderItems() throws Exception {
        Product product = new Product();
        product.setId(42L);
        ProductImage image = new ProductImage();
        image.setImageUrl("/api/files/uploads/product-42.png");
        image.setProduct(product);
        product.setImages(new ArrayList<>());
        product.getImages().add(image);

        when(productRepository.findById(42L)).thenReturn(Optional.of(product));
        when(orderItemRepository.existsByProductId(42L)).thenReturn(true);

        adminDashboardService.deleteProduct(42L);

        verify(reviewVoteRepository).deleteByReviewProductId(42L);
        verify(reviewRepository).deleteByProductId(42L);
        verify(cartItemRepository).deleteByProductId(42L);
        verify(orderItemRepository).clearProductReferenceByProductId(42L);
        verify(productRepository).delete(product);
        verify(fileUploadService).deleteFile("/api/files/uploads/product-42.png");
    }

    @Test
    @DisplayName("deleteProduct skips order-item detachment when no order references exist")
    void deleteProduct_skipsDetachWhenNoOrderReferences() {
        Product product = new Product();
        product.setId(7L);
        product.setImages(new ArrayList<>());

        when(productRepository.findById(7L)).thenReturn(Optional.of(product));
        when(orderItemRepository.existsByProductId(7L)).thenReturn(false);

        adminDashboardService.deleteProduct(7L);

        verify(orderItemRepository, never()).clearProductReferenceByProductId(any(Long.class));
        verify(productRepository).delete(product);
    }

    @Test
    @DisplayName("deleteProduct throws IllegalStateException when product delete fails")
    void deleteProduct_throwsIllegalStateExceptionWhenDeleteFails() {
        Product product = new Product();
        product.setId(99L);
        product.setImages(new ArrayList<>());

        when(productRepository.findById(99L)).thenReturn(Optional.of(product));
        doThrow(new RuntimeException("FK constraint")).when(productRepository).delete(product);

        assertThrows(IllegalStateException.class, () -> adminDashboardService.deleteProduct(99L));
    }

    @Test
    @DisplayName("deleteProduct throws RuntimeException when product does not exist")
    void deleteProduct_throwsWhenProductNotFound() {
        when(productRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class, () -> adminDashboardService.deleteProduct(999L));

        verify(productRepository, never()).delete(any(Product.class));
    }
}
