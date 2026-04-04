package kood.security.auth.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.transaction.Transactional;
import kood.security.auth.repository.UserRepository;
import kood.security.encryption.EmailHashService;
import kood.security.auth.dto.TokenPair;
import kood.security.auth.entity.RefreshToken;
import kood.security.auth.entity.TokenBlacklist;
import kood.security.auth.entity.UserInfo;
import kood.security.auth.repository.RefreshTokenRepository;
import kood.security.auth.repository.TokenBlacklistRepository;
import kood.security.exceptions.InvalidTokenException;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.JwtBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import java.security.Key;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

import javax.crypto.SecretKey;

@Component
public class JwtService {

    private final String secretKey;
    private final Key signingKey;
    private final long accessTokenExpirySeconds;
    private final long refreshTokenExpirySeconds;
    private final long tempTokenExpirySeconds;

    private final RefreshTokenRepository refreshTokenRepository;
    private final TokenBlacklistRepository tokenBlacklistRepository;
    private final UserRepository userRepository;
    private final EmailHashService emailHashService;

    public JwtService(@Value("${token-secret}") String secretKey,
            @Value("${token.access.expiry-seconds}") long accessTokenExpirySeconds,
            @Value("${token.refresh.expiry-seconds}") long refreshTokenExpirySeconds,
            @Value("${token.temp.expiry-seconds}") long tempTokenExpirySeconds,
            RefreshTokenRepository refreshTokenRepository,
            TokenBlacklistRepository tokenBlacklistRepository,
            UserRepository userRepository,
            EmailHashService emailHashService) {
        this.secretKey = secretKey;
        this.accessTokenExpirySeconds = accessTokenExpirySeconds;
        this.refreshTokenExpirySeconds = refreshTokenExpirySeconds;
        this.tempTokenExpirySeconds = tempTokenExpirySeconds;
        byte[] keyBytes = Decoders.BASE64.decode(secretKey);
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        this.refreshTokenRepository = refreshTokenRepository;
        this.tokenBlacklistRepository = tokenBlacklistRepository;
        this.userRepository = userRepository;
        this.emailHashService = emailHashService;
    }

    public String generateToken(String email, List<String> roles) {
        return generateAccessToken(email, roles);
    }

    public String generateAccessToken(String email, List<String> roles) {
        Instant now = Instant.now();
        Instant expiry = now.plusSeconds(accessTokenExpirySeconds);
        String jti = UUID.randomUUID().toString(); // Unique token ID for blacklisting

        JwtBuilder builder = Jwts.builder()
                .id(jti)
                .subject(email)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .claim("roles", roles)
                .claim("type", "access")
                .signWith(signingKey);

        return builder.compact();
    }

    public String generateRefreshToken(String email, List<String> roles) {
        Instant now = Instant.now();
        Instant expiry = now.plusSeconds(refreshTokenExpirySeconds);
        String jti = UUID.randomUUID().toString();

        JwtBuilder builder = Jwts.builder()
                .id(jti)
                .subject(email)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .claim("roles", roles)
                .claim("type", "refresh")
                .signWith(signingKey);

        return builder.compact();
    }

    public String generateTempToken(String email) {
        Instant now = Instant.now();
        Instant expiry = now.plusSeconds(tempTokenExpirySeconds);
        String jti = UUID.randomUUID().toString();

        JwtBuilder builder = Jwts.builder()
                .id(jti)
                .subject(email)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .claim("type", "2FA_temp_token")
                .signWith(signingKey);

        return builder.compact();
    }

    private SecretKey getKey() {
        byte[] keyBytes = Decoders.BASE64.decode(secretKey);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(getKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        return claimsResolver.apply(extractAllClaims(token));
    }

    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    public String extractTokenJti(String token) {
        return extractClaim(token, Claims::getId);
    }

    public List<String> extractRoles(String token) {
        List<String> safeRoles = new ArrayList<>();
        Claims allClaims = extractAllClaims(token);
        Object rolesObj = allClaims.get("roles");

        if (rolesObj instanceof List<?> rolesList) {
            for (Object role : rolesList) {
                safeRoles.add(role.toString());
            }
        } else if (rolesObj != null) {
            safeRoles.add(rolesObj.toString());
        }
        return safeRoles;
    }

    public String extractTokenType(String token) {
        return extractClaim(token, claims -> claims.get("type", String.class));
    }

    public Long extractUserId(String token) {
        String email = extractUsername(token);
        String emailHash = emailHashService.generateEmailHash(email);
        return userRepository.findByEmailHash(emailHash)
                .map(UserInfo::getId)
                .orElse(null);
    }

    private boolean isTokenExpired(String token) {
        return extractClaim(token, Claims::getExpiration).before(Date.from(Instant.now()));
    }

    public boolean isValidAccessToken(String token) {
        try {
            String type = extractTokenType(token);
            String jti = extractTokenJti(token);

            return "access".equals(type)
                    && !isTokenExpired(token)
                    && !isTokenBlacklisted(jti);
        } catch (Exception e) {
            return false;
        }
    }

    public boolean isValidRefreshToken(String token) {
        try {
            String type = extractTokenType(token);
            String jti = extractTokenJti(token);

            return "refresh".equals(type)
                    && !isTokenExpired(token)
                    && !isTokenBlacklisted(jti);
        } catch (Exception e) {
            return false;
        }
    }

    public String validateTokenAndExtractEmailFromTempToken(String token) {
        try {
            String type = extractTokenType(token);

            if (!"2FA_temp_token".equals(type)) {
                throw new RuntimeException("Invalid token type");
            }

            if (isTokenExpired(token)) {
                throw new RuntimeException("2FA verification expired. Please login again.");
            }

            return extractUsername(token);
        } catch (Exception e) {
            throw new RuntimeException("Invalid temp token: " + e.getMessage());
        }
    }

    public boolean validateToken(String token, UserDetails userDetails) {
        try {
            String username = extractUsername(token);
            String jti = extractTokenJti(token);

            return username.equals(userDetails.getUsername())
                    && !isTokenExpired(token)
                    && !isTokenBlacklisted(jti);
        } catch (Exception e) {
            return false;
        }
    }

    public long getAccessTokenExpirySeconds() {
        return accessTokenExpirySeconds;
    }

    public long getRefreshTokenExpirySeconds() {
        return refreshTokenExpirySeconds;
    }

    /**
     * Generate new tokens (access and refresh) for a user
     */
    public TokenPair generateTokenPair(UserInfo user, List<String> roles) {
        String accessToken = generateAccessToken(user.getEmail(), roles);
        String refreshToken = generateRefreshToken(user.getEmail(), roles);

        Instant now = Instant.now();
        Instant expiryDate = now.plusSeconds(getRefreshTokenExpirySeconds());
        RefreshToken refreshTokenEntity = new RefreshToken(user, refreshToken, now, expiryDate);
        refreshTokenEntity.setTokenHash(emailHashService.generateTokenHash(refreshToken));
        refreshTokenRepository.save(refreshTokenEntity);

        return new TokenPair(accessToken, refreshToken);
    }

    /**
     * Refresh access token using a valid refresh token
     */
    @Transactional
    public TokenPair refreshAccessToken(String refreshToken) throws InvalidTokenException {

        if (!isValidRefreshToken(refreshToken)) {
            throw new InvalidTokenException("Invalid or expired refresh token");
        }

        String jti = extractTokenJti(refreshToken);
        if (isTokenBlacklisted(jti)) {
            throw new InvalidTokenException("Refresh token has been revoked");
        }

        String refreshTokenHash = emailHashService.generateTokenHash(refreshToken);
        Optional<RefreshToken> storedToken = refreshTokenRepository.findByTokenHash(refreshTokenHash);
        if (storedToken.isEmpty()) {
            throw new InvalidTokenException("Refresh token not found in database");
        }

        RefreshToken tokenEntity = storedToken.get();
        if (tokenEntity.isRevoked() || tokenEntity.isExpired()) {
            throw new InvalidTokenException("Refresh token is expired or has been revoked");
        }

        UserInfo user = tokenEntity.getCustomer();

        tokenEntity.setRevoked(true);
        refreshTokenRepository.save(tokenEntity);

        return generateTokenPair(user, user.getRoles());
    }

    /**
     * Add token to blacklist (for logout or revocation)
     */
    @Transactional
    public void blacklistToken(String token) {
        try {
            String jti = extractTokenJti(token);
            Instant expiresAt = extractClaim(token,
                    claims -> Instant.ofEpochSecond(claims.getExpiration().getTime() / 1000));
            String email = extractUsername(token);

            TokenBlacklist blacklistEntry = new TokenBlacklist(jti, email, expiresAt);
            tokenBlacklistRepository.save(blacklistEntry);
        } catch (Exception e) {
            System.err.println("Failed to blacklist token: " + e.getMessage());
        }
    }

    public boolean isTokenBlacklisted(String jti) {
        return tokenBlacklistRepository.existsByTokenJti(jti);
    }

    /**
     * Logout user by blacklisting their current token and refresh tokens
     */
    @Transactional
    public void logout(String accessToken, UserInfo user) {
        blacklistToken(accessToken);

        List<RefreshToken> userTokens = refreshTokenRepository.findByCustomer(user);
        userTokens.forEach(token -> {
            token.setRevoked(true);
            refreshTokenRepository.save(token);
        });
    }

    /**
     * Revoke all tokens for a user (used after password reset)
     */
    @Transactional
    public void revokeAllUserTokens(Long userId) {
        // Find user by ID
        if (userId != null) {
            Optional<UserInfo> userOpt = userRepository.findById(userId);
            if (userOpt.isEmpty()) {
                return;
            }

            UserInfo user = userOpt.get();

            // Revoke all refresh tokens
            List<RefreshToken> userTokens = refreshTokenRepository.findByCustomer(user);
            userTokens.forEach(token -> {
                token.setRevoked(true);
                refreshTokenRepository.save(token);
            });
        }
    }

    /**
     * Clean up expired tokens and blacklist entries
     */
    @Scheduled(fixedRate = 3600000)
    @Transactional
    public void cleanupExpiredTokens() {
        List<RefreshToken> allTokens = refreshTokenRepository.findAll();
        allTokens.stream()
                .filter(RefreshToken::isExpired)
                .forEach(refreshTokenRepository::delete);

        List<TokenBlacklist> allBlacklistEntries = tokenBlacklistRepository.findAll();
        allBlacklistEntries.stream()
                .filter(TokenBlacklist::isExpired)
                .forEach(tokenBlacklistRepository::delete);
    }

    public void setTokenCookies(TokenPair tokens, HttpServletResponse response) {
        Cookie accessTokenCookie = new Cookie("access_token", tokens.accessToken());
        accessTokenCookie.setMaxAge((int) accessTokenExpirySeconds);
        accessTokenCookie.setPath("/");
        accessTokenCookie.setHttpOnly(true);
        accessTokenCookie.setSecure(true);
        response.addCookie(accessTokenCookie);

        Cookie refreshTokenCookie = new Cookie("refresh_token", tokens.refreshToken());
        refreshTokenCookie.setMaxAge((int) refreshTokenExpirySeconds);
        refreshTokenCookie.setPath("/");
        refreshTokenCookie.setHttpOnly(true);
        refreshTokenCookie.setSecure(true);
        response.addCookie(refreshTokenCookie);
    }

    public void setTempCookies(String tempToken, HttpServletResponse response) {
        Cookie tempTokenCookie = new Cookie("2FA_temp_token", tempToken);
        tempTokenCookie.setMaxAge(300);
        tempTokenCookie.setPath("/");
        tempTokenCookie.setHttpOnly(true);
        tempTokenCookie.setSecure(true);
        response.addCookie(tempTokenCookie);
    }

    public void clearAllTokenCookies(HttpServletResponse response) {
        clearCookie(response, "access_token");
        clearCookie(response, "refresh_token");
        clearCookie(response, "2FA_temp_token");
    }

    public void clearTempTokenCookie(HttpServletResponse response) {
        clearCookie(response, "2FA_temp_token");
    }

    private void clearCookie(HttpServletResponse response, String name) {
        Cookie cookie = new Cookie(name, null);
        cookie.setMaxAge(0);
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setSecure(true);
        response.addCookie(cookie);
    }

    public String extractTokenFromCookie(HttpServletRequest request, String cookieName) {
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if (cookieName.equals(cookie.getName())) {
                    return cookie.getValue();
                }
            }
        }
        return null;
    }

    public Long getUserIdByUsername(String username) {
        String emailHash = emailHashService.generateEmailHash(username);
        return userRepository.findByEmailHash(emailHash)
                .map(kood.security.auth.entity.UserInfo::getId)
                .orElse(null);
    }
}
