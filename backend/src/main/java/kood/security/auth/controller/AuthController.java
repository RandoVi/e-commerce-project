package kood.security.auth.controller;

import jakarta.validation.Valid;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import kood.security.auth.dto.LoginRequest;
import kood.security.auth.dto.LoginResult;
import kood.security.auth.dto.ReCaptchaResponse;
import kood.security.auth.dto.RegistrationRequest;
import kood.security.auth.dto.SessionVerificationDTO;
import kood.security.auth.dto.TokenPair;
import kood.security.auth.service.AuthService;
import kood.security.auth.service.JwtService;
import kood.security.exceptions.AuthenticationException;
import kood.security.exceptions.InvalidTokenException;
import kood.security.reCaptcha.service.RecaptchaService;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final JwtService jwtService;
    private final RecaptchaService reCaptchaService;

    public AuthController(
            AuthService authService,
            JwtService jwtService,
            RecaptchaService reCaptchaService) {
        this.authService = authService;
        this.jwtService = jwtService;
        this.reCaptchaService = reCaptchaService;
    }

    @PostMapping("/register")
    public ResponseEntity<?> registerUser(@Valid @RequestBody RegistrationRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse response) {
        try {
            String token = request.recaptchaToken();
            String version = request.recaptchaVersion();

            if (version == null)
                version = "v3";
            if (token == null || token.isBlank()) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(Map.of("error", "Missing reCAPTCHA token"));
            }
            try {
                ReCaptchaResponse dataResponse = reCaptchaService.verify(token, version);
                // For v3: check score
                if ("v3".equalsIgnoreCase(version)) {
                    if (dataResponse.score() < 0.5) {
                        // Request v2 challenge
                        return ResponseEntity.status(428) // Precondition Required
                                .body(Map.of("success", false, "action", "requiresV2", "message",
                                        "Additional verification required"));
                    }
                }
            } catch (Exception recaptchaError) {
                System.err.println("reCAPTCHA verification failed: " + recaptchaError.getMessage());
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body(Map.of("error", "reCAPTCHA verification failed internally"));
            }

            try {
                TokenPair tokenPair = authService.registerUser(request.email(), request.password());
                jwtService.setTokenCookies(tokenPair, response);
                return ResponseEntity
                        .ok(Map.of("success", true, "action", "success", "message", "Registration successful"));
            } catch (IllegalArgumentException authError) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(Map.of("error", authError.getMessage()));
            } catch (Exception authError) {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body(Map.of("error", "Registration failed: " + authError.getMessage()));
            }
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Registration failed: " + e.getMessage()));
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> loginUser(@Valid @RequestBody LoginRequest request, HttpServletResponse response) {
        try {
            try {
                LoginResult result = authService.authenticateUser(request.email(), request.password());
                if (result.isRequiresAdminSetup()) {
                    jwtService.setTokenCookies(result.getTokens(), response);
                    return ResponseEntity.ok(Map.of(
                            "requiresAdminSetup", true,
                            "message", "Admin setup required. Please set your password and enable 2FA."));
                }

                if (result.isRequires2FA()) {
                    jwtService.setTempCookies(result.getTempToken(), response);
                    return ResponseEntity.ok(Map.of(
                            "requires2FA", true,
                            "message", "Please enter your 2FA code"));
                }

                jwtService.setTokenCookies(result.getTokens(), response);
                return ResponseEntity.ok(Map.of("success", true, "roles", result.getRoles()));
            } catch (AuthenticationException authEx) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("error", authEx.getMessage()));
            }
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpServletRequest request, HttpServletResponse response) {
        boolean loggedOut = authService.handleLogout(request, response);
        if (loggedOut) {
            return ResponseEntity.ok(Map.of("message", "Logged out successfully"));
        } else {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Not authenticated"));
        }
    }

    @PostMapping("/refresh")
    public ResponseEntity<?> refreshToken(HttpServletRequest request, HttpServletResponse response) {
        try {
            // Try cookie first, fallback to body
            String refreshToken = jwtService.extractTokenFromCookie(request, "refresh_token");

            if (refreshToken == null || refreshToken.isEmpty()) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(Map.of("error", "Refresh token is required"));
            }

            TokenPair newTokenPair = jwtService.refreshAccessToken(refreshToken);
            jwtService.setTokenCookies(newTokenPair, response);
            System.err.println("BACKEND - Token refresh called and succeeded, tokens have been refreshed");
            return ResponseEntity.ok(Map.of("message", "Tokens refreshed successfully"));

        } catch (InvalidTokenException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/session")
    public ResponseEntity<SessionVerificationDTO> verifySession(HttpServletRequest request) {
        try {
            SessionVerificationDTO verificationDTO = authService.verifySession(request);
            return ResponseEntity.ok(verificationDTO);
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(SessionVerificationDTO.notValid(null, e.getMessage()));
        }
    }
}