
package kood.eshop.orders.repository;

import kood.eshop.orders.entity.Order;
import kood.eshop.orders.entity.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.Optional;
import java.time.Instant;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
        @Query("SELECT DISTINCT o FROM Order o LEFT JOIN FETCH o.items WHERE o.user.id = :userId ORDER BY o.createdAt DESC")
        List<Order> findByUserIdWithItems(@Param("userId") Long userId);

        @Query("SELECT DISTINCT o FROM Order o "
                        + "LEFT JOIN FETCH o.items oi "
                        + "LEFT JOIN FETCH oi.product p "
                        + "WHERE o.user.id = :userId ORDER BY o.createdAt DESC")
        List<Order> findByUserIdWithItemsAndProducts(@Param("userId") Long userId);

        Optional<Order> findByOrderNumber(String orderNumber);

        @Query("SELECT DISTINCT o FROM Order o LEFT JOIN FETCH o.items WHERE o.paymentIntentId = :paymentIntentId")
        Optional<Order> findByPaymentIntentId(@Param("paymentIntentId") String paymentIntentId);

        List<Order> findByUserId(Long userId);

        Page<Order> findByUserId(Long userId, Pageable pageable);

        List<Order> findByStatus(OrderStatus status);

        Page<Order> findByStatus(OrderStatus status, Pageable pageable);

        @Query("SELECT DISTINCT o FROM Order o LEFT JOIN FETCH o.items WHERE o.id = :id")
        Optional<Order> findByIdWithItems(@Param("id") Long id);

        @Query("SELECT DISTINCT o FROM Order o LEFT JOIN FETCH o.items WHERE o.orderNumber = :orderNumber")
        Optional<Order> findByOrderNumberWithItems(@Param("orderNumber") String orderNumber);

        @Query("SELECT DISTINCT o FROM Order o "
                        + "LEFT JOIN FETCH o.items oi "
                        + "LEFT JOIN FETCH oi.product p "
                        + "WHERE o.orderNumber = :orderNumber")
        Optional<Order> findByOrderNumberWithItemsAndProducts(@Param("orderNumber") String orderNumber);

        @Query("SELECT COUNT(o) FROM Order o WHERE o.status = :status")
        long countByStatus(@Param("status") OrderStatus status);

        List<Order> findTop10ByOrderByCreatedAtDesc();

        @Query("SELECT o FROM Order o WHERE o.createdAt BETWEEN :start AND :end AND o.status IN :statuses")
        List<Order> findByCreatedAtBetweenAndStatusIn(
                        @Param("start") Instant start,
                        @Param("end") Instant end,
                        @Param("statuses") List<OrderStatus> statuses);

        @Query("SELECT SUM(o.totalAmount) FROM Order o WHERE o.status IN :statuses")
        java.math.BigDecimal sumTotalAmountByStatusIn(@Param("statuses") List<OrderStatus> statuses);

        @Query("SELECT SUM(o.totalAmount) FROM Order o WHERE o.createdAt BETWEEN :start AND :end AND o.status IN :statuses")
        java.math.BigDecimal sumTotalAmountByCreatedAtBetweenAndStatusIn(
                        @Param("start") Instant start,
                        @Param("end") Instant end,
                        @Param("statuses") List<OrderStatus> statuses);

        // Check if user has purchased a product (for review verification)
        @Query("SELECT CASE WHEN COUNT(o) > 0 THEN true ELSE false END FROM Order o JOIN o.items oi WHERE o.user.id = :userId AND oi.product.id = :productId AND o.status = :status")
        boolean existsByUserIdAndProductIdAndStatus(
                        @Param("userId") Long userId,
                        @Param("productId") Long productId,
                        @Param("status") OrderStatus status);

        @Query("SELECT CASE WHEN COUNT(o) > 0 THEN true ELSE false END FROM Order o JOIN o.items oi WHERE o.user.id = :userId AND oi.product.id = :productId AND o.status IN :statuses")
        boolean existsByUserIdAndProductIdAndStatusIn(
                        @Param("userId") Long userId,
                        @Param("productId") Long productId,
                        @Param("statuses") List<OrderStatus> statuses);

        // Find processing orders with expired reservations
        @Query("SELECT DISTINCT o FROM Order o LEFT JOIN FETCH o.items WHERE o.status = :status AND o.reservationExpiryAt IS NOT NULL AND o.reservationExpiryAt < :expiryThreshold")
        List<Order> findExpiredProcessingOrders(@Param("status") OrderStatus status,
                        @Param("expiryThreshold") Instant expiryThreshold);
}
