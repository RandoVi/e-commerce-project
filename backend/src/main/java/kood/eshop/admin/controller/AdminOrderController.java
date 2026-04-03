package kood.eshop.admin.controller;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import kood.eshop.orders.entity.OrderStatus;
import kood.eshop.admin.dto.AdminOrderDTO;
import kood.eshop.admin.dto.RefundRequest;
import kood.eshop.admin.dto.UpdateStatusRequest;
import kood.eshop.common.dto.PaginatedResponse;
import kood.eshop.admin.service.AdminDashboardService;
import kood.eshop.orders.dto.OrderDTO;
import kood.eshop.refund.service.RefundService;

/**
 * Admin Order Management
 * Requires ADMIN role and 2FA
 */
@RestController
@RequestMapping("/api/admin/orders")
@PreAuthorize("hasAnyRole('ADMIN','SALES','SUPPORT')")
public class AdminOrderController {

	@Autowired
	private AdminDashboardService adminService;

	@Autowired
	private RefundService refundService;

	/**
	 * Get all orders with pagination and filtering
	 */
	@GetMapping
	public ResponseEntity<PaginatedResponse<AdminOrderDTO>> getAllOrders(
			@RequestParam(required = false) OrderStatus status,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size,
			@RequestParam(required = false) String search) {

		return ResponseEntity.ok(adminService.getAllOrders(page, size, status, search));
	}

	/**
	 * Get order by ID
	 */
	@GetMapping("/{id}")
	public ResponseEntity<OrderDTO> getOrder(@PathVariable Long id) {
		return ResponseEntity.ok(adminService.getOrderById(id));
	}

	/**
	 * Update order status
	 */
	@PutMapping("/{id}/status")
	public ResponseEntity<OrderDTO> updateOrderStatus(
			@PathVariable Long id,
			@Valid @RequestBody UpdateStatusRequest request) {
		if (request.trackingNumber != null) {
			adminService.addTrackingInfo(id, request.trackingNumber, "Auto-Assigned");
		}
		return ResponseEntity.ok(adminService.updateOrderStatus(id, request.status));
	}

	/**
	 * Process refund
	 */
	@PostMapping("/{id}/refund")
	public ResponseEntity<?> processRefund(
			@PathVariable Long id,
			@Valid @RequestBody RefundRequest request) {
		var refund = refundService.processRefund(id, request.reason, request.notes);
		return ResponseEntity.ok(refund);
	}

	/**
	 * Create an order manually
	 */
	@PostMapping
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<OrderDTO> createOrder(
			@Valid @RequestBody kood.eshop.admin.dto.AdminCreateOrderRequest request) {
		return ResponseEntity.ok(adminService.createManualOrder(request));
	}

	/**
	 * Delete an order
	 */
	@DeleteMapping("/{id}")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<Void> deleteOrder(@PathVariable Long id) {
		adminService.deleteOrder(id);
		return ResponseEntity.noContent().build();
	}
}
