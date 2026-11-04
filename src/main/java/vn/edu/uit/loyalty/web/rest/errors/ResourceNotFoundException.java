package vn.edu.uit.loyalty.web.rest.errors;

import java.io.Serial;

/**
 * Exception thrown when a requested resource does not exist.
 *
 * <p>Produces HTTP 404 with:
 * <pre>{@code
 * {
 * "error": {
 * "code": "NOT_FOUND",
 * "message": "Resource does not exist"
 * }
 * }
 * }</pre>
 */
public class ResourceNotFoundException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    private final String entityName;
    private final String fieldName;
    private final Object fieldValue;

    public ResourceNotFoundException() {
        this("Resource does not exist");
    }

    public ResourceNotFoundException(String message) {
        super(message);
        this.entityName = null;
        this.fieldName = null;
        this.fieldValue = null;
    }

    // Find by primary key (id)
    public ResourceNotFoundException(String entityName, Object id) {
        this(entityName, "id", id);
    }

    // Find by any unique field (e.g. "qrCode", "email", "barcode", "code")
    public ResourceNotFoundException(String entityName, String fieldName, Object fieldValue) {
        super("%s with %s '%s' does not exist".formatted(entityName, fieldName, fieldValue));
        this.entityName = entityName;
        this.fieldName = fieldName;
        this.fieldValue = fieldValue;
    }

    public String getEntityName() {
        return entityName;
    }

    public String getFieldName() {
        return fieldName;
    }

    public Object getFieldValue() {
        return fieldValue;
    }

    // Backward-compatible getter for id
    public Object getId() {
        return fieldValue;
    }
}
