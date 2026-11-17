package vn.edu.uit.loyalty.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.AuditLog;
import vn.edu.uit.loyalty.domain.Store;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.enumeration.AccountStatus;
import vn.edu.uit.loyalty.domain.enumeration.Role;
import vn.edu.uit.loyalty.domain.enumeration.StoreStatus;
import vn.edu.uit.loyalty.repository.AuditLogRepository;
import vn.edu.uit.loyalty.repository.InvoiceRepository;
import vn.edu.uit.loyalty.repository.RefreshTokenRepository;
import vn.edu.uit.loyalty.repository.StoreRepository;
import vn.edu.uit.loyalty.repository.UserAccountRepository;
import vn.edu.uit.loyalty.security.SecurityUtils;
import vn.edu.uit.loyalty.service.dto.request.CreateCashierRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateAccountStatusRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateCashierRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.AccountStatusResponseDTO;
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

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private InvoiceRepository invoiceRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private MailService mailService;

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

    @Test
    void createCashier_ValidRequest_HashesPasswordSavesActiveCashierInManagersStoreAndSendsEmail() {
        Store store = createStore(1L, "Store ABC", StoreStatus.ACTIVE);
        CreateCashierRequestDTO request = new CreateCashierRequestDTO("  Le Thi C  ", "  C@Store.com ", "tempPass123");

        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(userAccountRepository.existsByEmailIgnoreCase("c@store.com")).thenReturn(false);
        when(passwordEncoder.encode("tempPass123")).thenReturn("$2a$10$hashedPassword");
        when(userAccountRepository.saveAndFlush(any(UserAccount.class))).thenAnswer(invocation -> {
            UserAccount arg = invocation.getArgument(0);
            arg.setId(25L);
            return arg;
        });

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(1L));

            CashierResponseDTO result = cashierService.createCashier(request);

            ArgumentCaptor<UserAccount> captor = ArgumentCaptor.forClass(UserAccount.class);
            verify(userAccountRepository).saveAndFlush(captor.capture());
            UserAccount persisted = captor.getValue();
            assertThat(persisted.getName()).isEqualTo("Le Thi C");
            assertThat(persisted.getEmail()).isEqualTo("c@store.com");
            assertThat(persisted.getPasswordHash()).isEqualTo("$2a$10$hashedPassword");
            assertThat(persisted.getRole()).isEqualTo(Role.CASHIER);
            assertThat(persisted.getStatus()).isEqualTo(AccountStatus.ACTIVE);
            assertThat(persisted.getEmailVerified()).isTrue();
            assertThat(persisted.getCreatedAt()).isNotNull();
            assertThat(persisted.getStore()).isSameAs(store);

            assertThat(result.id()).isEqualTo(25L);
            assertThat(result.name()).isEqualTo("Le Thi C");
            assertThat(result.email()).isEqualTo("c@store.com");
            assertThat(result.status()).isEqualTo(AccountStatus.ACTIVE);
            assertThat(result.createdAt()).isNull();

            verify(mailService).sendStaffCredentialsEmail("c@store.com", "Le Thi C", "Cashier", "tempPass123");
        }
    }

    @Test
    void createCashier_MissingStoreIdInJwt_ThrowsForbiddenMissingStoreId() {
        CreateCashierRequestDTO request = new CreateCashierRequestDTO("Le Thi C", "c@store.com", "tempPass123");

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.empty());

            assertThatThrownBy(() -> cashierService.createCashier(request))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
                    assertThat(rse.getReason()).isEqualTo(ErrorConstants.MISSING_STORE_ID);
                });

            verifyNoInteractions(storeRepository, userAccountRepository, passwordEncoder, mailService);
        }
    }

    @Test
    void createCashier_StoreNotFoundInDb_ThrowsForbiddenMissingStoreId() {
        CreateCashierRequestDTO request = new CreateCashierRequestDTO("Le Thi C", "c@store.com", "tempPass123");
        when(storeRepository.findById(99L)).thenReturn(Optional.empty());

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(99L));

            assertThatThrownBy(() -> cashierService.createCashier(request))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
                    assertThat(rse.getReason()).isEqualTo(ErrorConstants.MISSING_STORE_ID);
                });

            verifyNoInteractions(userAccountRepository, passwordEncoder, mailService);
        }
    }

    @Test
    void createCashier_StoreInactive_ThrowsForbiddenStoreInactive() {
        Store inactiveStore = createStore(1L, "Store ABC", StoreStatus.INACTIVE);
        CreateCashierRequestDTO request = new CreateCashierRequestDTO("Le Thi C", "c@store.com", "tempPass123");
        when(storeRepository.findById(1L)).thenReturn(Optional.of(inactiveStore));

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(1L));

            assertThatThrownBy(() -> cashierService.createCashier(request))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
                    assertThat(rse.getReason()).isEqualTo(ErrorConstants.STORE_INACTIVE);
                });

            verifyNoInteractions(userAccountRepository, passwordEncoder, mailService);
        }
    }

    @Test
    void createCashier_EmailExists_ThrowsConflictEmailExists() {
        Store store = createStore(1L, "Store ABC", StoreStatus.ACTIVE);
        CreateCashierRequestDTO request = new CreateCashierRequestDTO("Le Thi C", "c@store.com", "tempPass123");

        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(userAccountRepository.existsByEmailIgnoreCase("c@store.com")).thenReturn(true);

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(1L));

            assertThatThrownBy(() -> cashierService.createCashier(request))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(rse.getReason()).isEqualTo(ErrorConstants.EMAIL_EXISTS);
                });

            verify(userAccountRepository, never()).saveAndFlush(any(UserAccount.class));
            verifyNoInteractions(passwordEncoder, mailService);
        }
    }

    @Test
    void createCashier_SaveThrowsDataIntegrityViolation_ThrowsConflictEmailExists() {
        Store store = createStore(1L, "Store ABC", StoreStatus.ACTIVE);
        CreateCashierRequestDTO request = new CreateCashierRequestDTO("Le Thi C", "c@store.com", "tempPass123");

        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(userAccountRepository.existsByEmailIgnoreCase("c@store.com")).thenReturn(false);
        when(passwordEncoder.encode("tempPass123")).thenReturn("$2a$10$hashedPassword");
        when(userAccountRepository.saveAndFlush(any(UserAccount.class))).thenThrow(
            new DataIntegrityViolationException("duplicate key value violates unique constraint \"ux_user_account__email\"")
        );

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(1L));

            assertThatThrownBy(() -> cashierService.createCashier(request))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(rse.getReason()).isEqualTo(ErrorConstants.EMAIL_EXISTS);
                });

            verifyNoInteractions(mailService);
        }
    }

    @Test
    void updateCashier_ValidSameStoreCashier_UpdatesNameAndReturnsDto() {
        Store store = createStore(1L, "Store ABC", StoreStatus.ACTIVE);
        Instant createdAt = Instant.parse("2026-06-15T09:00:00Z");
        UserAccount cashier = createCashier(20L, "Tran Van B", "b@store.com", AccountStatus.ACTIVE, createdAt, store);
        UpdateCashierRequestDTO request = new UpdateCashierRequestDTO("  Le Thi C  ");

        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(userAccountRepository.findWithStoreByIdAndRole(20L, Role.CASHIER)).thenReturn(Optional.of(cashier));
        when(userAccountRepository.saveAndFlush(cashier)).thenReturn(cashier);

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(1L));

            CashierResponseDTO result = cashierService.updateCashier(20L, request);

            assertThat(cashier.getName()).isEqualTo("Le Thi C");
            verify(userAccountRepository).saveAndFlush(cashier);
            assertThat(result).isEqualTo(new CashierResponseDTO(20L, "Le Thi C", "b@store.com", AccountStatus.ACTIVE, createdAt));
            verifyNoInteractions(auditLogRepository, refreshTokenRepository);
        }
    }

    @Test
    void updateCashier_MissingStoreIdInJwt_ThrowsForbiddenMissingStoreId() {
        UpdateCashierRequestDTO request = new UpdateCashierRequestDTO("Le Thi C");

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.empty());

            assertThatThrownBy(() -> cashierService.updateCashier(20L, request))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
                    assertThat(rse.getReason()).isEqualTo(ErrorConstants.MISSING_STORE_ID);
                });

            verifyNoInteractions(storeRepository, userAccountRepository, auditLogRepository);
        }
    }

    @Test
    void updateCashier_StoreInactive_ThrowsForbiddenStoreInactive() {
        Store inactiveStore = createStore(1L, "Store ABC", StoreStatus.INACTIVE);
        UpdateCashierRequestDTO request = new UpdateCashierRequestDTO("Le Thi C");
        when(storeRepository.findById(1L)).thenReturn(Optional.of(inactiveStore));

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(1L));

            assertThatThrownBy(() -> cashierService.updateCashier(20L, request))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
                    assertThat(rse.getReason()).isEqualTo(ErrorConstants.STORE_INACTIVE);
                });

            verifyNoInteractions(userAccountRepository, auditLogRepository);
        }
    }

    @Test
    void updateCashier_CashierNotFound_ThrowsResourceNotFoundException() {
        Store store = createStore(1L, "Store ABC", StoreStatus.ACTIVE);
        UpdateCashierRequestDTO request = new UpdateCashierRequestDTO("Le Thi C");

        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(userAccountRepository.findWithStoreByIdAndRole(99L, Role.CASHIER)).thenReturn(Optional.empty());

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(1L));

            assertThatThrownBy(() -> cashierService.updateCashier(99L, request)).isInstanceOf(ResourceNotFoundException.class);

            verify(userAccountRepository, never()).saveAndFlush(any(UserAccount.class));
            verifyNoInteractions(auditLogRepository);
        }
    }

    @Test
    void updateCashier_BelongsToAnotherStore_LogsSecurityViolationAndThrowsForbidden() {
        Store managerStore = createStore(1L, "Store ABC", StoreStatus.ACTIVE);
        Store otherStore = createStore(2L, "Other Store", StoreStatus.ACTIVE);
        UserAccount cashier = createCashier(20L, "Tran Van B", "b@store.com", AccountStatus.ACTIVE, Instant.now(), otherStore);
        UserAccount actor = UserAccount.builder()
            .id(10L)
            .email("manager@store.com")
            .role(Role.STORE_MANAGER)
            .status(AccountStatus.ACTIVE)
            .build();
        UpdateCashierRequestDTO request = new UpdateCashierRequestDTO("Le Thi C");

        when(storeRepository.findById(1L)).thenReturn(Optional.of(managerStore));
        when(userAccountRepository.findWithStoreByIdAndRole(20L, Role.CASHIER)).thenReturn(Optional.of(cashier));
        when(userAccountRepository.findById(10L)).thenReturn(Optional.of(actor));

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(1L));
            mockedSecurity.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.of(10L));

            assertThatThrownBy(() -> cashierService.updateCashier(20L, request))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
                    assertThat(rse.getReason()).isEqualTo(ErrorConstants.FORBIDDEN);
                });

            verify(userAccountRepository, never()).saveAndFlush(any(UserAccount.class));
            verify(auditLogRepository).saveAndFlush(any(AuditLog.class));
        }
    }

    @Test
    void updateCashierStatus_LockSameStoreCashier_UpdatesStatusRevokesRefreshTokensAndWritesAuditLog() {
        Store store = createStore(1L, "Store ABC", StoreStatus.ACTIVE);
        UserAccount cashier = createCashier(20L, "Tran Van B", "b@store.com", AccountStatus.ACTIVE, Instant.now(), store);
        UserAccount actor = UserAccount.builder()
            .id(10L)
            .email("manager@store.com")
            .role(Role.STORE_MANAGER)
            .status(AccountStatus.ACTIVE)
            .build();

        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(userAccountRepository.findWithStoreByIdAndRole(20L, Role.CASHIER)).thenReturn(Optional.of(cashier));
        when(userAccountRepository.saveAndFlush(cashier)).thenReturn(cashier);
        when(userAccountRepository.findById(10L)).thenReturn(Optional.of(actor));

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(1L));
            mockedSecurity.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.of(10L));

            AccountStatusResponseDTO result = cashierService.updateCashierStatus(
                20L,
                new UpdateAccountStatusRequestDTO(AccountStatus.LOCKED)
            );

            assertThat(result).isEqualTo(new AccountStatusResponseDTO(20L, AccountStatus.LOCKED));
            assertThat(cashier.getStatus()).isEqualTo(AccountStatus.LOCKED);

            verify(refreshTokenRepository).revokeAllByUserId(eq(20L), any(Instant.class));

            ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
            verify(auditLogRepository).save(logCaptor.capture());
            AuditLog log = logCaptor.getValue();
            assertThat(log.getAction()).isEqualTo("CASHIER_STATUS_UPDATED");
            assertThat(log.getEntityType()).isEqualTo("USER_ACCOUNT");
            assertThat(log.getEntityId()).isEqualTo(20L);
            assertThat(log.getOldValue()).isEqualTo("ACTIVE");
            assertThat(log.getNewValue()).isEqualTo("LOCKED");
            assertThat(log.getCreatedAt()).isNotNull();
            assertThat(log.getActor()).isEqualTo(actor);
        }
    }

    @Test
    void updateCashierStatus_UnlockSameStoreCashier_UpdatesStatusDoesNotRevokeTokensAndWritesAuditLog() {
        Store store = createStore(1L, "Store ABC", StoreStatus.ACTIVE);
        UserAccount cashier = createCashier(20L, "Tran Van B", "b@store.com", AccountStatus.LOCKED, Instant.now(), store);
        UserAccount actor = UserAccount.builder()
            .id(10L)
            .email("manager@store.com")
            .role(Role.STORE_MANAGER)
            .status(AccountStatus.ACTIVE)
            .build();

        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(userAccountRepository.findWithStoreByIdAndRole(20L, Role.CASHIER)).thenReturn(Optional.of(cashier));
        when(userAccountRepository.saveAndFlush(cashier)).thenReturn(cashier);
        when(userAccountRepository.findOneByEmailIgnoreCase("manager@store.com")).thenReturn(Optional.of(actor));

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(1L));
            mockedSecurity.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.empty());
            mockedSecurity.when(SecurityUtils::getCurrentUserLogin).thenReturn(Optional.of("manager@store.com"));

            AccountStatusResponseDTO result = cashierService.updateCashierStatus(
                20L,
                new UpdateAccountStatusRequestDTO(AccountStatus.ACTIVE)
            );

            assertThat(result).isEqualTo(new AccountStatusResponseDTO(20L, AccountStatus.ACTIVE));
            assertThat(cashier.getStatus()).isEqualTo(AccountStatus.ACTIVE);
            verifyNoInteractions(refreshTokenRepository);

            ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
            verify(auditLogRepository).save(logCaptor.capture());
            AuditLog log = logCaptor.getValue();
            assertThat(log.getAction()).isEqualTo("CASHIER_STATUS_UPDATED");
            assertThat(log.getEntityType()).isEqualTo("USER_ACCOUNT");
            assertThat(log.getEntityId()).isEqualTo(20L);
            assertThat(log.getOldValue()).isEqualTo("LOCKED");
            assertThat(log.getNewValue()).isEqualTo("ACTIVE");
            assertThat(log.getActor()).isEqualTo(actor);
        }
    }

    @Test
    void updateCashierStatus_MissingStoreIdInJwt_ThrowsForbiddenMissingStoreId() {
        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.empty());

            assertThatThrownBy(() -> cashierService.updateCashierStatus(20L, new UpdateAccountStatusRequestDTO(AccountStatus.LOCKED)))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
                    assertThat(rse.getReason()).isEqualTo(ErrorConstants.MISSING_STORE_ID);
                });

            verifyNoInteractions(storeRepository, userAccountRepository, refreshTokenRepository, auditLogRepository);
        }
    }

    @Test
    void updateCashierStatus_StoreInactive_ThrowsForbiddenStoreInactive() {
        Store inactiveStore = createStore(1L, "Store ABC", StoreStatus.INACTIVE);
        when(storeRepository.findById(1L)).thenReturn(Optional.of(inactiveStore));

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(1L));

            assertThatThrownBy(() -> cashierService.updateCashierStatus(20L, new UpdateAccountStatusRequestDTO(AccountStatus.LOCKED)))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
                    assertThat(rse.getReason()).isEqualTo(ErrorConstants.STORE_INACTIVE);
                });

            verifyNoInteractions(userAccountRepository, refreshTokenRepository, auditLogRepository);
        }
    }

    @Test
    void updateCashierStatus_CashierNotFound_ThrowsResourceNotFoundException() {
        Store store = createStore(1L, "Store ABC", StoreStatus.ACTIVE);
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(userAccountRepository.findWithStoreByIdAndRole(99L, Role.CASHIER)).thenReturn(Optional.empty());

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(1L));

            assertThatThrownBy(() ->
                cashierService.updateCashierStatus(99L, new UpdateAccountStatusRequestDTO(AccountStatus.LOCKED))
            ).isInstanceOf(ResourceNotFoundException.class);

            verify(userAccountRepository, never()).saveAndFlush(any(UserAccount.class));
            verifyNoInteractions(refreshTokenRepository, auditLogRepository);
        }
    }

    @Test
    void updateCashierStatus_BelongsToAnotherStore_LogsSecurityViolationAndThrowsForbidden() {
        Store managerStore = createStore(1L, "Store ABC", StoreStatus.ACTIVE);
        Store otherStore = createStore(2L, "Other Store", StoreStatus.ACTIVE);
        UserAccount cashier = createCashier(20L, "Tran Van B", "b@store.com", AccountStatus.ACTIVE, Instant.now(), otherStore);

        when(storeRepository.findById(1L)).thenReturn(Optional.of(managerStore));
        when(userAccountRepository.findWithStoreByIdAndRole(20L, Role.CASHIER)).thenReturn(Optional.of(cashier));

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(1L));
            mockedSecurity.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.empty());
            mockedSecurity.when(SecurityUtils::getCurrentUserLogin).thenReturn(Optional.empty());

            assertThatThrownBy(() -> cashierService.updateCashierStatus(20L, new UpdateAccountStatusRequestDTO(AccountStatus.LOCKED)))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
                    assertThat(rse.getReason()).isEqualTo(ErrorConstants.FORBIDDEN);
                });

            verify(userAccountRepository, never()).saveAndFlush(any(UserAccount.class));
            verifyNoInteractions(refreshTokenRepository);
            verify(auditLogRepository).saveAndFlush(any(AuditLog.class));
            verify(auditLogRepository, never()).save(any(AuditLog.class));
        }
    }

    @Test
    void deleteCashier_NoTransactionHistory_DeletesRefreshTokensDeletesCashierAndWritesAuditLog() {
        Store store = createStore(1L, "Store ABC", StoreStatus.ACTIVE);
        UserAccount cashier = createCashier(20L, "Tran Van B", "b@store.com", AccountStatus.ACTIVE, Instant.now(), store);
        UserAccount actor = UserAccount.builder()
            .id(10L)
            .email("manager@store.com")
            .role(Role.STORE_MANAGER)
            .status(AccountStatus.ACTIVE)
            .build();

        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(userAccountRepository.findWithStoreByIdAndRole(20L, Role.CASHIER)).thenReturn(Optional.of(cashier));
        when(invoiceRepository.existsByCashierId(20L)).thenReturn(false);
        when(userAccountRepository.findById(10L)).thenReturn(Optional.of(actor));

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(1L));
            mockedSecurity.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.of(10L));

            cashierService.deleteCashier(20L);

            InOrder inOrder = inOrder(refreshTokenRepository, userAccountRepository, auditLogRepository);
            inOrder.verify(refreshTokenRepository).deleteAllByUserId(20L);
            inOrder.verify(userAccountRepository).delete(cashier);
            inOrder.verify(userAccountRepository).flush();

            ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
            inOrder.verify(auditLogRepository).save(logCaptor.capture());
            AuditLog log = logCaptor.getValue();
            assertThat(log.getAction()).isEqualTo("CASHIER_DELETED");
            assertThat(log.getEntityType()).isEqualTo("USER_ACCOUNT");
            assertThat(log.getEntityId()).isEqualTo(20L);
            assertThat(log.getOldValue()).isEqualTo("name=Tran Van B, email=b@store.com, status=ACTIVE");
            assertThat(log.getNewValue()).isNull();
            assertThat(log.getCreatedAt()).isNotNull();
            assertThat(log.getActor()).isEqualTo(actor);
        }
    }

    @Test
    void deleteCashier_HasTransactionHistory_ThrowsConflictHasTransactionHistoryAndDoesNotDelete() {
        Store store = createStore(1L, "Store ABC", StoreStatus.ACTIVE);
        UserAccount cashier = createCashier(20L, "Tran Van B", "b@store.com", AccountStatus.ACTIVE, Instant.now(), store);

        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(userAccountRepository.findWithStoreByIdAndRole(20L, Role.CASHIER)).thenReturn(Optional.of(cashier));
        when(invoiceRepository.existsByCashierId(20L)).thenReturn(true);

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(1L));

            assertThatThrownBy(() -> cashierService.deleteCashier(20L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(rse.getReason()).isEqualTo(ErrorConstants.HAS_TRANSACTION_HISTORY);
                });

            verify(userAccountRepository, never()).delete(any(UserAccount.class));
            verify(userAccountRepository, never()).flush();
            verifyNoInteractions(refreshTokenRepository, auditLogRepository);
        }
    }

    @Test
    void deleteCashier_DeleteThrowsDataIntegrityViolation_ThrowsConflictHasTransactionHistory() {
        Store store = createStore(1L, "Store ABC", StoreStatus.ACTIVE);
        UserAccount cashier = createCashier(20L, "Tran Van B", "b@store.com", AccountStatus.ACTIVE, Instant.now(), store);

        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(userAccountRepository.findWithStoreByIdAndRole(20L, Role.CASHIER)).thenReturn(Optional.of(cashier));
        when(invoiceRepository.existsByCashierId(20L)).thenReturn(false);
        doThrow(new DataIntegrityViolationException("fk_invoice__cashier_id")).when(userAccountRepository).flush();

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(1L));

            assertThatThrownBy(() -> cashierService.deleteCashier(20L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(rse.getReason()).isEqualTo(ErrorConstants.HAS_TRANSACTION_HISTORY);
                });

            verify(refreshTokenRepository).deleteAllByUserId(20L);
            verify(userAccountRepository).delete(cashier);
            verifyNoInteractions(auditLogRepository);
        }
    }

    @Test
    void deleteCashier_MissingStoreIdInJwt_ThrowsForbiddenMissingStoreId() {
        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.empty());

            assertThatThrownBy(() -> cashierService.deleteCashier(20L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
                    assertThat(rse.getReason()).isEqualTo(ErrorConstants.MISSING_STORE_ID);
                });

            verifyNoInteractions(storeRepository, userAccountRepository, invoiceRepository, refreshTokenRepository, auditLogRepository);
        }
    }

    @Test
    void deleteCashier_StoreInactive_ThrowsForbiddenStoreInactive() {
        Store inactiveStore = createStore(1L, "Store ABC", StoreStatus.INACTIVE);
        when(storeRepository.findById(1L)).thenReturn(Optional.of(inactiveStore));

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(1L));

            assertThatThrownBy(() -> cashierService.deleteCashier(20L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
                    assertThat(rse.getReason()).isEqualTo(ErrorConstants.STORE_INACTIVE);
                });

            verifyNoInteractions(userAccountRepository, invoiceRepository, refreshTokenRepository, auditLogRepository);
        }
    }

    @Test
    void deleteCashier_CashierNotFound_ThrowsResourceNotFoundException() {
        Store store = createStore(1L, "Store ABC", StoreStatus.ACTIVE);
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(userAccountRepository.findWithStoreByIdAndRole(99L, Role.CASHIER)).thenReturn(Optional.empty());

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(1L));

            assertThatThrownBy(() -> cashierService.deleteCashier(99L)).isInstanceOf(ResourceNotFoundException.class);

            verify(userAccountRepository, never()).delete(any(UserAccount.class));
            verifyNoInteractions(invoiceRepository, refreshTokenRepository, auditLogRepository);
        }
    }

    @Test
    void deleteCashier_BelongsToAnotherStore_LogsSecurityViolationAndThrowsForbidden() {
        Store managerStore = createStore(1L, "Store ABC", StoreStatus.ACTIVE);
        Store otherStore = createStore(2L, "Other Store", StoreStatus.ACTIVE);
        UserAccount cashier = createCashier(20L, "Tran Van B", "b@store.com", AccountStatus.ACTIVE, Instant.now(), otherStore);

        when(storeRepository.findById(1L)).thenReturn(Optional.of(managerStore));
        when(userAccountRepository.findWithStoreByIdAndRole(20L, Role.CASHIER)).thenReturn(Optional.of(cashier));

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(1L));
            mockedSecurity.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.empty());
            mockedSecurity.when(SecurityUtils::getCurrentUserLogin).thenReturn(Optional.empty());

            assertThatThrownBy(() -> cashierService.deleteCashier(20L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
                    assertThat(rse.getReason()).isEqualTo(ErrorConstants.FORBIDDEN);
                });

            verify(userAccountRepository, never()).delete(any(UserAccount.class));
            verifyNoInteractions(invoiceRepository, refreshTokenRepository);
            verify(auditLogRepository).saveAndFlush(any(AuditLog.class));
            verify(auditLogRepository, never()).save(any(AuditLog.class));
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
