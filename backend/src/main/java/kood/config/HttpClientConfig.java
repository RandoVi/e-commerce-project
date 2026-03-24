package kood.config;

import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;
import java.time.Duration;
import java.util.Objects;

/**
 * Configuration for HTTP clients and external service integrations
 */
@Configuration
public class HttpClientConfig {

    /**
     * Create RestTemplate bean for making HTTP requests to external services
     * Configured with timeouts
     * 
     * Used for:
     * - IN-ADS address validation service
     * - Other external API integrations
     */
    @Bean
    public RestTemplate restTemplate(RestTemplateBuilder builder) {
        return builder
                .requestFactory(this::clientHttpRequestFactory)
                .build();
    }

    /**
     * Configure SimpleClientHttpRequestFactory with connection and read timeouts
     * Uses Duration for Spring Boot 3.4+ compatibility
     */
    private SimpleClientHttpRequestFactory clientHttpRequestFactory() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Objects.requireNonNull(Duration.ofSeconds(10)));
        factory.setReadTimeout(Objects.requireNonNull(Duration.ofSeconds(30)));
        return factory;
    }
}
