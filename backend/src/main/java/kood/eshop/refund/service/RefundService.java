package kood.eshop.refund.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.stripe.Stripe;
import com.stripe.exception.StripeException;
import com.stripe.model.Refund;
import com.stripe.param.RefundCreateParams;

import kood.eshop.orders.entity.Order;
import kood.eshop.orders.entity.OrderStatus;
import kood.eshop.orders.repository.OrderRepository;
import kood.eshop.payment.entity.PaymentTransaction;
import kood.eshop.refund.entity.RefundReason;
import kood.eshop.refund.repository.RefundRepository;

@Service
public class RefundService {

	@Autowired
	private RefundRepository refundRepository;

	@Autowired
	private OrderRepository orderRepository;

	@Value("${stripe.secret.key}")
	private String stripeSecretKey;

	/**
	 * Process a refund for an order
	 */
	@Transactional
	public kood.eshop.refund.entity.Refund processRefund(Long orderId, RefundReason reason, String notes) {
		Order order = orderRepository.findById(Objects.requireNonNull(orderId))
				.orElseThrow(() -> new RuntimeException("Order not found"));

		// Check if refund already exists first (most specific error)
		if (refundRepository.existsByOrderId(orderId)) {
			throw new RuntimeException("Refund already exists for this order");
		}

		// Then validate other refund eligibility rules
		if (!isRefundEligibleExcludingExistingRefund(order)) {
			throw new RuntimeException("Order is not eligible for refund");
		}

		// Create refund entity (Separate from stripe model)
		kood.eshop.refund.entity.Refund refund = new kood.eshop.refund.entity.Refund(
				order, order.getTotalAmount(), reason, notes);
		refundRepository.save(refund);

		// Process Stripe refund
		try {
			Stripe.apiKey = stripeSecretKey;

			// Get payment intent ID from order's payment transaction
			PaymentTransaction payment = order.getPaymentTransaction();
			if (payment == null || payment.getTransactionId() == null) {
				throw new RuntimeException("No payment transaction found for order");
			}

			RefundCreateParams params = RefundCreateParams.builder()
					.setPaymentIntent(payment.getTransactionId())
					.setAmount(order.getTotalAmount().multiply(new BigDecimal("100")).longValue()) // Convert to cents
					.setReason(RefundCreateParams.Reason.REQUESTED_BY_CUSTOMER)
					.build();

			Refund stripeRefund = Refund.create(params);

			// Update refund with Stripe ID
			refund.markAsProcessed(stripeRefund.getId());
			refundRepository.save(refund);

			// Update order status
			order.setStatus(OrderStatus.REFUNDED);
			orderRepository.save(order);

			return refund;
		} catch (StripeException e) {
			refund.markAsFailed();
			refundRepository.save(refund);
			throw new RuntimeException("Stripe refund failed: " + e.getMessage());
		}
	}

	/**
	 * Check if order is eligible for refund (excluding existing refund check)
	 * - Order must be DELIVERED or SHIPPED
	 * - Within 30 days of delivery
	 */
	private boolean isRefundEligibleExcludingExistingRefund(Order order) {
		if (order.getStatus() != OrderStatus.DELIVERED && order.getStatus() != OrderStatus.SHIPPED) {
			return false;
		}

		// Check if within 30-day window
		Instant thirtyDaysAgo = Instant.now().minus(30, ChronoUnit.DAYS);
		if (order.getCreatedAt().isBefore(thirtyDaysAgo)) {
			return false;
		}

		return true;
	}

	/**
	 * Check if order is eligible for refund
	 * - Order must be DELIVERED or SHIPPED
	 * - Within 30 days of delivery
	 * - No existing refund
	 */
	public boolean isRefundEligible(Order order) {
		if (!isRefundEligibleExcludingExistingRefund(order)) {
			return false;
		}

		// Check if refund already exists
		return !refundRepository.existsByOrderId(order.getId());
	}
}
