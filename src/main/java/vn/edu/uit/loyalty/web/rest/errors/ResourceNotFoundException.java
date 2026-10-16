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
    private final Object id;

    public ResourceNotFoundException() {
        super("Resource does not exist");
        this.entityName = null;
        this.id = null;
    }

    public ResourceNotFoundException(String message) {
        super(message);
        this.entityName = null;
        this.id = null;
    }

    public ResourceNotFoundException(String entityName, Object id) {
        super(String.format("%s with id '%s' does not exist", entityName, id));
        this.entityName = entityName;
        this.id = id;
    }

    public String getEntityName() {
        return entityName;
    }

    public Object getId() {
        return id;
    }
}
