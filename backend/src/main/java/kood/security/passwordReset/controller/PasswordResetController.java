package kood.security.passwordReset.controller;

import jakarta.validation.Valid;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import kood.security.exceptions.AuthenticationException;
import kood.security.passwordReset.dto.PasswordResetConfirm;
import kood.security.passwordReset.dto.PasswordResetRequest;
import kood.security.passwordReset.dto.PasswordResetVerification;
import kood.security.passwordReset.service.PasswordResetService;

@RestController
@RequestMapping("/api/password-reset")
public class PasswordResetController {

    PasswordResetService passwordResetService;

    public PasswordResetController(PasswordResetService passwordResetService) {
        this.passwordResetService = passwordResetService;
    }

    @PostMapping("/request")
    public ResponseEntity<?> requestPasswordReset(@Valid @RequestBody PasswordResetRequest request) {
        try {
            passwordResetService.processPasswordResetRequest(request.email());
            return ResponseEntity.ok(Map.of(
                    "message", "If the email is registered, you'll receive a reset link"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));
        } catch (AuthenticationException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    // This is to make UX more seamless, so that the new Password Form is only shown
    // when this is valid
    @PostMapping("/verify")
    public ResponseEntity<?> verifyResetToken(@Valid @RequestBody PasswordResetVerification request) {
        try {
            String token = request.token();
            passwordResetService.verifyResetTokenValidity(token);
            return ResponseEntity.ok(Map.of("valid", true, "message", "Token is valid"));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));
        } catch (AuthenticationException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/confirm")
    public ResponseEntity<?> confirmPasswordReset(@Valid @RequestBody PasswordResetConfirm request) {
        try {
            passwordResetService.resetPasswordForUser(
                    request.token(),
                    request.newPassword());
            return ResponseEntity.ok(Map.of("message", "Password reset successful"));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));
        } catch (AuthenticationException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", e.getMessage()));
        }
    }
}
