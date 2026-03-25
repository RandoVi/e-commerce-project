package kood.eshop.orders.service;

import java.time.Instant;
import java.util.logging.Logger;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import kood.eshop.orders.entity.Order;
import kood.eshop.orders.entity.OrderItem;
import kood.eshop.product.entity.Product;
import kood.eshop.product.repository.ProductRepository;

/**
 * Service for managing product reservations during payment processing.
 * 
 * Prevents overselling by reserving products when an order is created,
 * then either confirming the reservation (converting to actual deduction)
 * when payment succeeds, or releasing it when payment fails.
 * 
 * Reservation duration: 15 minutes from order creation.
 */
@Service
public class ReservationService {
    private static final Logger logger = Logger.getLogger(ReservationService.class.getName());
    private static final long RESERVATION_DURATION_MINUTES = 15;

    private final ProductRepository productRepository;

    public ReservationService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    /**
     * Reserve stock when order is created.
     * Called immediately after order is saved to database.
     * 
     * Throws RuntimeException if insufficient available stock
     * (accounts for already reserved items from other pending orders).
     */
    @Transactional
    public void reserveStock(Order order) {
        logger.info("Reserving stock for order: " + order.getOrderNumber());

        for (OrderItem item : order.getItems()) {
            Product productFromItem = item.getProduct();
            Long productId = productFromItem.getId();
            // Load product with pessimistic lock to prevent concurrent reservations
            Product product = productRepository.findByIdForUpdate(productId)
                    .orElseThrow(() -> new RuntimeException("Product not found: " + productId));

            int quantityNeeded = item.getQuantity();
            int availableForReservation = product.getQuantity() - product.getReservedQuantity();

            if (availableForReservation < quantityNeeded) {
                throw new RuntimeException("Insufficient stock for product: " + product.getName());
            }

            product.setReservedQuantity(product.getReservedQuantity() + quantityNeeded);
            productRepository.save(product);
            logger.info(String.format("Reserved %d units of %s. Total reserved now: %d",
                    quantityNeeded, product.getName(), product.getReservedQuantity()));
        }

        // Set reservation expiry time (15 minutes from now)
        order.setReservationExpiryAt(Instant.now().plusSeconds(RESERVATION_DURATION_MINUTES * 60));
        logger.info("Reservation set to expire at: " + order.getReservationExpiryAt());
    }

    /**
     * Confirm reservation when payment succeeds.
     * Converts reserved quantity to actual deducted quantity.
     * 
     * This is called from confirmPayment() before deductStock().
     */
    @Transactional
    public void confirmReservation(Order order) {
        logger.info("Confirming reservation for order: " + order.getOrderNumber());

        for (OrderItem item : order.getItems()) {
            Product product = item.getProduct();
            int quantityToDeduct = item.getQuantity();

            // Verify the reservation exists
            int currentReserved = product.getReservedQuantity();
            if (currentReserved < quantityToDeduct) {
                String error = String.format(
                        "Reservation mismatch for %s. Expected at least %d reserved, but only %d found",
                        product.getName(), quantityToDeduct, currentReserved);
                logger.warning(error);
                throw new RuntimeException(error);
            }

            // Reduce available quantity by the reserved amount
            product.setQuantity(product.getQuantity() - quantityToDeduct);

            // Release the reservation
            product.setReservedQuantity(currentReserved - quantityToDeduct);

            productRepository.save(product);
            logger.info(String.format("Confirmed reservation: deducted %d, reserved now: %d",
                    quantityToDeduct, product.getReservedQuantity()));
        }

        order.setReservationExpiryAt(null);
    }

    /**
     * Release reservation when payment fails.
     * Restores reserved quantity back to availability pool.
     * 
     * Called from payment failure handler.
     */
    @Transactional
    public void releaseReservation(Order order) {
        logger.info("Releasing reservation for order: " + order.getOrderNumber());

        for (OrderItem item : order.getItems()) {
            Product product = item.getProduct();
            int quantityToRelease = item.getQuantity();

            int currentReserved = product.getReservedQuantity();
            if (currentReserved < quantityToRelease) {
                logger.warning(String.format(
                        "Release mismatch for %s. Expected at least %d reserved, but only %d found",
                        product.getName(), quantityToRelease, currentReserved));
            } else {
                product.setReservedQuantity(currentReserved - quantityToRelease);
                productRepository.save(product);
                logger.info(String.format("Released reservation: %d units of %s. Reserved now: %d",
                        quantityToRelease, product.getName(), product.getReservedQuantity()));
            }
        }

        order.setReservationExpiryAt(null);
    }

    public int getAvailableQuantity(Product product) {
        return product.getQuantity() - product.getReservedQuantity();
    }
}
