package kood.config;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;

/**
 * Jackson mixin to allow deserialization of
 * org.springframework.data.domain.PageImpl.
 * This mixin enables Jackson to deserialize Spring Data Page objects from JSON.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public abstract class PageImplMixin<T> {

    @JsonCreator(mode = JsonCreator.Mode.PROPERTIES)
    public PageImplMixin(
            @JsonProperty("content") List<T> content,
            @JsonProperty("pageable") Pageable pageable,
            @JsonProperty("totalElements") long totalElements,
            @JsonProperty("last") boolean last,
            @JsonProperty("totalPages") int totalPages,
            @JsonProperty("size") int size,
            @JsonProperty("number") int number,
            @JsonProperty("sort") Sort sort,
            @JsonProperty("first") boolean first,
            @JsonProperty("numberOfElements") int numberOfElements,
            @JsonProperty("empty") boolean empty) {
        // mixin only - constructor body ignored
    }
}
