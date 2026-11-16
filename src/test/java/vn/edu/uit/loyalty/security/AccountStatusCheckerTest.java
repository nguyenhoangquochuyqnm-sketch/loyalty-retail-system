package vn.edu.uit.loyalty.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import vn.edu.uit.loyalty.domain.Store;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.enumeration.AccountStatus;
import vn.edu.uit.loyalty.domain.enumeration.Role;
import vn.edu.uit.loyalty.domain.enumeration.StoreStatus;
import vn.edu.uit.loyalty.repository.UserAccountRepository;

@ExtendWith(MockitoExtension.class)
class AccountStatusCheckerTest {

    private static final Long USER_ID = 20L;

    @Mock
    private UserAccountRepository userAccountRepository;

    @InjectMocks
    private AccountStatusChecker accountStatusChecker;

    @Test
    void check_activeCustomer_noViolation() {
        givenAccount(Role.CUSTOMER, AccountStatus.ACTIVE, null);

        assertThat(accountStatusChecker.check(USER_ID)).isEmpty();
    }

    @Test
    void check_lockedAccount_returnsAccountLocked() {
        givenAccount(Role.CASHIER, AccountStatus.LOCKED, store(StoreStatus.ACTIVE));

        assertThat(accountStatusChecker.check(USER_ID)).contains(AccountStatusChecker.ACCOUNT_LOCKED);
    }

    @Test
    void check_lockedAccountInInactiveStore_reportsLockFirst() {
        givenAccount(Role.STORE_MANAGER, AccountStatus.LOCKED, store(StoreStatus.INACTIVE));

        assertThat(accountStatusChecker.check(USER_ID)).contains(AccountStatusChecker.ACCOUNT_LOCKED);
    }

    @Test
    void check_cashierOfInactiveStore_returnsStoreInactive() {
        givenAccount(Role.CASHIER, AccountStatus.ACTIVE, store(StoreStatus.INACTIVE));

        assertThat(accountStatusChecker.check(USER_ID)).contains(AccountStatusChecker.STORE_INACTIVE);
    }

    @Test
    void check_storeManagerOfInactiveStore_returnsStoreInactive() {
        givenAccount(Role.STORE_MANAGER, AccountStatus.ACTIVE, store(StoreStatus.INACTIVE));

        assertThat(accountStatusChecker.check(USER_ID)).contains(AccountStatusChecker.STORE_INACTIVE);
    }

    @Test
    void check_cashierOfActiveStore_noViolation() {
        givenAccount(Role.CASHIER, AccountStatus.ACTIVE, store(StoreStatus.ACTIVE));

        assertThat(accountStatusChecker.check(USER_ID)).isEmpty();
    }

    @Test
    void check_unassignedStoreManager_noViolation() {
        givenAccount(Role.STORE_MANAGER, AccountStatus.ACTIVE, null);

        assertThat(accountStatusChecker.check(USER_ID)).isEmpty();
    }

    @Test
    void check_unknownAccount_returnsAccountNotFound() {
        when(userAccountRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThat(accountStatusChecker.check(USER_ID)).contains(AccountStatusChecker.ACCOUNT_NOT_FOUND);
    }

    private void givenAccount(Role role, AccountStatus status, Store store) {
        UserAccount account = UserAccount.builder().id(USER_ID).role(role).status(status).store(store).build();
        when(userAccountRepository.findById(USER_ID)).thenReturn(Optional.of(account));
    }

    private static Store store(StoreStatus status) {
        return Store.builder().id(1L).name("Store ABC").status(status).build();
    }
}
