package kood.security.twoFactorAuth.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import kood.security.auth.entity.UserInfo;
import kood.security.twoFactorAuth.entity.BackupCode;

@Repository
public interface BackupCodeRepository extends JpaRepository<BackupCode, Long> {

    List<BackupCode> findByUserAndUsedFalse(UserInfo user);

    long countByUserAndUsedFalse(UserInfo user);

    Optional<BackupCode> findByUserAndCodeHashAndUsedFalse(
            UserInfo user,
            String codeHash);
}