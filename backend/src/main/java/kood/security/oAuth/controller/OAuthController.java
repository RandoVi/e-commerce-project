package kood.security.oAuth.controller;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Objects;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import kood.security.auth.dto.TokenPair;
import kood.security.auth.service.AuthService;
import kood.security.auth.service.JwtService;
import kood.security.exceptions.AuthenticationException;
import org.springframework.data.redis.core.StringRedisTemplate;

@RestController
@RequestMapping("api/oauth")
public class OAuthController {

    private final AuthService authService;
    private final JwtService jwtService;
    private final StringRedisTemplate redisTemplate;

    private final String clientId;
    private final String redirectUri;

    public OAuthController(AuthService authService, JwtService jwtService,
            @Value("${google.client-id}") String clientId,
            @Value("${google.redirect-uri}") String redirectUri,
            StringRedisTemplate redisTemplate) {
        this.authService = authService;
        this.jwtService = jwtService;
        this.clientId = clientId;
        this.redirectUri = redirectUri;
        this.redisTemplate = redisTemplate;
    }

    @GetMapping("/google/login")
    public void login(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String state = UUID.randomUUID().toString();
        // Store state in Redis with a short TTL
        redisTemplate.opsForValue().set("OAUTH_STATE:" + state, Objects.requireNonNull(state),
                Objects.requireNonNull(Duration.ofMinutes(5)));
        String authUrl = "https://accounts.google.com/o/oauth2/v2/auth" +
                "?response_type=code" +
                "&client_id=" + clientId +
                "&redirect_uri=" + redirectUri +
                "&scope=openid email profile" +
                "&state=" + state;
        response.sendRedirect(authUrl);
    }

    @GetMapping("/google/callback")
    public void googleOAuth(
            @RequestParam String code,
            @RequestParam("state") String returnedState,
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {
        try {
            String expectedState = redisTemplate.opsForValue().get("OAUTH_STATE:" + returnedState);
            redisTemplate.delete("OAUTH_STATE:" + returnedState); // one-time use
            if (expectedState == null)
                throw new AuthenticationException("OAuth state not found or expired");
            if (!returnedState.equals(expectedState)) {
                throw new AuthenticationException("Invalid OAuth state");
            }
            TokenPair tokens = authService.loginWithOauth(code);

            jwtService.setTokenCookies(tokens, response);
            response.sendRedirect("https://localhost/shop");

        } catch (AuthenticationException e) {
            String frontendUrl = "http://localhost:3000/login?error="
                    + URLEncoder.encode(e.getMessage(), StandardCharsets.UTF_8);
            response.sendRedirect(frontendUrl);
        }
    }
}
