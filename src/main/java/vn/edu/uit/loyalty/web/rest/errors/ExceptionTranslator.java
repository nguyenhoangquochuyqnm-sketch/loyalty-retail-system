package vn.edu.uit.loyalty.web.rest.errors;

import static org.springframework.core.annotation.AnnotatedElementUtils.findMergedAnnotation;

import jakarta.validation.ConstraintViolationException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageConversionException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import vn.edu.uit.loyalty.config.Constants;
import vn.edu.uit.loyalty.security.UserNotActivatedException;

/**
 * Controller advice to translate server-side exceptions to client-friendly JSON
 * structures.
 *
 * <p>Produces the standard error format:
 * <pre>{@code
 * {
 * "error": {
 * "code": "ERROR_CODE",
 * "message": "Human-readable description",
 * "details": [{ "field": "email", "issue": "Invalid email format" }]
 * }
 * }
 * }</pre>
 */
@ControllerAdvice
public class ExceptionTranslator extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ExceptionTranslator.class);

    @Value("${application.client-app.name:loyaltySystemApp}")
    private String applicationName = "loyaltySystemApp";

    private final Environment env;

    public ExceptionTranslator(Environment env) {
        this.env = env;
    }

    // ──────────────────────────────────────────────────────────────
    // Entry Points
    // ──────────────────────────────────────────────────────────────

    /**
     * Catch-all handler for any unhandled exception.
     */
    @ExceptionHandler
    public ResponseEntity<Object> handleAnyException(Throwable ex, NativeWebRequest request) {
        LOG.debug("Converting Exception to Standard Error Response:", ex);
        if (ex instanceof InternalAuthenticationServiceException && ex.getCause() instanceof ResponseStatusException rse) {
            ex = rse;
        }

        HttpStatus status = this.resolveHttpStatus(ex);
        StandardErrorResponse body = this.buildErrorResponse(ex, request, status);

        return ResponseEntity.status(status).headers(this.buildHeaders(ex)).body(body);
    }

    /**
     * Override Spring MVC's internal exception handling to use the standard error
     * format.
     */
    @Nullable
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
        Exception ex,
        @Nullable Object body,
        HttpHeaders headers,
        HttpStatusCode statusCode,
        WebRequest request
    ) {
        if (body == null || !(body instanceof StandardErrorResponse)) {
            HttpStatus status = HttpStatus.valueOf(statusCode.value());
            body = this.buildErrorResponse(ex, (NativeWebRequest) request, status);
        }
        return super.handleExceptionInternal(ex, body, headers, statusCode, request);
    }

    // ──────────────────────────────────────────────────────────────
    // Response Building
    // ──────────────────────────────────────────────────────────────

    private StandardErrorResponse buildErrorResponse(Throwable ex, NativeWebRequest request, HttpStatus status) {
        String code = this.resolveErrorCode(ex, status);
        String message = this.resolveMessage(ex);
        List<ErrorDetail> details = this.resolveDetails(ex);

        return StandardErrorResponse.of(code, message, details);
    }

    // ──────────────────────────────────────────────────────────────
    // Error Code Resolution
    // ──────────────────────────────────────────────────────────────

    /**
     * Map exceptions to machine-readable error codes.
     */
    private String resolveErrorCode(Throwable ex, HttpStatus status) {
        // Domain-specific service-layer exceptions
        if (ex instanceof vn.edu.uit.loyalty.service.UsernameAlreadyUsedException) return ErrorConstants.LOGIN_ALREADY_USED;
        if (ex instanceof vn.edu.uit.loyalty.service.EmailAlreadyUsedException) return ErrorConstants.EMAIL_EXISTS;
        if (ex instanceof vn.edu.uit.loyalty.service.InvalidPasswordException) return ErrorConstants.INVALID_PASSWORD;

        // Resource Not Found
        if (ex instanceof ResourceNotFoundException) return ErrorConstants.NOT_FOUND;

        // BadRequestAlertException carries an explicit error key
        if (ex instanceof BadRequestAlertException bre) return bre.getErrorKey().toUpperCase();

        // Validation errors
        if (
            ex instanceof MethodArgumentNotValidException ||
            ex instanceof ConstraintViolationException ||
            ex instanceof HttpMessageConversionException
        ) return ErrorConstants.VALIDATION_ERROR;
        if (ex instanceof vn.edu.uit.loyalty.service.InvalidTokenException) return ErrorConstants.INVALID_REFRESH_TOKEN;

        // Security
        if (ex instanceof UserNotActivatedException) return ErrorConstants.ACCOUNT_UNVERIFIED;
        if (ex instanceof AccessDeniedException) return ErrorConstants.ACCESS_DENIED;
        if (ex instanceof BadCredentialsException) return ErrorConstants.INVALID_CREDENTIALS;

        // Concurrency
        if (ex instanceof ConcurrencyFailureException || ex.getCause() instanceof ConcurrencyFailureException) {
            return ErrorConstants.CONCURRENCY_FAILURE;
        }

        // ResponseStatusException may carry a reason as code
        if (ex instanceof ResponseStatusException rse && rse.getReason() != null) return rse.getReason();

        // Fallback: derive from HTTP status
        return status.name();
    }

    // ──────────────────────────────────────────────────────────────
    // Message Resolution
    // ──────────────────────────────────────────────────────────────

    /**
     * Produce a human-readable error message, sanitized for production.
     */
    private String resolveMessage(Throwable ex) {
        // Domain-specific exceptions with fixed messages
        if (ex instanceof vn.edu.uit.loyalty.service.UsernameAlreadyUsedException) return "Login name already used!";
        if (ex instanceof vn.edu.uit.loyalty.service.EmailAlreadyUsedException) return "Email already registered";
        if (ex instanceof vn.edu.uit.loyalty.service.InvalidPasswordException) return "Incorrect password";
        // Resource Not Found
        if (ex instanceof ResourceNotFoundException) return ex.getMessage() != null ? ex.getMessage() : "Resource does not exist";
        // Validation
        if (ex instanceof MethodArgumentNotValidException) return "Method argument not valid";
        if (ex instanceof ConstraintViolationException) return "Constraint violation";
        if (ex instanceof vn.edu.uit.loyalty.service.InvalidTokenException) return ex.getMessage();

        // Security
        if (ex instanceof UserNotActivatedException) return ex.getMessage() != null ? ex.getMessage() : "User account is not activated";
        if (ex instanceof AccessDeniedException) return "Access is denied";
        if (ex instanceof BadCredentialsException) return "Invalid email or password";

        // Concurrency
        if (ex instanceof ConcurrencyFailureException) return "Concurrency failure";

        // BadRequestAlertException carries its title as the message
        if (ex instanceof BadRequestAlertException bre) return bre.getMessage();

        // ResponseStatusException may carry a reason
        if (ex instanceof ResponseStatusException rse && rse.getReason() != null) {
            return switch (rse.getReason()) {
                case ErrorConstants.UNAUTHORIZED -> "User is not authenticated";
                case ErrorConstants.MISSING_STORE_ID -> "Current user does not belong to any store";
                case ErrorConstants.ACCESS_DENIED -> "Access is denied";
                case ErrorConstants.INVALID_QUANTITY -> "Quantity must be at least 1";
                case ErrorConstants.INVOICE_NOT_DRAFT -> "Invoice is already PAID";
                case ErrorConstants.INVOICE_CANCELLED -> "Invoice is CANCELLED";
                case ErrorConstants.EMPTY_ITEMS -> "Invoice must contain at least one item";
                case ErrorConstants.VOUCHER_NOT_FOUND -> "Voucher not found";
                case ErrorConstants.VOUCHER_NO_LONGER_VALID -> "Voucher is no longer valid";
                case ErrorConstants.VOUCHER_UNAVAILABLE -> "Voucher cannot be used";
                case ErrorConstants.VOUCHER_OWNER_MISMATCH -> "Voucher belongs to another customer";
                case ErrorConstants.BELOW_MIN_AMOUNT -> "Invoice total is below minimum amount required";
                case ErrorConstants.VOUCHER_ALREADY_APPLIED -> "Invoice already has a voucher. Remove it first";
                case ErrorConstants.NO_VOUCHER_APPLIED -> "No voucher applied to this invoice";
                case ErrorConstants.VOUCHER_NOT_CANCELLABLE -> "Voucher cannot be cancelled. Only active and non-expired vouchers can be cancelled";
                case ErrorConstants.IDEMPOTENCY_KEY_REQUIRED -> "Idempotency-Key header is required";
                case ErrorConstants.REWARD_NOT_FOUND -> "Reward not found or inactive";
                case ErrorConstants.INSUFFICIENT_POINTS -> "Insufficient points balance";
                case ErrorConstants.OUT_OF_STOCK -> "Reward is out of stock";
                case ErrorConstants.DUPLICATE_NAME -> "Reward name already exists";
                case ErrorConstants.VERSION_CONFLICT -> "Record version conflict, please reload";
                case ErrorConstants.NEGATIVE_STOCK -> "Stock quantity cannot be negative";
                case ErrorConstants.HAS_REDEMPTION_HISTORY -> "Reward has redemption history and cannot be deleted. Deactivate instead";
                case ErrorConstants.CONFIRMATION_REQUIRED -> "Members would be affected and confirmation is required";
                case ErrorConstants.IS_BASE_TIER -> "Base tier cannot be deactivated or deleted";
                case ErrorConstants.HAS_MEMBERS -> "Tier has assigned members or history and cannot be deleted";
                case ErrorConstants.INVALID_DATE_RANGE -> "Start date must not be after end date";
                case ErrorConstants.DUPLICATE_CODE -> "Product code already exists";
                case ErrorConstants.OVERLAPPING_RULE -> "An active rule with identical conditions overlaps in date and time";
                case ErrorConstants.HAS_HISTORY -> "Earning rule has invoice history and cannot be deleted. Deactivate instead";
                case ErrorConstants.INVALID_STATUS -> "Invalid status value";
                case ErrorConstants.FORBIDDEN -> "Access to this resource is forbidden";
                case ErrorConstants.VALIDATION_ERROR -> "Validation error";
                case ErrorConstants.EMAIL_EXISTS -> "Email already registered";
                case ErrorConstants.STORE_INACTIVE -> "Store is inactive";
                case ErrorConstants.ACCOUNT_LOCKED -> "Account is locked";
                case ErrorConstants.MANAGER_NOT_FOUND -> "Store manager not found";
                case ErrorConstants.MANAGER_ALREADY_ASSIGNED -> "Store manager is already assigned to a store";
                case ErrorConstants.STORE_NOT_FOUND -> "Store not found";
                case ErrorConstants.STORE_ALREADY_HAS_MANAGER -> "Store already has an active manager";
                case ErrorConstants.HAS_TRANSACTION_HISTORY -> "Cannot delete cashier with transaction history. Lock the account instead";
                case ErrorConstants.NO_STORE_ASSIGNED -> "No store assigned. Please contact Admin";
                case ErrorConstants.INVALID_REPORT_TYPE -> "Invalid report type";
                case ErrorConstants.REPORT_NOT_ALLOWED -> "Current role is not allowed to view this report type";
                case ErrorConstants.SCOPE_VIOLATION -> "Cannot access report data outside your assigned store scope";
                case ErrorConstants.INVALID_OTP -> "OTP does not match, or has expired or been consumed";
                case ErrorConstants.OTP_ATTEMPTS_EXCEEDED -> "Maximum OTP verification attempts exceeded";
                case ErrorConstants.NO_PENDING_REGISTRATION -> "No pending registration for this email";
                case ErrorConstants.TOKEN_OWNER_MISMATCH -> "Refresh token and access token belong to different users";
                case ErrorConstants.TOO_MANY_REQUESTS -> "Too many requests. Please try again later";
                default -> rse.getReason();
            };
        }

        // Production-safe defaults
        return getProductionSafeMessage(ex);
    }

    /**
     * In production, hide internal details (package names, data-access errors,
     * etc.).
     */
    private String getProductionSafeMessage(Throwable ex) {
        Collection<String> activeProfiles = List.of(env.getActiveProfiles());
        if (activeProfiles.contains(Constants.SPRING_PROFILE_PRODUCTION)) {
            if (ex instanceof HttpMessageConversionException) return "Unable to convert http message";
            if (ex instanceof DataAccessException) return "Failure during data access";
            if (ex.getMessage() != null && containsPackageName(ex.getMessage())) return "Unexpected runtime exception";
        }
        // In dev: prefer cause message, then exception message
        return ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage();
    }

    // ──────────────────────────────────────────────────────────────
    // Details Resolution
    // ──────────────────────────────────────────────────────────────

    /**
     * Extract structured details from validation exceptions.
     * Returns null when there are no details to report.
     */
    @Nullable
    private List<ErrorDetail> resolveDetails(Throwable ex) {
        if (ex instanceof MethodArgumentNotValidException fieldException) {
            return fieldException
                .getBindingResult()
                .getFieldErrors()
                .stream()
                .map(f ->
                    new ErrorDetail(f.getField(), StringUtils.isNotBlank(f.getDefaultMessage()) ? f.getDefaultMessage() : f.getCode())
                )
                .toList();
        }

        if (ex instanceof ConstraintViolationException cve) {
            return cve
                .getConstraintViolations()
                .stream()
                .map(cv -> new ErrorDetail(cv.getPropertyPath().toString(), cv.getMessage()))
                .toList();
        }

        if (
            ex instanceof ErrorResponse errorResponse &&
            errorResponse.getBody().getProperties() != null &&
            !errorResponse.getBody().getProperties().isEmpty()
        ) {
            return List.of(new ErrorDetail(errorResponse.getBody().getProperties()));
        }

        return null;
    }

    // ──────────────────────────────────────────────────────────────
    // HTTP Status Resolution
    // ──────────────────────────────────────────────────────────────

    private HttpStatus resolveHttpStatus(Throwable ex) {
        // Let ErrorResponse (Spring interface) take precedence
        if (ex instanceof ErrorResponse err) return HttpStatus.valueOf(err.getBody().getStatus());

        // Explicit status mappings where we disagree with Spring defaults
        if (ex instanceof AccessDeniedException || ex instanceof UserNotActivatedException) return HttpStatus.FORBIDDEN;
        if (ex instanceof ConcurrencyFailureException) return HttpStatus.CONFLICT;
        if (ex instanceof BadCredentialsException) return HttpStatus.UNAUTHORIZED;
        if (ex instanceof vn.edu.uit.loyalty.service.InvalidTokenException) return HttpStatus.UNAUTHORIZED;
        if (ex instanceof ConstraintViolationException || ex instanceof HttpMessageConversionException) return HttpStatus.BAD_REQUEST;
        if (ex instanceof ResourceNotFoundException) return HttpStatus.NOT_FOUND;
        if (ex instanceof vn.edu.uit.loyalty.service.EmailAlreadyUsedException) return HttpStatus.CONFLICT;

        // Check @ResponseStatus annotation on the exception class
        return Optional.ofNullable(resolveResponseStatus(ex)).map(ResponseStatus::value).orElse(HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @Nullable
    private ResponseStatus resolveResponseStatus(final Throwable type) {
        final ResponseStatus candidate = findMergedAnnotation(type.getClass(), ResponseStatus.class);
        return candidate == null && type.getCause() != null ? resolveResponseStatus(type.getCause()) : candidate;
    }

    // ──────────────────────────────────────────────────────────────
    // Helpers
    // ──────────────────────────────────────────────────────────────

    /**
     * Build special alert headers for {@link BadRequestAlertException} (frontend toast notifications).
     */
    @Nullable
    private HttpHeaders buildHeaders(Throwable err) {
        if (err instanceof BadRequestAlertException badRequestAlertException) {
            HttpHeaders headers = new HttpHeaders();
            headers.add("X-" + applicationName + "-error", "error." + badRequestAlertException.getErrorKey());
            headers.add(
                "X-" + applicationName + "-params",
                URLEncoder.encode(badRequestAlertException.getEntityName(), StandardCharsets.UTF_8)
            );
            return headers;
        }
        return null;
    }

    // private String extractURI(NativeWebRequest request) {
    // HttpServletRequest nativeRequest =
    // request.getNativeRequest(HttpServletRequest.class);
    // return nativeRequest != null ? nativeRequest.getRequestURI() :
    // StringUtils.EMPTY;
    // }

    private boolean containsPackageName(String message) {
        // This list is for sure not complete
        return Strings.CS.containsAny(message, "org.", "java.", "net.", "jakarta.", "javax.", "com.", "io.", "de.", "vn.edu.uit.loyalty");
    }
}
