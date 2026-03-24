package kood.security.twoFactorAuth.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

import dev.samstevens.totp.exceptions.QrGenerationException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import kood.security.auth.service.AuthService;
import kood.security.exceptions.AuthenticationException;
import kood.security.exceptions.InvalidTokenException;
import kood.security.twoFactorAuth.dto.TwoFactorSetupResponse;
import kood.security.twoFactorAuth.service.TwoFactorService;
import kood.security.auth.entity.UserInfo;
import kood.security.util.enums.TwoFactorStatus;

@RestController
@RequestMapping("/api/2fa")
public class TwoFactorController {

    private final AuthService authService;
    private final TwoFactorService twoFactorService;

    public TwoFactorController(AuthService authService,
            TwoFactorService twoFactorService) {
        this.authService = authService;
        this.twoFactorService = twoFactorService;
    }

    @PostMapping("/setup")
    public ResponseEntity<?> setup2FA(HttpServletRequest request) {
        try {
            TwoFactorSetupResponse result = authService.setup2FA(request);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "qrCodeUri", result.getQrCodeUri(),
                    "secret", result.getSecret(),
                    "backupCodes", result.getBackupCodes(),
                    "message", "Scan QR code and save backup codes"));

        } catch (QrGenerationException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to generate QR code: " + e.getMessage()));
        } catch (AuthenticationException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Unexpected error: " + e.getMessage()));
        }
    }

    @PostMapping("/setup/verify")
    public ResponseEntity<?> verify2FASetup(
            @RequestBody Map<String, String> payload,
            HttpServletRequest httpRequest) {
        try {
            boolean success = authService.verify2FASetup(httpRequest, payload);

            return ResponseEntity.ok(Map.of(
                    "success", success,
                    "verified", true,
                    "message", "2FA code verified successfully. Save your backup codes."));

        } catch (AuthenticationException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Unexpected error: " + e.getMessage()));
        }
    }

    @PostMapping("/login/verify")
    public ResponseEntity<?> verify2FALogin(
            @RequestBody Map<String, String> payload,
            HttpServletRequest httpRequest,
            HttpServletResponse response) {
        try {
            authService.verify2FAAndCompleteLogin(httpRequest, payload, response);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Login successful with 2FA"));

        } catch (AuthenticationException | InvalidTokenException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/disable")
    public ResponseEntity<?> disable2FA(
            @RequestBody Map<String, String> payload,
            HttpServletRequest httpRequest) {
        try {
            twoFactorService.disable2FAForUser(httpRequest, payload);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "2FA disabled successfully"));

        } catch (AuthenticationException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/status")
    public ResponseEntity<TwoFactorStatus> getTwoFactorStatus(@AuthenticationPrincipal UserInfo user) {
        if (user == null) {
            return ResponseEntity.status(401).build();
        }
        TwoFactorStatus status = authService.getTwoFactorStatus(user);
        return ResponseEntity.ok(status);
    }
}
