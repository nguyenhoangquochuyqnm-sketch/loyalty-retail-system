package vn.edu.uit.loyalty.web.rest.errors;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.io.Serial;
import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;

/**
 * A single detail entry inside the standard error response.
 *
 * <p>
 * For validation errors this carries {@code field} and {@code issue}.
 * For business-rule failures it can carry arbitrary structured data
 * (e.g. {@code "reason": "EXPIRED", "expiredOn": "2026-09-01"}).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@Getter
@Setter
public class ErrorDetail implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** The field name that caused the error (for validation errors). */
    private String field;

    /** A human-readable description of the issue (for validation errors). */
    private String issue;

    /** Arbitrary structured data for business-rule failures. */
    private Map<String, Object> properties;

    public ErrorDetail() {
        super();
    }

    /** Convenience constructor for field-level validation errors. */
    public ErrorDetail(String field, String issue) {
        this.field = field;
        this.issue = issue;
    }

    /** Convenience constructor for arbitrary structured details. */
    public ErrorDetail(Map<String, Object> properties) {
        this.properties = properties;
    }

    /**
     * Unwraps all key-value pairs into the root of this JSON object during serialization.
     */
    @JsonAnyGetter
    public Map<String, Object> getProperties() {
        return properties;
    }

    /**
     * Add an arbitrary key-value pair to the detail, also used by Jackson during deserialization.
     */
    @JsonAnySetter
    public ErrorDetail property(String key, Object value) {
        if (this.properties == null) {
            this.properties = new LinkedHashMap<>();
        }
        this.properties.put(key, value);
        return this;
    }
}
