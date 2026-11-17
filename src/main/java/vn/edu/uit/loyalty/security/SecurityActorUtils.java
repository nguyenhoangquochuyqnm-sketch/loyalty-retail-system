package vn.edu.uit.loyalty.security;

import jakarta.annotation.Nullable;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.repository.UserAccountRepository;

/**
 * Utility for resolving the authenticated {@link UserAccount} actor from the security context.
 */
public final class SecurityActorUtils {

    private SecurityActorUtils() {}

    @Nullable
    public static UserAccount resolveCurrentActor(UserAccountRepository userAccountRepository) {
        return SecurityUtils.getCurrentUserId()
            .flatMap(userAccountRepository::findById)
            .or(() -> SecurityUtils.getCurrentUserLogin().flatMap(userAccountRepository::findOneByEmailIgnoreCase))
            .orElse(null);
    }
}
