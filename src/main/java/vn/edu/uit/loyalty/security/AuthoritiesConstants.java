package vn.edu.uit.loyalty.security;

/**
 * Constants for Spring Security authorities.
 */
public final class AuthoritiesConstants {

    public static final String ADMIN = "ROLE_ADMIN";

    public static final String ANONYMOUS = "ROLE_ANONYMOUS";

    public static final String CASHIER = "ROLE_CASHIER";

    public static final String STORE_MANAGER = "ROLE_STORE_MANAGER";

    public static final String CUSTOMER = "ROLE_CUSTOMER";

    private AuthoritiesConstants() {}
}
