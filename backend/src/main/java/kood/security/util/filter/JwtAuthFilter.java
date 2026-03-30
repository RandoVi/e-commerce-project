package kood.security.util.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import kood.security.auth.entity.UserInfo;
import kood.security.auth.service.JwtService;

import org.springframework.context.annotation.Lazy;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.util.AntPathMatcher;

import io.jsonwebtoken.ExpiredJwtException;

import java.io.IOException;
import java.util.Objects;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final UserDetailsService userDetailsService;
    private final JwtService jwtService;

    private static final String[] PUBLIC_ENDPOINTS = {
            "/api/auth/**",
            "/api/oauth/**",
            "/api/2fa/login/verify",
            "/api/password-reset/**",
            "/api/products/**",
            "/api/filters/**",
            "/api/categories/**",
            "/api/cart/**",
            "/api/reviews/**",
            "/api/recommendations/**",
            "/api/search/**",
            "/api/files/**",
            "/api/health",
            "/api/address/validate",
            "/api/payment/intent",
            "/api/webhooks/stripe",
            "/api/test/**",
            "/__test/**",
            // Note: checkout should allow optional authentication so logged-in users
            // are recognized. Do not include "/api/orders/checkout" here.
            "/api/orders/confirm-payment",
            "/api/orders/details",
            "/api/orders/number/**",
            "/actuator/health",
            "/actuator/info"
    };
    private static final AntPathMatcher pathMatcher = new AntPathMatcher();

    public JwtAuthFilter(@Lazy UserDetailsService userDetailsService, JwtService jwtService) {
        this.userDetailsService = userDetailsService;
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain)
            throws ServletException, IOException {

        String path = request.getRequestURI();
        System.out.println("[JwtAuthFilter] incoming request URI: " + path);
        // Determine whether this is a public endpoint (guests allowed)
        boolean isPublic = false;
        for (String pattern : PUBLIC_ENDPOINTS) {
            boolean matches = pathMatcher.match(pattern, Objects.requireNonNull(path));
            if (matches) {
                isPublic = true;
                System.out.println("[JwtAuthFilter] matched public pattern: " + pattern + " for path: " + path);
                break;
            }
        }

        boolean isCheckout = pathMatcher.match("/api/orders/checkout", path);

        String accessToken = jwtService.extractTokenFromCookie(request, "access_token");
        String refreshToken = jwtService.extractTokenFromCookie(request, "refresh_token");

        // If tokens are missing: allow the request for public endpoints (including
        // cart)
        // and for guest checkout; require tokens for protected endpoints.
        if (accessToken == null || refreshToken == null) {
            if (isPublic || isCheckout) {
                filterChain.doFilter(request, response);
                return;
            }
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.getWriter().write("{\"error\": \"Missing tokens\"}");
            response.flushBuffer();
            return;
        }

        final String username;
        try {
            username = jwtService.extractUsername(accessToken);
        } catch (ExpiredJwtException e) {
            if (isPublic || isCheckout) {
                filterChain.doFilter(request, response);
                return;
            }
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.getWriter().write("{\"error\": \"Token expired\"}");
            response.flushBuffer();
            return;
        } catch (Exception e) {
            if (isPublic || isCheckout) {
                filterChain.doFilter(request, response);
                return;
            }
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.getWriter().write("{\"error\": \"Invalid token\"}");
            response.flushBuffer();
            return;
        }
        if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            UserDetails userDetails = userDetailsService.loadUserByUsername(username);
            Object principal = userDetails;
            if (userDetails instanceof UserInfo) {
                principal = (UserInfo) userDetails;
            }
            if (jwtService.validateToken(accessToken, userDetails)
                    && jwtService.validateToken(refreshToken, userDetails)) {
                var authorities = userDetails.getAuthorities();
                UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                        principal,
                        null,
                        authorities);
                authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authToken);
            } else {
                filterChain.doFilter(request, response);
                return;
            }
        }
        filterChain.doFilter(request, response);
    }
}