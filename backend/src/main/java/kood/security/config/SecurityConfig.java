package kood.security.config;

import java.util.Arrays;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import kood.security.util.filter.JwtAuthFilter;
import kood.security.util.filter.AdminTwoFactorEnforcementFilter;
import kood.security.ratelimit.RateLimitingFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

        private final JwtAuthFilter jwtAuthFilter;
        private final AdminTwoFactorEnforcementFilter adminTwoFactorEnforcementFilter;
        private final RateLimitingFilter rateLimitingFilter;
        private final UserDetailsService userDetailsService;

        public SecurityConfig(JwtAuthFilter jwtAuthFilter,
                        AdminTwoFactorEnforcementFilter adminTwoFactorEnforcementFilter,
                        RateLimitingFilter rateLimitingFilter,
                        UserDetailsService userDetailsService) {
                this.jwtAuthFilter = jwtAuthFilter;
                this.adminTwoFactorEnforcementFilter = adminTwoFactorEnforcementFilter;
                this.rateLimitingFilter = rateLimitingFilter;
                this.userDetailsService = userDetailsService;
        }

        @Bean
        SecurityFilterChain apiSecurity(HttpSecurity http) throws Exception {
                http
                                .securityMatcher("/api/**")
                                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                                .authorizeHttpRequests(auth -> auth
                                                .requestMatchers("/api/auth/**", "/api/oauth/**",
                                                                "/api/2fa/login/verify",
                                                                "/api/recaptcha",
                                                                "/api/password-reset/**", "/api/oauth/**",
                                                                "/api/products/**", "/api/filters/**",
                                                                "/api/cart/**",
                                                                "/api/contact/**",
                                                                "/api/reviews/**",
                                                                "/api/recommendations/**",
                                                                "/api/search/**",
                                                                "/api/files/**",
                                                                "/api/health",
                                                                "/api/address/validate",
                                                                "/api/payment/intent",
                                                                "/api/webhooks/stripe", "/api/orders/checkout",
                                                                "/api/test/**",
                                                                "/api/orders/confirm-payment", "/api/orders/details",
                                                                "/api/orders/number/**", "/actuator/health",
                                                                "/actuator/info",
                                                                "/api/admin/setup/superadmin-credentials")
                                                .permitAll()
                                                .requestMatchers(HttpMethod.GET, "/api/categories/**", "/api/brands/**",
                                                                "/api/product-types/**")
                                                .permitAll()
                                                .requestMatchers("/api/admin/setup/**").authenticated()
                                                .anyRequest().authenticated())
                                .sessionManagement(
                                                sess -> sess.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                                .csrf(csrf -> csrf.disable())
                                .addFilterBefore(rateLimitingFilter, UsernamePasswordAuthenticationFilter.class)
                                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
                                .addFilterAfter(adminTwoFactorEnforcementFilter, JwtAuthFilter.class)
                                .authenticationProvider(authenticationProvider());
                return http.build();
        }

        @Bean
        CorsConfigurationSource corsConfigurationSource() {
                CorsConfiguration configuration = new CorsConfiguration();
                // Allow both HTTP and HTTPS origins for development and production
                configuration.setAllowedOrigins(Arrays.asList(
                                // HTTP origins (development)
                                "http://localhost:3000", "http://127.0.0.1:3000",
                                "http://localhost:3001", "http://127.0.0.1:3001",
                                "http://localhost", "http://127.0.0.1",
                                // HTTPS origins (production / through nginx)
                                "https://localhost", "https://127.0.0.1",
                                "https://localhost:443", "https://127.0.0.1:443",
                                "https://localhost:3000", "https://127.0.0.1:3000",
                                "https://localhost:3001", "https://127.0.0.1:3001"));
                configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
                configuration.setAllowedHeaders(Arrays.asList("*"));
                configuration.setExposedHeaders(
                                Arrays.asList("Authorization", "X-Total-Count", "X-Page-Number", "X-CSRF-TOKEN"));
                configuration.setAllowCredentials(true);
                configuration.setMaxAge(3600L);

                UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
                source.registerCorsConfiguration("/api/**", configuration);
                return source;
        }

        @Bean
        PasswordEncoder passwordEncoder() {
                return new BCryptPasswordEncoder();
        }

        @Bean
        AuthenticationProvider authenticationProvider() {
                DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
                provider.setPasswordEncoder(passwordEncoder());
                return provider;
        }

        @Bean
        AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
                return config.getAuthenticationManager();
        }
}