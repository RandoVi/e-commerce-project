package kood.config;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.data.domain.Sort;

/**
 * Jackson mixin to allow deserialization of
 * org.springframework.data.domain.Sort.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public abstract class SortImplMixin {

    @JsonCreator(mode = JsonCreator.Mode.PROPERTIES)
    public SortImplMixin(
            @JsonProperty("orders") Sort.Order[] orders,
            @JsonProperty("unsorted") boolean unsorted,
            @JsonProperty("empty") boolean empty) {
        // mixin only - constructor body ignored
    }
}
