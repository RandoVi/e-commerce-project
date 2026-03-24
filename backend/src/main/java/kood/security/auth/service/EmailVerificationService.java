package kood.security.auth.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import kood.eshop.messaging.service.NotificationService;
import kood.security.auth.entity.EmailVerificationToken;
import kood.security.auth.entity.UserInfo;
import kood.security.auth.repository.EmailVerificationTokenRepository;
import kood.security.auth.repository.UserRepository;
import kood.security.exceptions.EmailVerificationException;
import kood.security.encryption.EmailHashService;

@Service
public class EmailVerificationService {

	@Autowired
	private EmailVerificationTokenRepository tokenRepository;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private NotificationService notificationService;

	@Autowired
	private EmailHashService emailHashService;

	@Value("${app.base.url}")
	private String appBaseUrl;

	/**
	 * Generate and send verification token to user's email
	 */
	@Transactional
	public void createAndSendVerificationToken(UserInfo user) {
		// Delete any existing tokens for this user (atomic)
		tokenRepository.deleteByUser(user);

		EmailVerificationToken token = new EmailVerificationToken(user);
		tokenRepository.save(token);

		String verificationUrl = appBaseUrl + "/verify-email?token=" + token.getToken();
		notificationService.sendEmailVerification(user.getEmail(), user.getFirstName(), verificationUrl);
	}

	@Transactional
	public void verifyEmail(String tokenString) {
		EmailVerificationToken token = tokenRepository.findByToken(tokenString)
				.orElseThrow(() -> new EmailVerificationException("Invalid verification token"));

		if (token.isVerified()) {
			throw new EmailVerificationException("Email already verified");
		}

		if (token.isExpired()) {
			throw new EmailVerificationException("Verification token has expired");
		}

		token.markAsVerified();
		tokenRepository.save(token);

		UserInfo user = token.getUser();
		user.setEmailVerified(true);
		userRepository.save(user);
	}

	@Transactional
	public void resendVerificationEmail(String email) {
		String emailHash = emailHashService.generateEmailHash(email);
		UserInfo user = userRepository.findByEmailHash(emailHash)
				.orElseThrow(() -> new EmailVerificationException("User not found"));

		if (user.getEmailVerified()) {
			throw new EmailVerificationException("Email already verified");
		}

		createAndSendVerificationToken(user);
	}

	public boolean isEmailVerified(UserInfo user) {
		return user.getEmailVerified() != null && user.getEmailVerified();
	}
}
