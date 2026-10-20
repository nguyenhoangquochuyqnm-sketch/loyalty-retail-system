package vn.edu.uit.loyalty.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.time.Instant;
import java.util.Locale;
import org.apache.commons.lang3.RandomStringUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.uit.loyalty.IntegrationTest;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.enumeration.AccountStatus;
import vn.edu.uit.loyalty.domain.enumeration.Role;
import vn.edu.uit.loyalty.repository.UserAccountRepository;
import vn.edu.uit.loyalty.security.UserAccountDetailsService.UserAccountDetails;

/**
 * Integration tests for {@link UserAccountDetailsService}.
 */
@Transactional
@IntegrationTest
class DomainUserDetailsServiceIT {

    private static final String USER_ONE_EMAIL = "test-user-one@localhost";
    private static final String USER_TWO_EMAIL = "test-user-two@localhost";
    private static final String USER_LOCKED_EMAIL = "test-user-locked@localhost";

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    @Qualifier("userDetailsService")
    private UserDetailsService domainUserDetailsService;

    private UserAccount userOne;

    public UserAccount createUserOne() {
        return new UserAccount()
            .email(USER_ONE_EMAIL)
            .passwordHash(RandomStringUtils.insecure().nextAlphanumeric(60))
            .name("User One")
            .role(Role.CUSTOMER)
            .status(AccountStatus.ACTIVE)
            .emailVerified(true)
            .createdAt(Instant.now());
    }

    public UserAccount createUserTwo() {
        return new UserAccount()
            .email(USER_TWO_EMAIL)
            .passwordHash(RandomStringUtils.insecure().nextAlphanumeric(60))
            .name("User Two")
            .role(Role.ADMIN)
            .status(AccountStatus.ACTIVE)
            .emailVerified(true)
            .createdAt(Instant.now());
    }

    public UserAccount createUserLocked() {
        return new UserAccount()
            .email(USER_LOCKED_EMAIL)
            .passwordHash(RandomStringUtils.insecure().nextAlphanumeric(60))
            .name("User Locked")
            .role(Role.CUSTOMER)
            .status(AccountStatus.LOCKED)
            .emailVerified(false)
            .createdAt(Instant.now());
    }

    @BeforeEach
    void init() {
        userOne = userAccountRepository.saveAndFlush(createUserOne());
        userAccountRepository.saveAndFlush(createUserTwo());
        userAccountRepository.saveAndFlush(createUserLocked());
    }

    @AfterEach
    void cleanup() {
        userAccountRepository.deleteAll();
    }

    @Test
    void assertThatUserAccountCanBeFoundByEmail() {
        UserDetails userDetails = domainUserDetailsService.loadUserByUsername(USER_ONE_EMAIL);
        assertThat(userDetails).isNotNull();
        assertThat(userDetails.getUsername()).isEqualTo(USER_ONE_EMAIL);
        assertThat(userDetails.getAuthorities()).extracting(GrantedAuthority::getAuthority).containsExactly("ROLE_CUSTOMER");

        assertThat(userDetails).isInstanceOf(UserAccountDetails.class);
        UserAccountDetails userAccountWithId = (UserAccountDetails) userDetails;
        assertThat(userAccountWithId.getId()).isEqualTo(userOne.getId());
    }

    @Test
    void assertThatUserAccountCanBeFoundByEmailIgnoreCase() {
        UserDetails userDetails = domainUserDetailsService.loadUserByUsername(USER_ONE_EMAIL.toUpperCase(Locale.ROOT));
        assertThat(userDetails).isNotNull();
        assertThat(userDetails.getUsername()).isEqualTo(USER_ONE_EMAIL);
    }

    @Test
    void assertThatAdminRoleIsMappedCorrectly() {
        UserDetails userDetails = domainUserDetailsService.loadUserByUsername(USER_TWO_EMAIL);
        assertThat(userDetails).isNotNull();
        assertThat(userDetails.getAuthorities()).extracting(GrantedAuthority::getAuthority).containsExactly("ROLE_ADMIN");
    }

    @Test
    void assertThatUserNotActivatedExceptionIsThrownForLockedUsers() {
        assertThatExceptionOfType(UserNotActivatedException.class).isThrownBy(() ->
            domainUserDetailsService.loadUserByUsername(USER_LOCKED_EMAIL)
        );
    }

    @Test
    void assertThatUsernameNotFoundExceptionIsThrownForNonExistingUsers() {
        assertThatExceptionOfType(UsernameNotFoundException.class).isThrownBy(() ->
            domainUserDetailsService.loadUserByUsername("non-existing@localhost")
        );
    }
}
