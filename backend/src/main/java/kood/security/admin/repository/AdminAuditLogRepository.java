package kood.security.admin.repository;

import kood.security.admin.entity.AdminAuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface AdminAuditLogRepository extends JpaRepository<AdminAuditLog, Long> {
    List<AdminAuditLog> findByTargetUserId(Long userId);

    List<AdminAuditLog> findByPerformedByUserId(Long userId);

    Page<AdminAuditLog> findByTimestampBetween(Instant start, Instant end, Pageable pageable);

    @Override
    @NonNull
    Page<AdminAuditLog> findAll(@NonNull Pageable pageable);
}
