package vn.edu.uit.loyalty.web.rest.errors;

import java.io.Serial;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/**
 * Exception for REST endpoints that need to signal a 400 Bad Request
 * with an entity name and a machine-readable error key.
 *
 * <p>The {@link ExceptionTranslator} intercepts this and maps it to:
 * <pre>{@code
 * {
 *   "error": {
 *     "code": "{errorKey}",
 *     "message": "{defaultMessage}"
 *   }
 * }
 * }</pre>
 */
public class BadRequestAlertException extends ResponseStatusException {

    @Serial
    private static final long serialVersionUID = 1L;

    private final String entityName;

    private final String errorKey;

    public BadRequestAlertException(String defaultMessage, String entityName, String errorKey) {
        super(HttpStatus.BAD_REQUEST, defaultMessage);
        this.entityName = entityName;
        this.errorKey = errorKey;
    }

    public String getEntityName() {
        return entityName;
    }

    public String getErrorKey() {
        return errorKey;
    }
}
