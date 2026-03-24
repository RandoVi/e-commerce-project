package kood.security.util.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import kood.security.util.enums.TwoFactorStatus;
import kood.security.auth.entity.UserInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Objects;

import static org.mockito.Mockito.*;

/**
 * Test suite for AdminTwoFactorEnforcementFilter
 * 
 * Tests verify that:
 * 1. Admin users with 2FA enabled can access /api/admin/* endpoints
 * 2. Admin users without 2FA enabled receive 403 Forbidden
 * 3. Non-admin users can pass through admin endpoints (handled by authorization
 * later)
 * 4. /api/auth/2fa/** endpoints are accessible without 2FA
 * 5. Requests to non-admin paths are not checked
 */

class AdminTwoFactorEnforcementFilterTest {

    private AdminTwoFactorEnforcementFilter filter;

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @Mock
    private FilterChain filterChain;

    @Mock
    private PrintWriter printWriter;

    @BeforeEach
    void setUp() throws IOException {
        MockitoAnnotations.openMocks(this);
        filter = new AdminTwoFactorEnforcementFilter();
        when(response.getWriter()).thenReturn(printWriter);
    }

    @Test
    void testAdminWithEnabledTwoFactor_Allowed() throws ServletException, IOException {
        // Setup: Admin user with 2FA enabled
        when(request.getRequestURI()).thenReturn("/api/admin/dashboard");
        when(request.getMethod()).thenReturn("GET");

        // Create a real UserInfo object with 2FA enabled
        UserInfo user = new UserInfo();
        user.setEmail("admin@test.com");
        user.setTwoFactorStatus(TwoFactorStatus.ENABLED);
        user.setRoles(new java.util.ArrayList<>(java.util.Collections.singletonList("ADMIN")));

        Collection<GrantedAuthority> authorities = Collections.singletonList(
                new SimpleGrantedAuthority("ROLE_ADMIN"));
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                user, null, authorities);

        SecurityContext securityContext = mock(SecurityContext.class);
        SecurityContextHolder.setContext(securityContext);
        when(securityContext.getAuthentication()).thenReturn(authentication);

        // Execute
        filter.doFilterInternal(Objects.requireNonNull(request), Objects.requireNonNull(response),
                Objects.requireNonNull(filterChain));

        // Assert: Should continue to next filter
        verify(filterChain).doFilter(request, response);
        verify(response, never()).setStatus(403);
    }

    @Test
    void testAdminWithoutTwoFactor_Denied() throws ServletException, IOException {
        // Setup: Admin user with 2FA disabled
        when(request.getRequestURI()).thenReturn("/api/admin/dashboard");
        when(request.getMethod()).thenReturn("GET");

        // Create a real UserInfo object with 2FA disabled
        UserInfo user = new UserInfo();
        user.setEmail("admin@test.com");
        user.setTwoFactorStatus(TwoFactorStatus.DISABLED);
        user.setRoles(new ArrayList<>(Collections.singletonList("ADMIN")));

        Collection<GrantedAuthority> authorities = Collections.singletonList(
                new SimpleGrantedAuthority("ROLE_ADMIN"));
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                user, null, authorities);

        SecurityContext securityContext = mock(SecurityContext.class);
        SecurityContextHolder.setContext(securityContext);
        when(securityContext.getAuthentication()).thenReturn(authentication);

        when(response.getContentType()).thenReturn("application/json");

        // Execute
        filter.doFilterInternal(Objects.requireNonNull(request), Objects.requireNonNull(response),
                Objects.requireNonNull(filterChain));

        // Assert: Should return 403 and not continue filter chain
        verify(response).setStatus(403);
        verify(response).setContentType("application/json");
        verify(filterChain, never()).doFilter(request, response);
    }

    @Test
    void testTwoFactorSetupEndpoint_Allowed() throws ServletException, IOException {
        // Setup: Request to 2FA setup endpoint
        when(request.getRequestURI()).thenReturn("/api/auth/2fa/setup");
        when(request.getMethod()).thenReturn("POST");

        // No authentication required for setup endpoint
        SecurityContext securityContext = mock(SecurityContext.class);
        SecurityContextHolder.setContext(securityContext);
        when(securityContext.getAuthentication()).thenReturn(null);

        // Execute
        filter.doFilterInternal(Objects.requireNonNull(request), Objects.requireNonNull(response),
                Objects.requireNonNull(filterChain));

        // Assert: Should not check 2FA status and continue
        verify(filterChain).doFilter(request, response);
        verify(response, never()).setStatus(403);
    }

    @Test
    void testTwoFactorVerifyEndpoint_Allowed() throws ServletException, IOException {
        // Setup: Request to 2FA verify endpoint
        when(request.getRequestURI()).thenReturn("/api/auth/2fa/verify");
        when(request.getMethod()).thenReturn("POST");

        // No authentication required for verify endpoint
        SecurityContext securityContext = mock(SecurityContext.class);
        SecurityContextHolder.setContext(securityContext);
        when(securityContext.getAuthentication()).thenReturn(null);

        // Execute
        filter.doFilterInternal(Objects.requireNonNull(request), Objects.requireNonNull(response),
                Objects.requireNonNull(filterChain));

        // Assert: Should not check 2FA status and continue
        verify(filterChain).doFilter(request, response);
        verify(response, never()).setStatus(403);
    }

    @Test
    void testNonAdminUser_Allowed() throws ServletException, IOException {
        // Setup: Non-admin user accessing admin endpoint (should be caught by
        // @PreAuthorize later)
        when(request.getRequestURI()).thenReturn("/api/admin/dashboard");
        when(request.getMethod()).thenReturn("GET");

        Collection<GrantedAuthority> authorities = Collections.singletonList(
                new SimpleGrantedAuthority("ROLE_USER"));
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                "user@test.com", null, authorities);

        SecurityContext securityContext = mock(SecurityContext.class);
        SecurityContextHolder.setContext(securityContext);
        when(securityContext.getAuthentication()).thenReturn(authentication);

        // Execute
        filter.doFilterInternal(Objects.requireNonNull(request), Objects.requireNonNull(response),
                Objects.requireNonNull(filterChain));

        // Assert: Should allow (authorization will reject later)
        verify(filterChain).doFilter(request, response);
        verify(response, never()).setStatus(403);
    }

    @Test
    void testNonAdminPath_Allowed() throws ServletException, IOException {
        // Setup: Request to non-admin path
        when(request.getRequestURI()).thenReturn("/api/products");
        when(request.getMethod()).thenReturn("GET");

        SecurityContext securityContext = mock(SecurityContext.class);
        SecurityContextHolder.setContext(securityContext);
        when(securityContext.getAuthentication()).thenReturn(null);

        // Execute
        filter.doFilterInternal(Objects.requireNonNull(request), Objects.requireNonNull(response),
                Objects.requireNonNull(filterChain));

        // Assert: Should not check and continue
        verify(filterChain).doFilter(request, response);
        verify(response, never()).setStatus(403);
    }

    @Test
    void testAdminWithPendingTwoFactor_Denied() throws ServletException, IOException {
        // Setup: Admin user with 2FA in PENDING status
        when(request.getRequestURI()).thenReturn("/api/admin/orders");
        when(request.getMethod()).thenReturn("GET");

        // Create a real UserInfo object with 2FA in PENDING status
        UserInfo user = new UserInfo();
        user.setEmail("admin@test.com");
        user.setTwoFactorStatus(TwoFactorStatus.PENDING);
        user.setRoles(new ArrayList<>(Collections.singletonList("ADMIN")));

        Collection<GrantedAuthority> authorities = Collections.singletonList(
                new SimpleGrantedAuthority("ROLE_ADMIN"));
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                user, null, authorities);

        SecurityContext securityContext = mock(SecurityContext.class);
        SecurityContextHolder.setContext(securityContext);
        when(securityContext.getAuthentication()).thenReturn(authentication);

        when(response.getContentType()).thenReturn("application/json");

        // Execute
        filter.doFilterInternal(Objects.requireNonNull(request), Objects.requireNonNull(response),
                Objects.requireNonNull(filterChain));

        // Assert: Should return 403 (only ENABLED status is allowed)
        verify(response).setStatus(403);
        verify(filterChain, never()).doFilter(request, response);
    }
}
