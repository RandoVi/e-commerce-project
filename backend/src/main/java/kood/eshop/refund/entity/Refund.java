package kood.eshop.refund.entity;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.*;
import kood.eshop.orders.entity.Order;

@Entity
@Table(name = "refunds")
public class Refund {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@OneToOne
	@JoinColumn(name = "order_id", nullable = false)
	private Order order;

	@Column(nullable = false)
	private BigDecimal amount;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private RefundReason reason;

	@Column(length = 500)
	private String notes;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private RefundStatus status = RefundStatus.PENDING;

	private String stripeRefundId;

	@Column(nullable = false, updatable = false)
	private Instant createdAt = Instant.now();

	private Instant processedAt;

	public Refund() {
	}

	public Refund(Order order, BigDecimal amount, RefundReason reason, String notes) {
		this.order = order;
		this.amount = amount;
		this.reason = reason;
		this.notes = notes;
	}

	public void markAsProcessed(String stripeRefundId) {
		this.status = RefundStatus.COMPLETED;
		this.stripeRefundId = stripeRefundId;
		this.processedAt = Instant.now();
	}

	public void markAsFailed() {
		this.status = RefundStatus.FAILED;
	}

	// Getters and Setters
	public Long getId() {
		return id;
	}

	public Order getOrder() {
		return order;
	}

	public void setOrder(Order order) {
		this.order = order;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public void setAmount(BigDecimal amount) {
		this.amount = amount;
	}

	public RefundReason getReason() {
		return reason;
	}

	public void setReason(RefundReason reason) {
		this.reason = reason;
	}

	public String getNotes() {
		return notes;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}

	public RefundStatus getStatus() {
		return status;
	}

	public void setStatus(RefundStatus status) {
		this.status = status;
	}

	public String getStripeRefundId() {
		return stripeRefundId;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getProcessedAt() {
		return processedAt;
	}
}
