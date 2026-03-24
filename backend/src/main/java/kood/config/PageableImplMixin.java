package kood.config;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.data.domain.Sort;

/**
 * Jackson mixin to allow deserialization of
 * org.springframework.data.domain.Pageable.
 * This handles PageRequest and other Pageable implementations.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public abstract class PageableImplMixin {

    @JsonCreator(mode = JsonCreator.Mode.PROPERTIES)
    public PageableImplMixin(
            @JsonProperty("pageNumber") int pageNumber,
            @JsonProperty("pageSize") int pageSize,
            @JsonProperty("offset") long offset,
            @JsonProperty("paged") boolean paged,
            @JsonProperty("unpaged") boolean unpaged,
            @JsonProperty("sort") Sort sort) {
        // mixin only - constructor body ignored
    }
}
