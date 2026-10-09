package vn.edu.uit.loyalty.security;

import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.enumeration.AccountStatus;
import vn.edu.uit.loyalty.repository.UserAccountRepository;

/**
 * Authenticate a user from the database.
 */
@Service("userDetailsService")
public class DomainUserDetailsService implements UserDetailsService {

    private static final Logger LOG = LoggerFactory.getLogger(DomainUserDetailsService.class);

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) {
        LOG.debug("Authenticating {}", email);

        return userAccountRepository
            .findOneByEmailIgnoreCase(email)
            .map(account -> createSpringSecurityUserAccount(email, account))
            .orElseThrow(() -> new UsernameNotFoundException("User with email " + email + " was not found in the database"));
    }

    private org.springframework.security.core.userdetails.User createSpringSecurityUserAccount(String email, UserAccount userAccount) {
        if (userAccount.getStatus() != AccountStatus.ACTIVE) {
            throw new UserNotActivatedException("User account " + userAccount.getName() + " is not active");
        }
        return UserAccountWithId.fromUserAccount(userAccount);
    }

    /**
     * Authenticate Principal with extra information (Id)
     */
    public static class UserAccountWithId extends org.springframework.security.core.userdetails.User {

        private final Long id;

        public UserAccountWithId(String login, String password, Collection<? extends GrantedAuthority> authorities, Long id) {
            super(login, password, authorities);
            this.id = id;
        }

        public Long getId() {
            return id;
        }

        public static UserAccountWithId fromUserAccount(UserAccount userAccount) {
            return new UserAccountWithId(
                userAccount.getEmail(),
                userAccount.getPasswordHash(),
                List.of(new SimpleGrantedAuthority("ROLE_" + userAccount.getRole().name())),
                userAccount.getId()
            );
        }
    }
}
