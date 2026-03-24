package kood.config;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.Module;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

/**
 * Jackson configuration for JSON serialization/deserialization.
 * Handles Java 8 date/time types and Spring Data Page/PageImpl types.
 */
@Configuration
public class JacksonConfig {

    /**
     * Register JavaTimeModule for handling Java 8 date/time types
     * like java.time.Instant, java.time.LocalDateTime, etc.
     */
    @Bean
    public Module javaTimeModule() {
        return new JavaTimeModule();
    }

    /**
     * Configure ObjectMapper with all necessary modules and settings.
     * This ensures proper serialization of date/time types and Page objects.
     */
    @Bean
    public Jackson2ObjectMapperBuilder jackson2ObjectMapperBuilder() {
        Jackson2ObjectMapperBuilder builder = new Jackson2ObjectMapperBuilder();
        builder.modules(javaTimeModule());
        builder.featuresToDisable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        builder.featuresToDisable(SerializationFeature.FAIL_ON_EMPTY_BEANS);
        builder.featuresToDisable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        builder.featuresToEnable(DeserializationFeature.ACCEPT_EMPTY_STRING_AS_NULL_OBJECT);
        return builder;
    }

    /**
     * Customize ObjectMapper bean to include all necessary configurations.
     * Registers mixins for Spring Data Page, Pageable, and Sort deserialization.
     */
    @Bean
    public ObjectMapper objectMapper(Jackson2ObjectMapperBuilder builder) {
        ObjectMapper mapper = builder.build();
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        mapper.disable(SerializationFeature.FAIL_ON_EMPTY_BEANS);
        mapper.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        mapper.enable(DeserializationFeature.ACCEPT_EMPTY_STRING_AS_NULL_OBJECT);

        // Register mixins for Spring Data Page/Pageable/Sort deserialization
        mapper.addMixIn(PageImpl.class, PageImplMixin.class);
        mapper.addMixIn(Pageable.class, PageableImplMixin.class);
        mapper.addMixIn(PageRequest.class, PageableImplMixin.class);
        mapper.addMixIn(Sort.class, SortImplMixin.class);

        return mapper;
    }
}
