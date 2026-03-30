package kood.eshop.orders.scheduler;

import java.time.Instant;
import java.util.List;
import java.util.logging.Logger;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import kood.eshop.orders.entity.Order;
import kood.eshop.orders.entity.OrderStatus;
import kood.eshop.orders.repository.OrderRepository;
import kood.eshop.orders.service.ReservationService;

/**
 * Scheduled task for cleaning up expired product reservations.
 * 
 * When a customer creates an order, products are reserved for 15 minutes.
 * If payment is not completed within this time, the reservation is
 * automatically released
 * to make those products available again.
 */
@Component
public class ReservationCleanupScheduler {
    private static final Logger logger = Logger.getLogger(ReservationCleanupScheduler.class.getName());

    private final OrderRepository orderRepository;
    private final ReservationService reservationService;

    public ReservationCleanupScheduler(OrderRepository orderRepository, ReservationService reservationService) {
        this.orderRepository = orderRepository;
        this.reservationService = reservationService;
    }

    /**
     * Run every 5 minutes to clean up expired reservations.
     * Finds all PENDING orders with expired reservations and releases them.
     */
    @Scheduled(fixedRate = 5 * 60 * 1000) // 5 minutes
    @Transactional
    public void cleanupExpiredReservations() {
        logger.info("Starting cleanup of expired product reservations...");

        try {
            Instant expiryThreshold = Instant.now();
            List<Order> expiredOrders = orderRepository.findExpiredProcessingOrders(OrderStatus.PROCESSING,
                    expiryThreshold);

            if (expiredOrders.isEmpty()) {
                logger.fine("No expired reservations found");
                return;
            }

            logger.info("Found " + expiredOrders.size() + " orders with expired reservations");

            for (Order order : expiredOrders) {
                try {
                    logger.info("Releasing expired reservation for order: " + order.getOrderNumber());
                    reservationService.releaseReservation(order);
                    orderRepository.save(order);
                    logger.info("Successfully released reservation for order: " + order.getOrderNumber());
                } catch (Exception e) {
                    logger.warning("Failed to release reservation for order " + order.getOrderNumber() + ": "
                            + e.getMessage());
                    // Continue with next order instead of failing the entire cleanup
                }
            }

            logger.info("Cleanup of expired reservations completed. Processed " + expiredOrders.size() + " orders");
        } catch (Exception e) {
            logger.severe("Error during reservation cleanup: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
