package vn.edu.uit.loyalty.web.rest.errors;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * Standard error response envelope.
 *
 * <p>Produces the following JSON shape:
 * <pre>{@code
 * {
 * "error": {
 * "code": "ERROR_CODE",
 * "message": "Human-readable description",
 * "details": [
 * { "field": "email", "issue": "Invalid email format" }
 * ]
 * }
 * }
 * }</pre>
 *
 * <p>For business-rule failures, {@code details} may carry structured data:
 * <pre>{@code
 * {
 * "error": {
 * "code": "VOUCHER_EXPIRED",
 * "message": "The voucher has expired",
 * "details": [
 * { "reason": "EXPIRED", "expiredOn": "2026-09-01" }
 * ]
 * }
 * }
 * }</pre>
 */
@Data
@Accessors(chain = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class StandardErrorResponse implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private ErrorBody error;

    public StandardErrorResponse() {
        super();
    }

    public StandardErrorResponse(ErrorBody error) {
        super();
        this.error = error;
    }

    public static StandardErrorResponse of(String code, String message) {
        return new StandardErrorResponse(new ErrorBody(code, message, null));
    }

    public static StandardErrorResponse of(String code, String message, List<ErrorDetail> details) {
        return new StandardErrorResponse(new ErrorBody(code, message, details));
    }

    @Data
    @Accessors(chain = true)
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ErrorBody implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        /** Machine-readable error code (e.g. "VALIDATION_FAILED"). */
        private String code;

        /** Human-readable description of the error. */
        private String message;

        /** Optional list of detail entries (field errors, business-rule data, etc.). */
        @JsonInclude(JsonInclude.Include.NON_EMPTY)
        private List<ErrorDetail> details;

        public ErrorBody() {
            super();
        }

        public ErrorBody(String code, String message, List<ErrorDetail> details) {
            super();
            this.code = code;
            this.message = message;
            this.details = details;
        }
    }
}
