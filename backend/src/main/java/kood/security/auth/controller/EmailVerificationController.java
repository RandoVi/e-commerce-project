package kood.security.auth.controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import kood.security.auth.service.EmailVerificationService;
import kood.security.exceptions.EmailVerificationException;

@RestController
@RequestMapping("/api/auth/email-verification")
public class EmailVerificationController {

	@Autowired
	private EmailVerificationService emailVerificationService;

	/**
	 * Verify email using token from email link
	 * GET /api/auth/email-verification/verify?token=xxx
	 */
	@GetMapping("/verify")
	public ResponseEntity<Map<String, String>> verifyEmail(@RequestParam String token) {
		try {
			emailVerificationService.verifyEmail(token);
			Map<String, String> response = new HashMap<>();
			response.put("message", "Email verified successfully");
			return ResponseEntity.ok(response);
		} catch (EmailVerificationException e) {
			Map<String, String> error = new HashMap<>();
			error.put("error", e.getMessage());
			return ResponseEntity.badRequest().body(error);
		}
	}

	/**
	 * Resend verification email
	 * POST /api/auth/email-verification/resend?email=xxx
	 */
	@PostMapping("/resend")
	public ResponseEntity<Map<String, String>> resendVerificationEmail(@RequestParam String email) {
		try {
			emailVerificationService.resendVerificationEmail(email);
			Map<String, String> response = new HashMap<>();
			response.put("message", "Verification email sent");
			return ResponseEntity.ok(response);
		} catch (EmailVerificationException e) {
			Map<String, String> error = new HashMap<>();
			error.put("error", e.getMessage());
			return ResponseEntity.badRequest().body(error);
		}
	}
}
