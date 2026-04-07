package kood.eshop.review;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

import java.util.Objects;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import kood.eshop.orders.repository.OrderRepository;
import kood.eshop.product.entity.Product;
import kood.eshop.product.repository.ProductRepository;
import kood.eshop.review.entity.Review;
import kood.eshop.review.moderation.ReviewContentPolicyValidator;
import kood.eshop.review.repository.ReviewRepository;
import kood.eshop.review.repository.ReviewVoteRepository;
import kood.eshop.review.service.ReviewService;
import kood.security.auth.entity.UserInfo;

@SuppressWarnings("null")
@ExtendWith(MockitoExtension.class)
public class ReviewServiceTest {

	@Mock
	private ReviewRepository reviewRepository;

	@Mock
	private ReviewVoteRepository reviewVoteRepository;

	@Mock
	private ProductRepository productRepository;

	@Mock
	private OrderRepository orderRepository;

	@Mock
	private ReviewContentPolicyValidator reviewContentPolicyValidator;

	@InjectMocks
	private ReviewService reviewService;

	private UserInfo testUser;
	private Product testProduct;

	@BeforeEach
	void setUp() {
		testUser = new UserInfo();
		testUser.setId(1L);

		testProduct = new Product();
		testProduct.setId(100L);
	}

	@Test
	void testCreateReview_Success() {
		// Arrange
		when(productRepository.findById(100L)).thenReturn(Optional.of(testProduct));
		when(reviewRepository.findByProductIdAndUserId(100L, 1L)).thenReturn(Optional.empty());
		when(orderRepository.existsByUserIdAndProductIdAndStatusIn(eq(1L), eq(100L), anyList()))
				.thenReturn(true);
		when(reviewContentPolicyValidator.containsForbiddenContent("Great product!")).thenReturn(false);
		when(reviewRepository.save(any(Review.class))).thenAnswer(i -> i.getArgument(0));

		// Act
		Review result = reviewService.createReview(testUser, 100L, 5, "Great product!", false);

		// Assert
		assertNotNull(result);
		assertEquals(5, result.getRating());
		assertTrue(result.isVerifiedPurchase());
		assertFalse(result.isAnonymous());
	}

	@Test
	void testCreateReview_NotPurchased() {
		// Arrange
		lenient().when(productRepository.findById(100L)).thenReturn(Optional.of(testProduct));
		lenient().when(reviewRepository.findByProductIdAndUserId(100L, 1L)).thenReturn(Optional.empty());
		lenient().when(orderRepository.existsByUserIdAndProductIdAndStatusIn(eq(1L), eq(100L), anyList()))
				.thenReturn(false);
		lenient().when(reviewRepository.save(any(Review.class)))
				.thenAnswer(i -> i.getArgument(0));

		// Act & Assert
		RuntimeException ex = assertThrows(RuntimeException.class, () -> {
			reviewService.createReview(testUser, 100L, 5, "Good", false);
		});
		assertEquals("You have not purchased this product or payment has not completed", ex.getMessage());
	}

	@Test
	void testCreateReview_Duplicate() {
		// Arrange
		lenient().when(productRepository.findById(100L)).thenReturn(Optional.of(testProduct));
		lenient().when(reviewRepository.findByProductIdAndUserId(100L, 1L)).thenReturn(Optional.of(new Review()));
		lenient().when(orderRepository.existsByUserIdAndProductIdAndStatusIn(eq(1L), eq(100L), anyList()))
				.thenReturn(true);
		lenient().when(reviewRepository.save(any(Review.class)))
				.thenAnswer(i -> i.getArgument(0));

		// Act & Assert
		assertThrows(RuntimeException.class, () -> {
			reviewService.createReview(testUser, 100L, 5, "Again", false);
		});
		// No unnecessary stubbing here; if you add more stubbing, use lenient if not
		// needed
	}

	@Test
	void testCreateReview_Anonymous() {
		// Arrange
		when(productRepository.findById(100L)).thenReturn(Optional.of(testProduct));
		when(reviewRepository.findByProductIdAndUserId(100L, 1L)).thenReturn(Optional.empty());
		when(orderRepository.existsByUserIdAndProductIdAndStatusIn(eq(1L), eq(100L), anyList()))
				.thenReturn(true);
		when(reviewContentPolicyValidator.containsForbiddenContent("Good product")).thenReturn(false);
		when(reviewRepository.save(any(Review.class))).thenAnswer(i -> i.getArgument(0));

		// Act
		Review result = reviewService.createReview(testUser, 100L, 4, "Good product", true);

		// Assert
		assertNotNull(result);
		assertEquals(4, result.getRating());
		assertTrue(result.isVerifiedPurchase());
		assertTrue(result.isAnonymous());
	}

	@Test
	void testCreateReview_ForbiddenContentBlocked() {
		when(productRepository.findById(100L)).thenReturn(Optional.of(testProduct));
		when(reviewRepository.findByProductIdAndUserId(100L, 1L)).thenReturn(Optional.empty());
		when(orderRepository.existsByUserIdAndProductIdAndStatusIn(eq(1L), eq(100L), anyList()))
				.thenReturn(true);
		when(reviewContentPolicyValidator.containsForbiddenContent("go back to your country")).thenReturn(true);

		RuntimeException ex = assertThrows(RuntimeException.class,
				() -> reviewService.createReview(testUser, 100L, 4, "go back to your country", false));

		assertEquals("Review contains disallowed content. Please revise your text.", ex.getMessage());
		verify(reviewRepository, never()).save(any(Review.class));
	}

	@Test
	void testDeleteReview() {
		// Arrange
		Review review = new Review();
		review.setId(1L);
		review.setProduct(testProduct);
		when(reviewRepository.findById(1L)).thenReturn(Optional.of(review));
		when(productRepository.findById(100L)).thenReturn(Optional.of(testProduct));
		when(reviewRepository.calculateAverageRating(100L)).thenReturn(3.5);
		when(reviewRepository.countApprovedByProductId(100L)).thenReturn(5L);

		// Act
		reviewService.deleteReview(1L);

		// Assert
		verify(reviewRepository, times(1)).deleteById(1L);
		verify(productRepository, times(1)).save(Objects.requireNonNull(testProduct));
		assertEquals(3.5, testProduct.getRating());
		assertEquals(5, testProduct.getReviewCount());
	}

	@Test
	void testVoteHelpful() {
		// Arrange
		Review review = new Review();
		review.setId(1L);
		UserInfo user = new UserInfo();
		user.setId(100L);
		when(reviewRepository.findById(1L)).thenReturn(Optional.of(review));
		when(reviewVoteRepository.findByReviewIdAndUserId(1L, 100L)).thenReturn(Optional.empty());

		// Act
		reviewService.voteHelpful(1L, user);

		// Assert
		verify(reviewRepository, times(1)).save(review);
		assertEquals(1, review.getHelpfulVotes());
	}

	@Test
	void testVoteUnhelpful() {
		// Arrange
		Review review = new Review();
		review.setId(1L);
		UserInfo user = new UserInfo();
		user.setId(100L);
		when(reviewRepository.findById(1L)).thenReturn(Optional.of(review));
		when(reviewVoteRepository.findByReviewIdAndUserId(1L, 100L)).thenReturn(Optional.empty());

		// Act
		reviewService.voteUnhelpful(1L, user);

		// Assert
		verify(reviewRepository, times(1)).save(review);
		assertEquals(1, review.getUnhelpfulVotes());
	}
}
