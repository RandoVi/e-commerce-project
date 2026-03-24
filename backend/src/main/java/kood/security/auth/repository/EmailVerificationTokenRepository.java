package kood.security.auth.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import kood.security.auth.entity.EmailVerificationToken;
import kood.security.auth.entity.UserInfo;

@Repository
public interface EmailVerificationTokenRepository extends JpaRepository<EmailVerificationToken, Long> {

	Optional<EmailVerificationToken> findByToken(String token);

	void deleteByUser(UserInfo user);
}
