package kood.security.auth.repository;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import kood.security.auth.entity.UserInfo;

@Repository
public interface UserRepository extends JpaRepository<UserInfo, Long> {

    // Hash-based lookups (O(1) via index) - PREFERRED
    Optional<UserInfo> findByEmailHash(String emailHash);

    // Admin Dashboard method
    @Query("SELECT COUNT(u) FROM UserInfo u WHERE u.createdAt > :date")
    long countByCreatedAtAfter(@Param("date") Instant date);
}