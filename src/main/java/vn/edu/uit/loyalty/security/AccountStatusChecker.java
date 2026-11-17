package vn.edu.uit.loyalty.security;

import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.enumeration.AccountStatus;
import vn.edu.uit.loyalty.domain.enumeration.Role;
import vn.edu.uit.loyalty.domain.enumeration.StoreStatus;
import vn.edu.uit.loyalty.repository.UserAccountRepository;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;

//Per-request account status check. This makes a lock or a store deactivation take effect immediately, without token denylist.
@Component
public class AccountStatusChecker {

    static final Violation ACCOUNT_NOT_FOUND = new Violation(
        HttpStatus.UNAUTHORIZED,
        ErrorConstants.UNAUTHORIZED,
        "Account no longer exists"
    );
    static final Violation ACCOUNT_LOCKED = new Violation(HttpStatus.FORBIDDEN, ErrorConstants.ACCOUNT_LOCKED, "Account is locked");
    static final Violation STORE_INACTIVE = new Violation(HttpStatus.FORBIDDEN, ErrorConstants.STORE_INACTIVE, "Store is inactive");

    private final UserAccountRepository userAccountRepository;

    public AccountStatusChecker(UserAccountRepository userAccountRepository) {
        this.userAccountRepository = userAccountRepository;
    }

    // Returns a violation if the account is missing/locked or its store is
    // inactive.
    @Transactional(readOnly = true)
    public Optional<Violation> check(Long userId) {
        // findById goes through the Hibernate second-level cache (UserAccount and Store
        // are cached)
        return userAccountRepository
            .findById(userId)
            .map(this::evaluate)
            .orElseGet(() -> Optional.of(ACCOUNT_NOT_FOUND));
    }

    private Optional<Violation> evaluate(UserAccount account) {
        if (account.getStatus() == AccountStatus.LOCKED) {
            return Optional.of(ACCOUNT_LOCKED);
        }
        // STAFF OF AN INACTIVE STORE IS REJECTED
        if (isStoreStaff(account.getRole()) && account.getStore() != null && account.getStore().getStatus() != StoreStatus.ACTIVE) {
            return Optional.of(STORE_INACTIVE);
        }
        return Optional.empty();
    }

    private static boolean isStoreStaff(Role role) {
        return role == Role.CASHIER || role == Role.STORE_MANAGER;
    }

    // Reason a request is rejected by the auth filter
    public record Violation(HttpStatus status, String code, String message) {}
}
