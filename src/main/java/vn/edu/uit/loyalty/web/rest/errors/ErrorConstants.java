package vn.edu.uit.loyalty.web.rest.errors;

/**
 * Application-wide error code constants.
 *
 * <p>
 * These are machine-readable codes used in the standard error response format:
 *
 * <pre>{@code { "error": { "code": "VALIDATION_FAILED", ... } } }</pre>
 */
public final class ErrorConstants {

    // ── Common / Validation ──────────────────────────────────────
    public static final String VALIDATION_ERROR = "VALIDATION_ERROR";
    public static final String CONCURRENCY_FAILURE = "CONCURRENCY_FAILURE";
    public static final String INVALID_DATE_RANGE = "INVALID_DATE_RANGE";

    // ── Authentication / Authorization ───────────────────────────
    public static final String ACCESS_DENIED = "ACCESS_DENIED";
    public static final String FORBIDDEN = "FORBIDDEN";
    public static final String UNAUTHORIZED = "UNAUTHORIZED";
    public static final String MISSING_STORE_ID = "MISSING_STORE_ID";
    public static final String BAD_CREDENTIALS = "BAD_CREDENTIALS";
    public static final String INVALID_CREDENTIALS = "INVALID_CREDENTIALS";
    public static final String INVALID_PASSWORD = "INVALID_PASSWORD";
    public static final String ACCOUNT_UNVERIFIED = "ACCOUNT_UNVERIFIED";
    public static final String INVALID_REFRESH_TOKEN = "INVALID_REFRESH_TOKEN";
    public static final String INVALID_OTP = "INVALID_OTP";
    public static final String OTP_ATTEMPTS_EXCEEDED = "OTP_ATTEMPTS_EXCEEDED";
    public static final String NO_PENDING_REGISTRATION = "NO_PENDING_REGISTRATION";
    public static final String TOKEN_OWNER_MISMATCH = "TOKEN_OWNER_MISMATCH";
    public static final String TOO_MANY_REQUESTS = "TOO_MANY_REQUESTS";

    // ── User Management ─────────────────────────────────────────
    public static final String LOGIN_ALREADY_USED = "LOGIN_ALREADY_USED";
    public static final String EMAIL_ALREADY_USED = "EMAIL_ALREADY_USED";

    // ── HTTP Status Codes ─────────────────────────────────────────
    public static final String NOT_FOUND = "NOT_FOUND";
    public static final String INVALID_TOKEN = "INVALID_TOKEN";

    // ── Invoice ───────────────────────────────────────────────────
    public static final String INVALID_QUANTITY = "INVALID_QUANTITY";
    public static final String INVOICE_NOT_DRAFT = "INVOICE_NOT_DRAFT";
    public static final String EMPTY_ITEMS = "EMPTY_ITEMS";
    public static final String INVOICE_CANCELLED = "INVOICE_CANCELLED";
    public static final String VOUCHER_NO_LONGER_VALID = "VOUCHER_NO_LONGER_VALID";

    // ── Voucher ───────────────────────────────────────────────────
    public static final String VOUCHER_NOT_FOUND = "VOUCHER_NOT_FOUND";
    public static final String VOUCHER_UNAVAILABLE = "VOUCHER_UNAVAILABLE";
    public static final String VOUCHER_OWNER_MISMATCH = "VOUCHER_OWNER_MISMATCH";
    public static final String BELOW_MIN_AMOUNT = "BELOW_MIN_AMOUNT";
    public static final String VOUCHER_ALREADY_APPLIED = "VOUCHER_ALREADY_APPLIED";
    public static final String NO_VOUCHER_APPLIED = "NO_VOUCHER_APPLIED";
    public static final String VOUCHER_NOT_CANCELLABLE = "VOUCHER_NOT_CANCELLABLE";

    // ── Reward & Redemption ───────────────────────────────────────
    public static final String IDEMPOTENCY_KEY_REQUIRED = "IDEMPOTENCY_KEY_REQUIRED";
    public static final String REWARD_NOT_FOUND = "REWARD_NOT_FOUND";
    public static final String INSUFFICIENT_POINTS = "INSUFFICIENT_POINTS";
    public static final String OUT_OF_STOCK = "OUT_OF_STOCK";
    public static final String DUPLICATE_NAME = "DUPLICATE_NAME";
    public static final String VERSION_CONFLICT = "VERSION_CONFLICT";
    public static final String NEGATIVE_STOCK = "NEGATIVE_STOCK";
    public static final String HAS_REDEMPTION_HISTORY = "HAS_REDEMPTION_HISTORY";

    // ── Membership Tier ───────────────────────────────────────────
    public static final String CONFIRMATION_REQUIRED = "CONFIRMATION_REQUIRED";
    public static final String IS_BASE_TIER = "IS_BASE_TIER";
    public static final String HAS_MEMBERS = "HAS_MEMBERS";

    // ── Catalog & Earning Rules ───────────────────────────────────
    public static final String DUPLICATE_CODE = "DUPLICATE_CODE";
    public static final String OVERLAPPING_RULE = "OVERLAPPING_RULE";
    public static final String HAS_HISTORY = "HAS_HISTORY";
    public static final String INVALID_STATUS = "INVALID_STATUS";

    // ── Store & Staff Management ──────────────────────────────────
    public static final String EMAIL_EXISTS = "EMAIL_EXISTS";
    public static final String STORE_INACTIVE = "STORE_INACTIVE";
    public static final String ACCOUNT_LOCKED = "ACCOUNT_LOCKED";
    public static final String MANAGER_NOT_FOUND = "MANAGER_NOT_FOUND";
    public static final String MANAGER_ALREADY_ASSIGNED = "MANAGER_ALREADY_ASSIGNED";
    public static final String STORE_NOT_FOUND = "STORE_NOT_FOUND";
    public static final String STORE_ALREADY_HAS_MANAGER = "STORE_ALREADY_HAS_MANAGER";
    public static final String HAS_TRANSACTION_HISTORY = "HAS_TRANSACTION_HISTORY";

    // ── Reports ───────────────────────────────────────────────────
    public static final String NO_STORE_ASSIGNED = "NO_STORE_ASSIGNED";
    public static final String INVALID_REPORT_TYPE = "INVALID_REPORT_TYPE";
    public static final String REPORT_NOT_ALLOWED = "REPORT_NOT_ALLOWED";
    public static final String SCOPE_VIOLATION = "SCOPE_VIOLATION";

    private ErrorConstants() {}
}
