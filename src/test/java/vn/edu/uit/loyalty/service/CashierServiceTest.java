package vn.edu.uit.loyalty.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.AuditLog;
import vn.edu.uit.loyalty.domain.Store;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.enumeration.AccountStatus;
import vn.edu.uit.loyalty.domain.enumeration.Role;
import vn.edu.uit.loyalty.domain.enumeration.StoreStatus;
import vn.edu.uit.loyalty.repository.AuditLogRepository;
import vn.edu.uit.loyalty.repository.StoreRepository;
import vn.edu.uit.loyalty.repository.UserAccountRepository;
import vn.edu.uit.loyalty.security.SecurityUtils;
import vn.edu.uit.loyalty.service.dto.response.CashierResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ResourceNotFoundException;

@ExtendWith(MockitoExtension.class)
class CashierServiceTest {

    @Mock
    private UserAccountRepository userAccountRepository;

    @Mock
    private StoreRepository storeRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    @InjectMocks
    private CashierService cashierService;

    @Test
    void getCashiers_ValidActiveStore_ReturnsMappedCashiersPage() {
        Store store = createStore(1L, "Store ABC", StoreStatus.ACTIVE);
        Instant created1 = Instant.parse("2026-06-15T09:00:00Z");
        Instant created2 = Instant.parse("2026-06-16T10:30:00Z");

        UserAccount cashier1 = createCashier(20L, "Tran Van B", "b@store.com", AccountStatus.ACTIVE, created1, store);
        UserAccount cashier2 = createCashier(21L, "Le Thi C", "c@store.com", AccountStatus.LOCKED, created2, store);

        Pageable expectedPageable = PageRequest.of(0, 20, Sort.by(Sort.Direction.ASC, "id"));
        Page<UserAccount> cashierPage = new PageImpl<>(List.of(cashier1, cashier2), expectedPageable, 2);

        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(userAccountRepository.findByRoleAndStoreId(Role.CASHIER, 1L, expectedPageable)).thenReturn(cashierPage);

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(1L));

            PageResponseDTO<CashierResponseDTO> result = cashierService.getCashiers(1, 20);

            assertThat(result.pagination().page()).isEqualTo(1);
            assertThat(result.pagination().size()).isEqualTo(20);
            assertThat(result.pagination().totalElements()).isEqualTo(2);
            assertThat(result.pagination().totalPages()).isEqualTo(1);
            assertThat(result.data()).hasSize(2);

            CashierResponseDTO first = result.data().get(0);
            assertThat(first.id()).isEqualTo(20L);
            assertThat(first.name()).isEqualTo("Tran Van B");
            assertThat(first.email()).isEqualTo("b@store.com");
            assertThat(first.status()).isEqualTo(AccountStatus.ACTIVE);
            assertThat(first.createdAt()).isEqualTo(created1);

            CashierResponseDTO second = result.data().get(1);
            assertThat(second.id()).isEqualTo(21L);
            assertThat(second.status()).isEqualTo(AccountStatus.LOCKED);
            assertThat(second.createdAt()).isEqualTo(created2);
        }
    }

    @Test
    void getCashiers_EmptyPage_ReturnsEmptyPageResponse() {
        Store store = createStore(1L, "Store ABC", StoreStatus.ACTIVE);
        Pageable expectedPageable = PageRequest.of(0, 20, Sort.by(Sort.Direction.ASC, "id"));

        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(userAccountRepository.findByRoleAndStoreId(Role.CASHIER, 1L, expectedPageable)).thenReturn(Page.empty(expectedPageable));

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(1L));

            PageResponseDTO<CashierResponseDTO> result = cashierService.getCashiers(1, 20);

            assertThat(result.data()).isEmpty();
            assertThat(result.pagination().page()).isEqualTo(1);
            assertThat(result.pagination().size()).isEqualTo(20);
            assertThat(result.pagination().totalElements()).isZero();
            assertThat(result.pagination().totalPages()).isZero();
        }
    }

    @Test
    void getCashiers_PaginationBounds_ClampsPageAndSize() {
        Store store = createStore(1L, "Store ABC", StoreStatus.ACTIVE);
        Pageable minPageable = PageRequest.of(0, 1, Sort.by(Sort.Direction.ASC, "id"));
        Pageable maxPageable = PageRequest.of(1, 100, Sort.by(Sort.Direction.ASC, "id"));

        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(userAccountRepository.findByRoleAndStoreId(Role.CASHIER, 1L, minPageable)).thenReturn(Page.empty(minPageable));
        when(userAccountRepository.findByRoleAndStoreId(Role.CASHIER, 1L, maxPageable)).thenReturn(Page.empty(maxPageable));

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(1L));

            PageResponseDTO<CashierResponseDTO> minResult = cashierService.getCashiers(0, -5);
            assertThat(minResult.pagination().page()).isEqualTo(1);
            assertThat(minResult.pagination().size()).isEqualTo(1);

            PageResponseDTO<CashierResponseDTO> maxResult = cashierService.getCashiers(2, 500);
            assertThat(maxResult.pagination().page()).isEqualTo(2);
            assertThat(maxResult.pagination().size()).isEqualTo(100);
        }
    }

    @Test
    void getCashiers_MissingStoreIdInJwt_ThrowsForbiddenMissingStoreId() {
        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.empty());

            assertThatThrownBy(() -> cashierService.getCashiers(1, 20))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
                    assertThat(rse.getReason()).isEqualTo(ErrorConstants.MISSING_STORE_ID);
                });

            verifyNoInteractions(storeRepository, userAccountRepository);
        }
    }

    @Test
    void getCashiers_StoreNotFoundInDb_ThrowsForbiddenMissingStoreId() {
        when(storeRepository.findById(99L)).thenReturn(Optional.empty());

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(99L));

            assertThatThrownBy(() -> cashierService.getCashiers(1, 20))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
                    assertThat(rse.getReason()).isEqualTo(ErrorConstants.MISSING_STORE_ID);
                });

            verifyNoInteractions(userAccountRepository);
        }
    }

    @Test
    void getCashiers_StoreInactive_ThrowsForbiddenStoreInactive() {
        Store inactiveStore = createStore(1L, "Store ABC", StoreStatus.INACTIVE);
        when(storeRepository.findById(1L)).thenReturn(Optional.of(inactiveStore));

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(1L));

            assertThatThrownBy(() -> cashierService.getCashiers(1, 20))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
                    assertThat(rse.getReason()).isEqualTo(ErrorConstants.STORE_INACTIVE);
                });

            verifyNoInteractions(userAccountRepository);
        }
    }

    @Test
    void resolveScopedCashier_BelongsToManagersStore_ReturnsCashier() {
        Store store = createStore(1L, "Store ABC", StoreStatus.ACTIVE);
        UserAccount cashier = createCashier(20L, "Tran Van B", "b@store.com", AccountStatus.ACTIVE, Instant.now(), store);

        when(userAccountRepository.findWithStoreByIdAndRole(20L, Role.CASHIER)).thenReturn(Optional.of(cashier));

        UserAccount result = cashierService.resolveScopedCashier(20L, 1L);

        assertThat(result).isSameAs(cashier);
        verifyNoInteractions(auditLogRepository);
    }

    @Test
    void resolveScopedCashier_CashierNotFound_ThrowsResourceNotFoundException() {
        when(userAccountRepository.findWithStoreByIdAndRole(99L, Role.CASHIER)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cashierService.resolveScopedCashier(99L, 1L)).isInstanceOf(ResourceNotFoundException.class);

        verifyNoInteractions(auditLogRepository);
    }

    @Test
    void resolveScopedCashier_BelongsToAnotherStore_LogsSecurityViolationAndThrowsForbidden() {
        Store otherStore = createStore(2L, "Other Store", StoreStatus.ACTIVE);
        UserAccount cashier = createCashier(20L, "Tran Van B", "b@store.com", AccountStatus.ACTIVE, Instant.now(), otherStore);
        UserAccount actor = UserAccount.builder()
            .id(10L)
            .email("manager@store.com")
            .role(Role.STORE_MANAGER)
            .status(AccountStatus.ACTIVE)
            .build();

        when(userAccountRepository.findWithStoreByIdAndRole(20L, Role.CASHIER)).thenReturn(Optional.of(cashier));
        when(userAccountRepository.findById(10L)).thenReturn(Optional.of(actor));

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.of(10L));

            assertThatThrownBy(() -> cashierService.resolveScopedCashier(20L, 1L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
                    assertThat(rse.getReason()).isEqualTo(ErrorConstants.FORBIDDEN);
                });

            ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
            verify(auditLogRepository).saveAndFlush(logCaptor.capture());
            AuditLog log = logCaptor.getValue();
            assertThat(log.getAction()).isEqualTo("SECURITY_VIOLATION");
            assertThat(log.getEntityType()).isEqualTo("USER_ACCOUNT");
            assertThat(log.getEntityId()).isEqualTo(20L);
            assertThat(log.getReason()).isEqualTo("Store manager attempted to access cashier from another store");
            assertThat(log.getCreatedAt()).isNotNull();
            assertThat(log.getActor()).isEqualTo(actor);
        }
    }

    @Test
    void resolveScopedCashier_CashierHasNoStore_LogsSecurityViolationAndThrowsForbidden() {
        UserAccount cashier = createCashier(20L, "Tran Van B", "b@store.com", AccountStatus.ACTIVE, Instant.now(), null);

        when(userAccountRepository.findWithStoreByIdAndRole(20L, Role.CASHIER)).thenReturn(Optional.of(cashier));

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.empty());
            mockedSecurity.when(SecurityUtils::getCurrentUserLogin).thenReturn(Optional.empty());

            assertThatThrownBy(() -> cashierService.resolveScopedCashier(20L, 1L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
                    assertThat(rse.getReason()).isEqualTo(ErrorConstants.FORBIDDEN);
                });

            ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
            verify(auditLogRepository).saveAndFlush(logCaptor.capture());
            AuditLog log = logCaptor.getValue();
            assertThat(log.getAction()).isEqualTo("SECURITY_VIOLATION");
            assertThat(log.getEntityType()).isEqualTo("USER_ACCOUNT");
            assertThat(log.getEntityId()).isEqualTo(20L);
            assertThat(log.getActor()).isNull();
        }
    }

    private Store createStore(Long id, String name, StoreStatus status) {
        return Store.builder().id(id).name(name).status(status).createdAt(Instant.parse("2026-01-01T00:00:00Z")).build();
    }

    private UserAccount createCashier(Long id, String name, String email, AccountStatus status, Instant createdAt, Store store) {
        return UserAccount.builder()
            .id(id)
            .name(name)
            .email(email)
            .passwordHash("hashed")
            .role(Role.CASHIER)
            .status(status)
            .emailVerified(true)
            .createdAt(createdAt)
            .store(store)
            .build();
    }
}
