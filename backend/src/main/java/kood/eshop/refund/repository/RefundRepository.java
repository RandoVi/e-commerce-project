package kood.eshop.refund.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import kood.eshop.refund.entity.Refund;
import kood.eshop.refund.entity.RefundStatus;

@Repository
public interface RefundRepository extends JpaRepository<Refund, Long> {

	List<Refund> findByStatus(RefundStatus status);

	boolean existsByOrderId(Long orderId);
}
