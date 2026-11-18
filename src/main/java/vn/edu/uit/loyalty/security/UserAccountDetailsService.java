package vn.edu.uit.loyalty.security;

import java.util.*;
import lombok.Getter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.enumeration.AccountStatus;
import vn.edu.uit.loyalty.domain.enumeration.Role;
import vn.edu.uit.loyalty.domain.enumeration.StoreStatus;
import vn.edu.uit.loyalty.repository.UserAccountRepository;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;

/**
 * Authenticate a user from the database.
 */
@Service("userDetailsService")
public class UserAccountDetailsService implements UserDetailsService {

    private static final Logger LOG = LoggerFactory.getLogger(UserAccountDetailsService.class);

    @Autowired
    private UserAccountRepository userAccountRepository;

    // This method load UserDetails (UserAccountDetails which include extra info
    // like id, role, storeId, memberId) for authentication
    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) {
        LOG.debug("Authenticating {}", email);

        return userAccountRepository
            .findOneByEmailIgnoreCase(email)
            .map(account -> createSpringSecurityUserAccount(account))
            .orElseThrow(() -> new UsernameNotFoundException("User with email " + email + " was not found in the database"));
    }

    // This method create SpringSecurity UserAccountDetails (the static class below)
    // from UserAccount
    private org.springframework.security.core.userdetails.User createSpringSecurityUserAccount(UserAccount userAccount) {
        if (userAccount.getStatus() != AccountStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorConstants.ACCOUNT_LOCKED);
        }
        if (
            (userAccount.getRole() == Role.CASHIER || userAccount.getRole() == Role.STORE_MANAGER) &&
            (userAccount.getStore() == null || userAccount.getStore().getStatus() != StoreStatus.ACTIVE)
        ) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorConstants.STORE_INACTIVE);
        }
        return UserAccountDetails.fromUserAccount(userAccount);
    }

    /**
     * Authenticate Principal with extra information
     */
    @Getter
    public static class UserAccountDetails extends org.springframework.security.core.userdetails.User {

        private final Long id;
        private final Role role;
        private final Long storeId;
        private final Long memberId;

        public UserAccountDetails(
            String email,
            String password,
            Collection<? extends GrantedAuthority> authorities,
            Long id,
            Role role,
            Long storeId,
            Long memberId
        ) {
            super(email, password, authorities);
            this.id = id;
            this.role = role;
            this.storeId = storeId;
            this.memberId = memberId;
        }

        // This method create SpringSecurity UserAccountDetails from UserAccount
        public static UserAccountDetails fromUserAccount(UserAccount userAccount) {
            Long storeId = null;
            if (userAccount.getRole() == Role.CASHIER || userAccount.getRole() == Role.STORE_MANAGER) {
                storeId = userAccount.getStore() != null ? userAccount.getStore().getId() : null;
            }

            Long memberId = null;
            if (userAccount.getRole() == Role.CUSTOMER) {
                memberId = userAccount.getMember() != null ? userAccount.getMember().getId() : null;
            }

            return new UserAccountDetails(
                userAccount.getEmail(),
                userAccount.getPasswordHash(),
                List.of(new SimpleGrantedAuthority("ROLE_" + userAccount.getRole().name())),
                userAccount.getId(),
                userAccount.getRole(),
                storeId,
                memberId
            );
        }
    }
}
