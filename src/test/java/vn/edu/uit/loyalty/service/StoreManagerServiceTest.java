package vn.edu.uit.loyalty.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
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
import vn.edu.uit.loyalty.repository.RefreshTokenRepository;
import vn.edu.uit.loyalty.repository.StoreRepository;
import vn.edu.uit.loyalty.repository.UserAccountRepository;
import vn.edu.uit.loyalty.security.SecurityUtils;
import vn.edu.uit.loyalty.service.dto.request.AssignStoreManagerRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.CreateStoreManagerRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateAccountStatusRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.AccountStatusResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.AssignStoreManagerResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.StoreManagerResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ResourceNotFoundException;

@ExtendWith(MockitoExtension.class)
class StoreManagerServiceTest {

    @Mock
    private UserAccountRepository userAccountRepository;

    @Mock
    private StoreRepository storeRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private MailService mailService;

    @InjectMocks
    private StoreManagerService storeManagerService;

    @Test
    @SuppressWarnings("unchecked")
    void getStoreManagers_NoFilters_ReturnsMappedAssignedAndUnassignedManagers() {
        Instant created1 = Instant.parse("2025-01-15T08:00:00Z");
        Instant created2 = Instant.parse("2025-02-20T09:30:00Z");

        Store store1 = Store.builder()
            .id(1L)
            .name("Store ABC")
            .status(StoreStatus.ACTIVE)
            .createdAt(Instant.parse("2025-01-01T00:00:00Z"))
            .build();
        UserAccount assignedManager = createManager(15L, "Pham Van D", "d@company.com", AccountStatus.ACTIVE, created1, store1);
        UserAccount unassignedManager = createManager(16L, "Nguyen Thi E", "e@company.com", AccountStatus.LOCKED, created2, null);

        Pageable expectedPageable = PageRequest.of(0, 20, Sort.by(Sort.Direction.ASC, "id"));
        Page<UserAccount> managerPage = new PageImpl<>(List.of(assignedManager, unassignedManager), expectedPageable, 2);
        when(userAccountRepository.findAll(any(Specification.class), eq(expectedPageable))).thenReturn(managerPage);

        PageResponseDTO<StoreManagerResponseDTO> result = storeManagerService.getStoreManagers(null, null, null, 1, 20);

        assertThat(result.pagination().page()).isEqualTo(1);
        assertThat(result.pagination().size()).isEqualTo(20);
        assertThat(result.pagination().totalElements()).isEqualTo(2);
        assertThat(result.pagination().totalPages()).isEqualTo(1);
        assertThat(result.data()).hasSize(2);

        StoreManagerResponseDTO first = result.data().get(0);
        assertThat(first.id()).isEqualTo(15L);
        assertThat(first.name()).isEqualTo("Pham Van D");
        assertThat(first.email()).isEqualTo("d@company.com");
        assertThat(first.status()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(first.createdAt()).isEqualTo(created1);
        assertThat(first.store()).isNotNull();
        assertThat(first.store().id()).isEqualTo(1L);
        assertThat(first.store().name()).isEqualTo("Store ABC");

        StoreManagerResponseDTO second = result.data().get(1);
        assertThat(second.id()).isEqualTo(16L);
        assertThat(second.name()).isEqualTo("Nguyen Thi E");
        assertThat(second.email()).isEqualTo("e@company.com");
        assertThat(second.status()).isEqualTo(AccountStatus.LOCKED);
        assertThat(second.createdAt()).isEqualTo(created2);
        assertThat(second.store()).isNull();
    }

    @Test
    @SuppressWarnings("unchecked")
    void getStoreManagers_EmptyPage_ReturnsEmptyPageResponse() {
        Pageable expectedPageable = PageRequest.of(0, 20, Sort.by(Sort.Direction.ASC, "id"));
        when(userAccountRepository.findAll(any(Specification.class), eq(expectedPageable))).thenReturn(Page.empty(expectedPageable));

        PageResponseDTO<StoreManagerResponseDTO> result = storeManagerService.getStoreManagers("  ", null, "  ", 1, 20);

        assertThat(result.data()).isEmpty();
        assertThat(result.pagination().page()).isEqualTo(1);
        assertThat(result.pagination().size()).isEqualTo(20);
        assertThat(result.pagination().totalElements()).isZero();
        assertThat(result.pagination().totalPages()).isZero();
    }

    @Test
    @SuppressWarnings("unchecked")
    void getStoreManagers_PaginationBounds_ClampsPageAndSize() {
        Pageable minPageable = PageRequest.of(0, 1, Sort.by(Sort.Direction.ASC, "id"));
        when(userAccountRepository.findAll(any(Specification.class), eq(minPageable))).thenReturn(Page.empty(minPageable));

        PageResponseDTO<StoreManagerResponseDTO> minResult = storeManagerService.getStoreManagers(null, null, null, 0, -5);
        assertThat(minResult.pagination().page()).isEqualTo(1);
        assertThat(minResult.pagination().size()).isEqualTo(1);

        Pageable maxPageable = PageRequest.of(1, 100, Sort.by(Sort.Direction.ASC, "id"));
        when(userAccountRepository.findAll(any(Specification.class), eq(maxPageable))).thenReturn(Page.empty(maxPageable));

        PageResponseDTO<StoreManagerResponseDTO> maxResult = storeManagerService.getStoreManagers(null, null, null, 2, 500);
        assertThat(maxResult.pagination().page()).isEqualTo(2);
        assertThat(maxResult.pagination().size()).isEqualTo(100);
    }

    @Test
    void getStoreManagers_InvalidStatus_ThrowsBadRequestInvalidStatus() {
        assertThatThrownBy(() -> storeManagerService.getStoreManagers(null, null, "INACTIVE", 1, 20))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.INVALID_STATUS);
            });

        verifyNoInteractions(userAccountRepository);
    }

    @Test
    @SuppressWarnings({ "unchecked", "rawtypes" })
    void getStoreManagers_BlankQAndStatus_BuildsRoleOnlyPredicate() {
        ArgumentCaptor<Specification<UserAccount>> specCaptor = ArgumentCaptor.forClass(Specification.class);
        when(userAccountRepository.findAll(specCaptor.capture(), any(Pageable.class))).thenReturn(Page.empty());

        storeManagerService.getStoreManagers("   ", null, "   ", 1, 20);

        Root<UserAccount> root = mock(Root.class);
        CriteriaQuery<?> query = mock(CriteriaQuery.class);
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        Path rolePath = mock(Path.class);
        Predicate rolePredicate = mock(Predicate.class);
        Predicate combinedPredicate = mock(Predicate.class);

        when(root.get("role")).thenReturn(rolePath);
        when(cb.equal(rolePath, Role.STORE_MANAGER)).thenReturn(rolePredicate);
        when(cb.and(any(Predicate[].class))).thenReturn(combinedPredicate);

        Predicate result = specCaptor.getValue().toPredicate(root, query, cb);

        assertThat(result).isSameAs(combinedPredicate);
        verify(cb).equal(rolePath, Role.STORE_MANAGER);
        verify(cb).and(new Predicate[] { rolePredicate });
    }

    @Test
    @SuppressWarnings({ "unchecked", "rawtypes" })
    void getStoreManagers_WithQUnassignedTrueAndActiveStatus_BuildsAllPredicates() {
        ArgumentCaptor<Specification<UserAccount>> specCaptor = ArgumentCaptor.forClass(Specification.class);
        when(userAccountRepository.findAll(specCaptor.capture(), any(Pageable.class))).thenReturn(Page.empty());

        storeManagerService.getStoreManagers("  Pham ", true, " active ", 1, 20);

        Root<UserAccount> root = mock(Root.class);
        CriteriaQuery<?> query = mock(CriteriaQuery.class);
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        Path rolePath = mock(Path.class);
        Path namePath = mock(Path.class);
        Path emailPath = mock(Path.class);
        Path storePath = mock(Path.class);
        Path statusPath = mock(Path.class);
        Expression<String> lowerName = mock(Expression.class);
        Expression<String> lowerEmail = mock(Expression.class);

        Predicate rolePredicate = mock(Predicate.class);
        Predicate nameLikePredicate = mock(Predicate.class);
        Predicate emailLikePredicate = mock(Predicate.class);
        Predicate searchOrPredicate = mock(Predicate.class);
        Predicate storeNullPredicate = mock(Predicate.class);
        Predicate statusPredicate = mock(Predicate.class);
        Predicate combinedPredicate = mock(Predicate.class);

        when(root.get("role")).thenReturn(rolePath);
        when(root.get("name")).thenReturn(namePath);
        when(root.get("email")).thenReturn(emailPath);
        when(root.get("store")).thenReturn(storePath);
        when(root.get("status")).thenReturn(statusPath);

        when(cb.equal(rolePath, Role.STORE_MANAGER)).thenReturn(rolePredicate);
        when(cb.lower(namePath)).thenReturn(lowerName);
        when(cb.lower(emailPath)).thenReturn(lowerEmail);
        when(cb.like(lowerName, "%pham%")).thenReturn(nameLikePredicate);
        when(cb.like(lowerEmail, "%pham%")).thenReturn(emailLikePredicate);
        when(cb.or(nameLikePredicate, emailLikePredicate)).thenReturn(searchOrPredicate);
        when(cb.isNull(storePath)).thenReturn(storeNullPredicate);
        when(cb.equal(statusPath, AccountStatus.ACTIVE)).thenReturn(statusPredicate);
        when(cb.and(any(Predicate[].class))).thenReturn(combinedPredicate);

        Predicate result = specCaptor.getValue().toPredicate(root, query, cb);

        assertThat(result).isSameAs(combinedPredicate);
        verify(cb).like(lowerName, "%pham%");
        verify(cb).like(lowerEmail, "%pham%");
        verify(cb).isNull(storePath);
        verify(cb).equal(statusPath, AccountStatus.ACTIVE);
        verify(cb).and(new Predicate[] { rolePredicate, searchOrPredicate, storeNullPredicate, statusPredicate });
    }

    @Test
    @SuppressWarnings({ "unchecked", "rawtypes" })
    void getStoreManagers_WithUnassignedFalseAndLockedStatus_BuildsNotNullStoreAndLockedPredicates() {
        ArgumentCaptor<Specification<UserAccount>> specCaptor = ArgumentCaptor.forClass(Specification.class);
        when(userAccountRepository.findAll(specCaptor.capture(), any(Pageable.class))).thenReturn(Page.empty());

        storeManagerService.getStoreManagers(null, false, "LOCKED", 1, 20);

        Root<UserAccount> root = mock(Root.class);
        CriteriaQuery<?> query = mock(CriteriaQuery.class);
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        Path rolePath = mock(Path.class);
        Path storePath = mock(Path.class);
        Path statusPath = mock(Path.class);

        Predicate rolePredicate = mock(Predicate.class);
        Predicate storeNotNullPredicate = mock(Predicate.class);
        Predicate statusPredicate = mock(Predicate.class);
        Predicate combinedPredicate = mock(Predicate.class);

        when(root.get("role")).thenReturn(rolePath);
        when(root.get("store")).thenReturn(storePath);
        when(root.get("status")).thenReturn(statusPath);

        when(cb.equal(rolePath, Role.STORE_MANAGER)).thenReturn(rolePredicate);
        when(cb.isNotNull(storePath)).thenReturn(storeNotNullPredicate);
        when(cb.equal(statusPath, AccountStatus.LOCKED)).thenReturn(statusPredicate);
        when(cb.and(any(Predicate[].class))).thenReturn(combinedPredicate);

        Predicate result = specCaptor.getValue().toPredicate(root, query, cb);

        assertThat(result).isSameAs(combinedPredicate);
        verify(cb).isNotNull(storePath);
        verify(cb).equal(statusPath, AccountStatus.LOCKED);
        verify(cb).and(new Predicate[] { rolePredicate, storeNotNullPredicate, statusPredicate });
    }

    @Test
    void getStoreManager_FoundWithStore_ReturnsMappedDto() {
        Instant createdAt = Instant.parse("2025-01-15T08:00:00Z");
        Store store = Store.builder()
            .id(1L)
            .name("Store ABC")
            .status(StoreStatus.ACTIVE)
            .createdAt(Instant.parse("2025-01-01T00:00:00Z"))
            .build();
        UserAccount manager = createManager(15L, "Pham Van D", "d@company.com", AccountStatus.ACTIVE, createdAt, store);

        when(userAccountRepository.findWithStoreByIdAndRole(15L, Role.STORE_MANAGER)).thenReturn(Optional.of(manager));

        StoreManagerResponseDTO result = storeManagerService.getStoreManager(15L);

        assertThat(result.id()).isEqualTo(15L);
        assertThat(result.name()).isEqualTo("Pham Van D");
        assertThat(result.email()).isEqualTo("d@company.com");
        assertThat(result.status()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(result.createdAt()).isEqualTo(createdAt);
        assertThat(result.store()).isNotNull();
        assertThat(result.store().id()).isEqualTo(1L);
        assertThat(result.store().name()).isEqualTo("Store ABC");
    }

    @Test
    void getStoreManager_FoundWithoutStore_ReturnsDtoWithNullStore() {
        Instant createdAt = Instant.parse("2025-02-20T09:30:00Z");
        UserAccount manager = createManager(16L, "Nguyen Thi E", "e@company.com", AccountStatus.LOCKED, createdAt, null);

        when(userAccountRepository.findWithStoreByIdAndRole(16L, Role.STORE_MANAGER)).thenReturn(Optional.of(manager));

        StoreManagerResponseDTO result = storeManagerService.getStoreManager(16L);

        assertThat(result.id()).isEqualTo(16L);
        assertThat(result.name()).isEqualTo("Nguyen Thi E");
        assertThat(result.email()).isEqualTo("e@company.com");
        assertThat(result.status()).isEqualTo(AccountStatus.LOCKED);
        assertThat(result.createdAt()).isEqualTo(createdAt);
        assertThat(result.store()).isNull();
    }

    @Test
    void getStoreManager_NotFound_ThrowsResourceNotFoundException() {
        when(userAccountRepository.findWithStoreByIdAndRole(99L, Role.STORE_MANAGER)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> storeManagerService.getStoreManager(99L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createStoreManager_WithoutStore_HashesPasswordSavesActiveManagerAndSendsEmail() {
        CreateStoreManagerRequestDTO request = new CreateStoreManagerRequestDTO("  Pham Van D  ", "  D@Company.com ", "tempPass123", null);
        when(userAccountRepository.existsByEmailIgnoreCase("d@company.com")).thenReturn(false);
        when(passwordEncoder.encode("tempPass123")).thenReturn("$2a$10$hashedPassword");
        when(userAccountRepository.saveAndFlush(any(UserAccount.class))).thenAnswer(invocation -> {
            UserAccount arg = invocation.getArgument(0);
            arg.setId(15L);
            return arg;
        });

        StoreManagerResponseDTO result = storeManagerService.createStoreManager(request);

        ArgumentCaptor<UserAccount> captor = ArgumentCaptor.forClass(UserAccount.class);
        verify(userAccountRepository).saveAndFlush(captor.capture());
        UserAccount persisted = captor.getValue();
        assertThat(persisted.getName()).isEqualTo("Pham Van D");
        assertThat(persisted.getEmail()).isEqualTo("d@company.com");
        assertThat(persisted.getPasswordHash()).isEqualTo("$2a$10$hashedPassword");
        assertThat(persisted.getRole()).isEqualTo(Role.STORE_MANAGER);
        assertThat(persisted.getStatus()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(persisted.getEmailVerified()).isTrue();
        assertThat(persisted.getCreatedAt()).isNotNull();
        assertThat(persisted.getStore()).isNull();

        assertThat(result.id()).isEqualTo(15L);
        assertThat(result.name()).isEqualTo("Pham Van D");
        assertThat(result.email()).isEqualTo("d@company.com");
        assertThat(result.status()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(result.createdAt()).isEqualTo(persisted.getCreatedAt());
        assertThat(result.store()).isNull();

        verify(mailService).sendStaffCredentialsEmail("d@company.com", "Pham Van D", "Store Manager", "tempPass123");
        verifyNoInteractions(storeRepository);
    }

    @Test
    void createStoreManager_WithAvailableStore_SavesManagerLinkedToStoreAndSendsEmail() {
        Store store = Store.builder()
            .id(1L)
            .name("Store ABC")
            .status(StoreStatus.ACTIVE)
            .createdAt(Instant.parse("2025-01-01T00:00:00Z"))
            .build();
        CreateStoreManagerRequestDTO request = new CreateStoreManagerRequestDTO("Pham Van D", "d@company.com", "tempPass123", 1L);

        when(userAccountRepository.existsByEmailIgnoreCase("d@company.com")).thenReturn(false);
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(userAccountRepository.existsByStoreIdAndRoleAndStatus(1L, Role.STORE_MANAGER, AccountStatus.ACTIVE)).thenReturn(false);
        when(passwordEncoder.encode("tempPass123")).thenReturn("$2a$10$hashedPassword");
        when(userAccountRepository.saveAndFlush(any(UserAccount.class))).thenAnswer(invocation -> {
            UserAccount arg = invocation.getArgument(0);
            arg.setId(15L);
            return arg;
        });

        StoreManagerResponseDTO result = storeManagerService.createStoreManager(request);

        assertThat(result.id()).isEqualTo(15L);
        assertThat(result.store()).isNotNull();
        assertThat(result.store().id()).isEqualTo(1L);
        assertThat(result.store().name()).isEqualTo("Store ABC");
        verify(mailService).sendStaffCredentialsEmail("d@company.com", "Pham Van D", "Store Manager", "tempPass123");
    }

    @Test
    void createStoreManager_EmailExists_ThrowsConflictEmailExists() {
        CreateStoreManagerRequestDTO request = new CreateStoreManagerRequestDTO("Pham Van D", "d@company.com", "tempPass123", 1L);
        when(userAccountRepository.existsByEmailIgnoreCase("d@company.com")).thenReturn(true);

        assertThatThrownBy(() -> storeManagerService.createStoreManager(request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.EMAIL_EXISTS);
            });

        verify(userAccountRepository, never()).saveAndFlush(any(UserAccount.class));
        verifyNoInteractions(storeRepository, passwordEncoder, mailService);
    }

    @Test
    void createStoreManager_StoreNotFound_ThrowsNotFoundStoreNotFound() {
        CreateStoreManagerRequestDTO request = new CreateStoreManagerRequestDTO("Pham Van D", "d@company.com", "tempPass123", 99L);
        when(userAccountRepository.existsByEmailIgnoreCase("d@company.com")).thenReturn(false);
        when(storeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> storeManagerService.createStoreManager(request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.STORE_NOT_FOUND);
            });

        verify(userAccountRepository, never()).saveAndFlush(any(UserAccount.class));
        verifyNoInteractions(passwordEncoder, mailService);
    }

    @Test
    void createStoreManager_StoreAlreadyHasActiveManager_ThrowsConflictStoreAlreadyHasManager() {
        Store store = Store.builder()
            .id(1L)
            .name("Store ABC")
            .status(StoreStatus.ACTIVE)
            .createdAt(Instant.parse("2025-01-01T00:00:00Z"))
            .build();
        CreateStoreManagerRequestDTO request = new CreateStoreManagerRequestDTO("Pham Van D", "d@company.com", "tempPass123", 1L);

        when(userAccountRepository.existsByEmailIgnoreCase("d@company.com")).thenReturn(false);
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(userAccountRepository.existsByStoreIdAndRoleAndStatus(1L, Role.STORE_MANAGER, AccountStatus.ACTIVE)).thenReturn(true);

        assertThatThrownBy(() -> storeManagerService.createStoreManager(request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.STORE_ALREADY_HAS_MANAGER);
            });

        verify(userAccountRepository, never()).saveAndFlush(any(UserAccount.class));
        verifyNoInteractions(passwordEncoder, mailService);
    }

    @Test
    void createStoreManager_SaveThrowsStoreManagerUniqueIndexViolation_ThrowsConflictStoreAlreadyHasManager() {
        Store store = Store.builder()
            .id(1L)
            .name("Store ABC")
            .status(StoreStatus.ACTIVE)
            .createdAt(Instant.parse("2025-01-01T00:00:00Z"))
            .build();
        CreateStoreManagerRequestDTO request = new CreateStoreManagerRequestDTO("Pham Van D", "d@company.com", "tempPass123", 1L);

        when(userAccountRepository.existsByEmailIgnoreCase("d@company.com")).thenReturn(false);
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(userAccountRepository.existsByStoreIdAndRoleAndStatus(1L, Role.STORE_MANAGER, AccountStatus.ACTIVE)).thenReturn(false);
        when(passwordEncoder.encode("tempPass123")).thenReturn("$2a$10$hashedPassword");
        when(userAccountRepository.saveAndFlush(any(UserAccount.class))).thenThrow(
            new DataIntegrityViolationException("duplicate key value violates unique constraint \"ux_user_account__active_store_manager\"")
        );

        assertThatThrownBy(() -> storeManagerService.createStoreManager(request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.STORE_ALREADY_HAS_MANAGER);
            });

        verifyNoInteractions(mailService);
    }

    @Test
    void createStoreManager_SaveThrowsEmailConstraintViolation_ThrowsConflictEmailExists() {
        CreateStoreManagerRequestDTO request = new CreateStoreManagerRequestDTO("Pham Van D", "d@company.com", "tempPass123", null);

        when(userAccountRepository.existsByEmailIgnoreCase("d@company.com")).thenReturn(false);
        when(passwordEncoder.encode("tempPass123")).thenReturn("$2a$10$hashedPassword");
        when(userAccountRepository.saveAndFlush(any(UserAccount.class))).thenThrow(
            new DataIntegrityViolationException("duplicate key value violates unique constraint \"ux_user_account__email\"")
        );

        assertThatThrownBy(() -> storeManagerService.createStoreManager(request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.EMAIL_EXISTS);
            });

        verifyNoInteractions(mailService);
    }

    @Test
    void updateStoreManagerStatus_LockAssignedManager_KeepsStoreRevokesRefreshTokensAndWritesAuditLog() {
        Store store = Store.builder()
            .id(1L)
            .name("Store ABC")
            .status(StoreStatus.ACTIVE)
            .createdAt(Instant.parse("2025-01-01T00:00:00Z"))
            .build();
        UserAccount manager = createManager(15L, "Pham Van D", "d@company.com", AccountStatus.ACTIVE, Instant.now(), store);
        UserAccount actor = UserAccount.builder()
            .id(99L)
            .email("admin@loyalty.local")
            .role(Role.ADMIN)
            .status(AccountStatus.ACTIVE)
            .build();

        when(userAccountRepository.findWithStoreByIdAndRole(15L, Role.STORE_MANAGER)).thenReturn(Optional.of(manager));
        when(userAccountRepository.saveAndFlush(manager)).thenReturn(manager);
        when(userAccountRepository.findById(99L)).thenReturn(Optional.of(actor));

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.of(99L));

            AccountStatusResponseDTO result = storeManagerService.updateStoreManagerStatus(
                15L,
                new UpdateAccountStatusRequestDTO(AccountStatus.LOCKED)
            );

            assertThat(result).isEqualTo(new AccountStatusResponseDTO(15L, AccountStatus.LOCKED));
            assertThat(manager.getStatus()).isEqualTo(AccountStatus.LOCKED);
            assertThat(manager.getStore()).isSameAs(store);

            verify(userAccountRepository, never()).existsByStoreIdAndRoleAndStatusAndIdNot(any(), any(), any(), any());
            verify(refreshTokenRepository).revokeAllByUserId(eq(15L), any(Instant.class));

            ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
            verify(auditLogRepository).save(logCaptor.capture());
            AuditLog log = logCaptor.getValue();
            assertThat(log.getAction()).isEqualTo("STORE_MANAGER_STATUS_UPDATED");
            assertThat(log.getEntityType()).isEqualTo("USER_ACCOUNT");
            assertThat(log.getEntityId()).isEqualTo(15L);
            assertThat(log.getOldValue()).isEqualTo("ACTIVE");
            assertThat(log.getNewValue()).isEqualTo("LOCKED");
            assertThat(log.getCreatedAt()).isNotNull();
            assertThat(log.getActor()).isEqualTo(actor);
        }
    }

    @Test
    void updateStoreManagerStatus_UnlockAssignedManagerWhenStoreFree_UpdatesStatusDoesNotRevokeTokensAndWritesAuditLog() {
        Store store = Store.builder()
            .id(1L)
            .name("Store ABC")
            .status(StoreStatus.ACTIVE)
            .createdAt(Instant.parse("2025-01-01T00:00:00Z"))
            .build();
        UserAccount manager = createManager(15L, "Pham Van D", "d@company.com", AccountStatus.LOCKED, Instant.now(), store);
        UserAccount actor = UserAccount.builder()
            .id(99L)
            .email("admin@loyalty.local")
            .role(Role.ADMIN)
            .status(AccountStatus.ACTIVE)
            .build();

        when(userAccountRepository.findWithStoreByIdAndRole(15L, Role.STORE_MANAGER)).thenReturn(Optional.of(manager));
        when(userAccountRepository.existsByStoreIdAndRoleAndStatusAndIdNot(1L, Role.STORE_MANAGER, AccountStatus.ACTIVE, 15L)).thenReturn(
            false
        );
        when(userAccountRepository.saveAndFlush(manager)).thenReturn(manager);
        when(userAccountRepository.findOneByEmailIgnoreCase("admin@loyalty.local")).thenReturn(Optional.of(actor));

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.empty());
            mockedSecurity.when(SecurityUtils::getCurrentUserLogin).thenReturn(Optional.of("admin@loyalty.local"));

            AccountStatusResponseDTO result = storeManagerService.updateStoreManagerStatus(
                15L,
                new UpdateAccountStatusRequestDTO(AccountStatus.ACTIVE)
            );

            assertThat(result).isEqualTo(new AccountStatusResponseDTO(15L, AccountStatus.ACTIVE));
            assertThat(manager.getStatus()).isEqualTo(AccountStatus.ACTIVE);
            verifyNoInteractions(refreshTokenRepository);

            ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
            verify(auditLogRepository).save(logCaptor.capture());
            AuditLog log = logCaptor.getValue();
            assertThat(log.getAction()).isEqualTo("STORE_MANAGER_STATUS_UPDATED");
            assertThat(log.getOldValue()).isEqualTo("LOCKED");
            assertThat(log.getNewValue()).isEqualTo("ACTIVE");
            assertThat(log.getActor()).isEqualTo(actor);
        }
    }

    @Test
    void updateStoreManagerStatus_UnlockUnassignedManager_SkipsStoreConflictCheckAndWritesAuditLog() {
        UserAccount manager = createManager(16L, "Nguyen Thi E", "e@company.com", AccountStatus.LOCKED, Instant.now(), null);

        when(userAccountRepository.findWithStoreByIdAndRole(16L, Role.STORE_MANAGER)).thenReturn(Optional.of(manager));
        when(userAccountRepository.saveAndFlush(manager)).thenReturn(manager);

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.empty());
            mockedSecurity.when(SecurityUtils::getCurrentUserLogin).thenReturn(Optional.empty());

            AccountStatusResponseDTO result = storeManagerService.updateStoreManagerStatus(
                16L,
                new UpdateAccountStatusRequestDTO(AccountStatus.ACTIVE)
            );

            assertThat(result).isEqualTo(new AccountStatusResponseDTO(16L, AccountStatus.ACTIVE));
            verify(userAccountRepository, never()).existsByStoreIdAndRoleAndStatusAndIdNot(any(), any(), any(), any());
            verifyNoInteractions(refreshTokenRepository);

            ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
            verify(auditLogRepository).save(logCaptor.capture());
            assertThat(logCaptor.getValue().getActor()).isNull();
        }
    }

    @Test
    void updateStoreManagerStatus_UnlockAssignedManagerWhenStoreHasAnotherActiveManager_ThrowsConflictStoreAlreadyHasManager() {
        Store store = Store.builder()
            .id(1L)
            .name("Store ABC")
            .status(StoreStatus.ACTIVE)
            .createdAt(Instant.parse("2025-01-01T00:00:00Z"))
            .build();
        UserAccount manager = createManager(15L, "Pham Van D", "d@company.com", AccountStatus.LOCKED, Instant.now(), store);

        when(userAccountRepository.findWithStoreByIdAndRole(15L, Role.STORE_MANAGER)).thenReturn(Optional.of(manager));
        when(userAccountRepository.existsByStoreIdAndRoleAndStatusAndIdNot(1L, Role.STORE_MANAGER, AccountStatus.ACTIVE, 15L)).thenReturn(
            true
        );

        assertThatThrownBy(() -> storeManagerService.updateStoreManagerStatus(15L, new UpdateAccountStatusRequestDTO(AccountStatus.ACTIVE)))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.STORE_ALREADY_HAS_MANAGER);
            });

        assertThat(manager.getStatus()).isEqualTo(AccountStatus.LOCKED);
        verify(userAccountRepository, never()).saveAndFlush(any(UserAccount.class));
        verifyNoInteractions(refreshTokenRepository, auditLogRepository);
    }

    @Test
    void updateStoreManagerStatus_UnlockThrowsDataIntegrityViolation_ThrowsConflictStoreAlreadyHasManager() {
        Store store = Store.builder()
            .id(1L)
            .name("Store ABC")
            .status(StoreStatus.ACTIVE)
            .createdAt(Instant.parse("2025-01-01T00:00:00Z"))
            .build();
        UserAccount manager = createManager(15L, "Pham Van D", "d@company.com", AccountStatus.LOCKED, Instant.now(), store);

        when(userAccountRepository.findWithStoreByIdAndRole(15L, Role.STORE_MANAGER)).thenReturn(Optional.of(manager));
        when(userAccountRepository.existsByStoreIdAndRoleAndStatusAndIdNot(1L, Role.STORE_MANAGER, AccountStatus.ACTIVE, 15L)).thenReturn(
            false
        );
        when(userAccountRepository.saveAndFlush(manager)).thenThrow(
            new DataIntegrityViolationException("duplicate key value violates unique constraint \"ux_user_account__active_store_manager\"")
        );

        assertThatThrownBy(() -> storeManagerService.updateStoreManagerStatus(15L, new UpdateAccountStatusRequestDTO(AccountStatus.ACTIVE)))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.STORE_ALREADY_HAS_MANAGER);
            });

        verifyNoInteractions(refreshTokenRepository, auditLogRepository);
    }

    @Test
    void updateStoreManagerStatus_ManagerNotFound_ThrowsResourceNotFoundException() {
        when(userAccountRepository.findWithStoreByIdAndRole(99L, Role.STORE_MANAGER)).thenReturn(Optional.empty());

        assertThatThrownBy(() ->
            storeManagerService.updateStoreManagerStatus(99L, new UpdateAccountStatusRequestDTO(AccountStatus.LOCKED))
        ).isInstanceOf(ResourceNotFoundException.class);

        verify(userAccountRepository, never()).saveAndFlush(any(UserAccount.class));
        verifyNoInteractions(refreshTokenRepository, auditLogRepository);
    }

    @Test
    void assignStoreManager_UnassignFromStore_ClearsStoreAndWritesAuditLog() {
        Store previousStore = Store.builder()
            .id(1L)
            .name("Store ABC")
            .status(StoreStatus.ACTIVE)
            .createdAt(Instant.parse("2025-01-01T00:00:00Z"))
            .build();
        UserAccount manager = createManager(15L, "Pham Van D", "d@company.com", AccountStatus.ACTIVE, Instant.now(), previousStore);
        UserAccount actor = UserAccount.builder()
            .id(99L)
            .email("admin@loyalty.local")
            .role(Role.ADMIN)
            .status(AccountStatus.ACTIVE)
            .build();

        when(userAccountRepository.findWithStoreByIdAndRole(15L, Role.STORE_MANAGER)).thenReturn(Optional.of(manager));
        when(userAccountRepository.saveAndFlush(manager)).thenReturn(manager);
        when(userAccountRepository.findById(99L)).thenReturn(Optional.of(actor));

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.of(99L));

            AssignStoreManagerResponseDTO result = storeManagerService.assignStoreManager(15L, new AssignStoreManagerRequestDTO(null));

            assertThat(result).isEqualTo(new AssignStoreManagerResponseDTO(15L, null, "Manager unassigned from store"));
            assertThat(manager.getStore()).isNull();
            verifyNoInteractions(storeRepository);

            ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
            verify(auditLogRepository).save(logCaptor.capture());
            AuditLog log = logCaptor.getValue();
            assertThat(log.getAction()).isEqualTo("STORE_MANAGER_STORE_UPDATED");
            assertThat(log.getEntityType()).isEqualTo("USER_ACCOUNT");
            assertThat(log.getEntityId()).isEqualTo(15L);
            assertThat(log.getOldValue()).isEqualTo("1");
            assertThat(log.getNewValue()).isNull();
            assertThat(log.getCreatedAt()).isNotNull();
            assertThat(log.getActor()).isEqualTo(actor);
        }
    }

    @Test
    void assignStoreManager_AssignToFreeStoreFromUnassigned_UpdatesStoreAndWritesAuditLog() {
        Store targetStore = Store.builder()
            .id(3L)
            .name("Thu Duc Branch")
            .status(StoreStatus.ACTIVE)
            .createdAt(Instant.parse("2025-01-01T00:00:00Z"))
            .build();
        UserAccount manager = createManager(15L, "Pham Van D", "d@company.com", AccountStatus.ACTIVE, Instant.now(), null);
        UserAccount actor = UserAccount.builder()
            .id(99L)
            .email("admin@loyalty.local")
            .role(Role.ADMIN)
            .status(AccountStatus.ACTIVE)
            .build();

        when(userAccountRepository.findWithStoreByIdAndRole(15L, Role.STORE_MANAGER)).thenReturn(Optional.of(manager));
        when(storeRepository.findById(3L)).thenReturn(Optional.of(targetStore));
        when(userAccountRepository.existsByStoreIdAndRoleAndStatusAndIdNot(3L, Role.STORE_MANAGER, AccountStatus.ACTIVE, 15L)).thenReturn(
            false
        );
        when(userAccountRepository.saveAndFlush(manager)).thenReturn(manager);
        when(userAccountRepository.findOneByEmailIgnoreCase("admin@loyalty.local")).thenReturn(Optional.of(actor));

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.empty());
            mockedSecurity.when(SecurityUtils::getCurrentUserLogin).thenReturn(Optional.of("admin@loyalty.local"));

            AssignStoreManagerResponseDTO result = storeManagerService.assignStoreManager(15L, new AssignStoreManagerRequestDTO(3L));

            assertThat(result).isEqualTo(new AssignStoreManagerResponseDTO(15L, 3L, "Manager assigned to store"));
            assertThat(manager.getStore()).isSameAs(targetStore);

            ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
            verify(auditLogRepository).save(logCaptor.capture());
            AuditLog log = logCaptor.getValue();
            assertThat(log.getAction()).isEqualTo("STORE_MANAGER_STORE_UPDATED");
            assertThat(log.getEntityType()).isEqualTo("USER_ACCOUNT");
            assertThat(log.getEntityId()).isEqualTo(15L);
            assertThat(log.getOldValue()).isNull();
            assertThat(log.getNewValue()).isEqualTo("3");
            assertThat(log.getActor()).isEqualTo(actor);
        }
    }

    @Test
    void assignStoreManager_ReassignBetweenStores_UpdatesStoreAndWritesOldAndNewStoreIdsToAuditLog() {
        Store oldStore = Store.builder()
            .id(1L)
            .name("Store ABC")
            .status(StoreStatus.ACTIVE)
            .createdAt(Instant.parse("2025-01-01T00:00:00Z"))
            .build();
        Store newStore = Store.builder()
            .id(3L)
            .name("Thu Duc Branch")
            .status(StoreStatus.ACTIVE)
            .createdAt(Instant.parse("2025-01-01T00:00:00Z"))
            .build();
        UserAccount manager = createManager(15L, "Pham Van D", "d@company.com", AccountStatus.ACTIVE, Instant.now(), oldStore);

        when(userAccountRepository.findWithStoreByIdAndRole(15L, Role.STORE_MANAGER)).thenReturn(Optional.of(manager));
        when(storeRepository.findById(3L)).thenReturn(Optional.of(newStore));
        when(userAccountRepository.existsByStoreIdAndRoleAndStatusAndIdNot(3L, Role.STORE_MANAGER, AccountStatus.ACTIVE, 15L)).thenReturn(
            false
        );
        when(userAccountRepository.saveAndFlush(manager)).thenReturn(manager);

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.empty());
            mockedSecurity.when(SecurityUtils::getCurrentUserLogin).thenReturn(Optional.empty());

            AssignStoreManagerResponseDTO result = storeManagerService.assignStoreManager(15L, new AssignStoreManagerRequestDTO(3L));

            assertThat(result).isEqualTo(new AssignStoreManagerResponseDTO(15L, 3L, "Manager assigned to store"));
            assertThat(manager.getStore()).isSameAs(newStore);

            ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
            verify(auditLogRepository).save(logCaptor.capture());
            AuditLog log = logCaptor.getValue();
            assertThat(log.getOldValue()).isEqualTo("1");
            assertThat(log.getNewValue()).isEqualTo("3");
            assertThat(log.getActor()).isNull();
        }
    }

    @Test
    void assignStoreManager_ManagerNotFound_ThrowsResourceNotFoundException() {
        when(userAccountRepository.findWithStoreByIdAndRole(99L, Role.STORE_MANAGER)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> storeManagerService.assignStoreManager(99L, new AssignStoreManagerRequestDTO(3L))).isInstanceOf(
            ResourceNotFoundException.class
        );

        verify(userAccountRepository, never()).saveAndFlush(any(UserAccount.class));
        verifyNoInteractions(storeRepository, auditLogRepository);
    }

    @Test
    void assignStoreManager_StoreNotFound_ThrowsNotFoundStoreNotFound() {
        UserAccount manager = createManager(15L, "Pham Van D", "d@company.com", AccountStatus.ACTIVE, Instant.now(), null);

        when(userAccountRepository.findWithStoreByIdAndRole(15L, Role.STORE_MANAGER)).thenReturn(Optional.of(manager));
        when(storeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> storeManagerService.assignStoreManager(15L, new AssignStoreManagerRequestDTO(99L)))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.STORE_NOT_FOUND);
            });

        verify(userAccountRepository, never()).saveAndFlush(any(UserAccount.class));
        verifyNoInteractions(auditLogRepository);
    }

    @Test
    void assignStoreManager_TargetStoreAlreadyHasActiveManager_ThrowsConflictStoreAlreadyHasManager() {
        Store oldStore = Store.builder()
            .id(1L)
            .name("Store ABC")
            .status(StoreStatus.ACTIVE)
            .createdAt(Instant.parse("2025-01-01T00:00:00Z"))
            .build();
        Store targetStore = Store.builder()
            .id(3L)
            .name("Thu Duc Branch")
            .status(StoreStatus.ACTIVE)
            .createdAt(Instant.parse("2025-01-01T00:00:00Z"))
            .build();
        UserAccount manager = createManager(15L, "Pham Van D", "d@company.com", AccountStatus.ACTIVE, Instant.now(), oldStore);

        when(userAccountRepository.findWithStoreByIdAndRole(15L, Role.STORE_MANAGER)).thenReturn(Optional.of(manager));
        when(storeRepository.findById(3L)).thenReturn(Optional.of(targetStore));
        when(userAccountRepository.existsByStoreIdAndRoleAndStatusAndIdNot(3L, Role.STORE_MANAGER, AccountStatus.ACTIVE, 15L)).thenReturn(
            true
        );

        assertThatThrownBy(() -> storeManagerService.assignStoreManager(15L, new AssignStoreManagerRequestDTO(3L)))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.STORE_ALREADY_HAS_MANAGER);
            });

        assertThat(manager.getStore()).isSameAs(oldStore);
        verify(userAccountRepository, never()).saveAndFlush(any(UserAccount.class));
        verifyNoInteractions(auditLogRepository);
    }

    @Test
    void assignStoreManager_SaveThrowsDataIntegrityViolation_ThrowsConflictStoreAlreadyHasManager() {
        Store targetStore = Store.builder()
            .id(3L)
            .name("Thu Duc Branch")
            .status(StoreStatus.ACTIVE)
            .createdAt(Instant.parse("2025-01-01T00:00:00Z"))
            .build();
        UserAccount manager = createManager(15L, "Pham Van D", "d@company.com", AccountStatus.ACTIVE, Instant.now(), null);

        when(userAccountRepository.findWithStoreByIdAndRole(15L, Role.STORE_MANAGER)).thenReturn(Optional.of(manager));
        when(storeRepository.findById(3L)).thenReturn(Optional.of(targetStore));
        when(userAccountRepository.existsByStoreIdAndRoleAndStatusAndIdNot(3L, Role.STORE_MANAGER, AccountStatus.ACTIVE, 15L)).thenReturn(
            false
        );
        when(userAccountRepository.saveAndFlush(manager)).thenThrow(
            new DataIntegrityViolationException("duplicate key value violates unique constraint \"ux_user_account__active_store_manager\"")
        );

        assertThatThrownBy(() -> storeManagerService.assignStoreManager(15L, new AssignStoreManagerRequestDTO(3L)))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.STORE_ALREADY_HAS_MANAGER);
            });

        verifyNoInteractions(auditLogRepository);
    }

    private UserAccount createManager(Long id, String name, String email, AccountStatus status, Instant createdAt, Store store) {
        return UserAccount.builder()
            .id(id)
            .name(name)
            .email(email)
            .passwordHash("hashed")
            .role(Role.STORE_MANAGER)
            .status(status)
            .emailVerified(true)
            .createdAt(createdAt)
            .store(store)
            .build();
    }
}
