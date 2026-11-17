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
import jakarta.persistence.criteria.Subquery;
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
import vn.edu.uit.loyalty.service.dto.request.CreateStoreRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateStoreRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateStoreStatusRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.StoreListItemResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.StoreResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.StoreStatusResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ResourceNotFoundException;

@ExtendWith(MockitoExtension.class)
class StoreServiceTest {

    @Mock
    private StoreRepository storeRepository;

    @Mock
    private UserAccountRepository userAccountRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    @InjectMocks
    private StoreService storeService;

    @Test
    @SuppressWarnings("unchecked")
    void getStores_NoFilters_ReturnsMappedStoresWithActiveManagerAndCashierCount() {
        Instant created1 = Instant.parse("2026-01-10T08:00:00Z");
        Instant created2 = Instant.parse("2026-01-11T09:00:00Z");
        Instant created3 = Instant.parse("2026-01-12T10:00:00Z");

        Store store1 = createStore(1L, "District 1 Flagship", "123 Le Loi", "0901234567", StoreStatus.ACTIVE, created1);
        Store store2 = createStore(2L, "District 3 Branch", null, null, StoreStatus.INACTIVE, created2);
        Store store3 = createStore(3L, "Thu Duc Hub", "45 Vo Van Ngan", "0907654321", StoreStatus.ACTIVE, created3);

        Pageable expectedPageable = PageRequest.of(0, 20, Sort.by(Sort.Direction.ASC, "id"));
        Page<Store> storePage = new PageImpl<>(List.of(store1, store2, store3), expectedPageable, 3);
        when(storeRepository.findAll(any(Specification.class), eq(expectedPageable))).thenReturn(storePage);

        UserAccount lockedManagerStore1 = createStaff(10L, "Old Manager", "old@store.vn", Role.STORE_MANAGER, AccountStatus.LOCKED, store1);
        UserAccount activeManagerStore1 = createStaff(
            11L,
            "Active Manager",
            "manager1@store.vn",
            Role.STORE_MANAGER,
            AccountStatus.ACTIVE,
            store1
        );
        UserAccount cashier1Store1 = createStaff(12L, "Cashier A", "c1@store.vn", Role.CASHIER, AccountStatus.ACTIVE, store1);
        UserAccount cashier2Store1 = createStaff(13L, "Cashier B", "c2@store.vn", Role.CASHIER, AccountStatus.LOCKED, store1);
        UserAccount lockedManagerStore3 = createStaff(
            14L,
            "Locked Manager 3",
            "locked3@store.vn",
            Role.STORE_MANAGER,
            AccountStatus.LOCKED,
            store3
        );
        UserAccount cashier1Store3 = createStaff(15L, "Cashier C", "c3@store.vn", Role.CASHIER, AccountStatus.ACTIVE, store3);
        UserAccount unattachedStaff = createStaff(16L, "Unassigned", "none@store.vn", Role.CASHIER, AccountStatus.ACTIVE, null);

        when(userAccountRepository.findByStoreIdInAndRoleIn(List.of(1L, 2L, 3L), List.of(Role.STORE_MANAGER, Role.CASHIER))).thenReturn(
            List.of(
                lockedManagerStore1,
                activeManagerStore1,
                cashier1Store1,
                cashier2Store1,
                lockedManagerStore3,
                cashier1Store3,
                unattachedStaff
            )
        );

        PageResponseDTO<StoreListItemResponseDTO> result = storeService.getStores(null, null, 1, 20);

        assertThat(result.pagination().page()).isEqualTo(1);
        assertThat(result.pagination().size()).isEqualTo(20);
        assertThat(result.pagination().totalElements()).isEqualTo(3);
        assertThat(result.pagination().totalPages()).isEqualTo(1);
        assertThat(result.data()).hasSize(3);

        StoreListItemResponseDTO first = result.data().get(0);
        assertThat(first.id()).isEqualTo(1L);
        assertThat(first.name()).isEqualTo("District 1 Flagship");
        assertThat(first.address()).isEqualTo("123 Le Loi");
        assertThat(first.phone()).isEqualTo("0901234567");
        assertThat(first.status()).isEqualTo(StoreStatus.ACTIVE);
        assertThat(first.manager()).isNotNull();
        assertThat(first.manager().id()).isEqualTo(11L);
        assertThat(first.manager().name()).isEqualTo("Active Manager");
        assertThat(first.manager().email()).isEqualTo("manager1@store.vn");
        assertThat(first.cashierCount()).isEqualTo(2L);
        assertThat(first.createdAt()).isEqualTo(created1);

        StoreListItemResponseDTO second = result.data().get(1);
        assertThat(second.id()).isEqualTo(2L);
        assertThat(second.address()).isNull();
        assertThat(second.phone()).isNull();
        assertThat(second.status()).isEqualTo(StoreStatus.INACTIVE);
        assertThat(second.manager()).isNull();
        assertThat(second.cashierCount()).isZero();

        StoreListItemResponseDTO third = result.data().get(2);
        assertThat(third.id()).isEqualTo(3L);
        assertThat(third.manager()).isNull();
        assertThat(third.cashierCount()).isEqualTo(1L);
    }

    @Test
    @SuppressWarnings("unchecked")
    void getStores_EmptyPage_SkipsBatchStaffLookup() {
        Pageable expectedPageable = PageRequest.of(0, 20, Sort.by(Sort.Direction.ASC, "id"));
        when(storeRepository.findAll(any(Specification.class), eq(expectedPageable))).thenReturn(Page.empty(expectedPageable));

        PageResponseDTO<StoreListItemResponseDTO> result = storeService.getStores(null, "  ", 1, 20);

        assertThat(result.data()).isEmpty();
        assertThat(result.pagination().page()).isEqualTo(1);
        assertThat(result.pagination().size()).isEqualTo(20);
        assertThat(result.pagination().totalElements()).isZero();
        assertThat(result.pagination().totalPages()).isZero();
        verifyNoInteractions(userAccountRepository);
    }

    @Test
    @SuppressWarnings("unchecked")
    void getStores_PaginationBounds_ClampsPageAndSize() {
        Pageable minPageable = PageRequest.of(0, 1, Sort.by(Sort.Direction.ASC, "id"));
        when(storeRepository.findAll(any(Specification.class), eq(minPageable))).thenReturn(Page.empty(minPageable));

        PageResponseDTO<StoreListItemResponseDTO> minResult = storeService.getStores(null, null, 0, -5);
        assertThat(minResult.pagination().page()).isEqualTo(1);
        assertThat(minResult.pagination().size()).isEqualTo(1);

        Pageable maxPageable = PageRequest.of(1, 100, Sort.by(Sort.Direction.ASC, "id"));
        when(storeRepository.findAll(any(Specification.class), eq(maxPageable))).thenReturn(Page.empty(maxPageable));

        PageResponseDTO<StoreListItemResponseDTO> maxResult = storeService.getStores(null, null, 2, 500);
        assertThat(maxResult.pagination().page()).isEqualTo(2);
        assertThat(maxResult.pagination().size()).isEqualTo(100);
    }

    @Test
    void getStores_InvalidStatus_ThrowsBadRequestInvalidStatus() {
        assertThatThrownBy(() -> storeService.getStores(null, "INVALID_VALUE", 1, 20))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.INVALID_STATUS);
            });

        verifyNoInteractions(storeRepository, userAccountRepository);
    }

    @Test
    @SuppressWarnings({ "unchecked", "rawtypes" })
    void getStores_HasManagerTrueAndStatusFilter_BuildsStatusAndExistsSubqueryPredicates() {
        ArgumentCaptor<Specification<Store>> specCaptor = ArgumentCaptor.forClass(Specification.class);
        when(storeRepository.findAll(specCaptor.capture(), any(Pageable.class))).thenReturn(Page.empty());

        storeService.getStores(true, " active ", 1, 20);

        Root<Store> root = mock(Root.class);
        CriteriaQuery<?> query = mock(CriteriaQuery.class);
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        Path storeStatusPath = mock(Path.class);
        Subquery<Long> subquery = mock(Subquery.class);
        Root<UserAccount> userRoot = mock(Root.class);
        Path userStorePath = mock(Path.class);
        Path userRolePath = mock(Path.class);
        Path userStatusPath = mock(Path.class);
        Expression<Long> literalOne = mock(Expression.class);

        Predicate statusPredicate = mock(Predicate.class);
        Predicate equalStorePredicate = mock(Predicate.class);
        Predicate equalRolePredicate = mock(Predicate.class);
        Predicate equalUserStatusPredicate = mock(Predicate.class);
        Predicate existsPredicate = mock(Predicate.class);
        Predicate combinedPredicate = mock(Predicate.class);

        when(root.get("status")).thenReturn(storeStatusPath);
        when(cb.equal(storeStatusPath, StoreStatus.ACTIVE)).thenReturn(statusPredicate);

        when(query.subquery(Long.class)).thenReturn(subquery);
        when(subquery.from(UserAccount.class)).thenReturn(userRoot);
        when(userRoot.get("store")).thenReturn(userStorePath);
        when(userRoot.get("role")).thenReturn(userRolePath);
        when(userRoot.get("status")).thenReturn(userStatusPath);
        when(cb.literal(1L)).thenReturn(literalOne);
        when(cb.equal(userStorePath, root)).thenReturn(equalStorePredicate);
        when(cb.equal(userRolePath, Role.STORE_MANAGER)).thenReturn(equalRolePredicate);
        when(cb.equal(userStatusPath, AccountStatus.ACTIVE)).thenReturn(equalUserStatusPredicate);
        when(subquery.select(literalOne)).thenReturn(subquery);
        when(subquery.where(equalStorePredicate, equalRolePredicate, equalUserStatusPredicate)).thenReturn(subquery);
        when(cb.exists(subquery)).thenReturn(existsPredicate);
        when(cb.and(any(Predicate[].class))).thenReturn(combinedPredicate);

        Predicate result = specCaptor.getValue().toPredicate(root, query, cb);

        assertThat(result).isSameAs(combinedPredicate);
        verify(cb).equal(storeStatusPath, StoreStatus.ACTIVE);
        verify(cb).exists(subquery);
        verify(cb).and(new Predicate[] { statusPredicate, existsPredicate });
    }

    @Test
    @SuppressWarnings({ "unchecked", "rawtypes" })
    void getStores_HasManagerFalse_BuildsNotExistsSubqueryPredicate() {
        ArgumentCaptor<Specification<Store>> specCaptor = ArgumentCaptor.forClass(Specification.class);
        when(storeRepository.findAll(specCaptor.capture(), any(Pageable.class))).thenReturn(Page.empty());

        storeService.getStores(false, null, 1, 20);

        Root<Store> root = mock(Root.class);
        CriteriaQuery<?> query = mock(CriteriaQuery.class);
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        Subquery<Long> subquery = mock(Subquery.class);
        Root<UserAccount> userRoot = mock(Root.class);
        Path userStorePath = mock(Path.class);
        Path userRolePath = mock(Path.class);
        Path userStatusPath = mock(Path.class);
        Expression<Long> literalOne = mock(Expression.class);

        Predicate equalStorePredicate = mock(Predicate.class);
        Predicate equalRolePredicate = mock(Predicate.class);
        Predicate equalUserStatusPredicate = mock(Predicate.class);
        Predicate existsPredicate = mock(Predicate.class);
        Predicate notExistsPredicate = mock(Predicate.class);
        Predicate combinedPredicate = mock(Predicate.class);

        when(query.subquery(Long.class)).thenReturn(subquery);
        when(subquery.from(UserAccount.class)).thenReturn(userRoot);
        when(userRoot.get("store")).thenReturn(userStorePath);
        when(userRoot.get("role")).thenReturn(userRolePath);
        when(userRoot.get("status")).thenReturn(userStatusPath);
        when(cb.literal(1L)).thenReturn(literalOne);
        when(cb.equal(userStorePath, root)).thenReturn(equalStorePredicate);
        when(cb.equal(userRolePath, Role.STORE_MANAGER)).thenReturn(equalRolePredicate);
        when(cb.equal(userStatusPath, AccountStatus.ACTIVE)).thenReturn(equalUserStatusPredicate);
        when(subquery.select(literalOne)).thenReturn(subquery);
        when(subquery.where(equalStorePredicate, equalRolePredicate, equalUserStatusPredicate)).thenReturn(subquery);
        when(cb.exists(subquery)).thenReturn(existsPredicate);
        when(cb.not(existsPredicate)).thenReturn(notExistsPredicate);
        when(cb.and(any(Predicate[].class))).thenReturn(combinedPredicate);

        Predicate result = specCaptor.getValue().toPredicate(root, query, cb);

        assertThat(result).isSameAs(combinedPredicate);
        verify(cb).not(existsPredicate);
        verify(cb).and(notExistsPredicate);
    }

    @Test
    void createStore_WithoutManager_SavesActiveStoreAndReturnsDto() {
        CreateStoreRequestDTO request = new CreateStoreRequestDTO("  Store XYZ  ", "  123 Le Loi, Q1, HCM  ", " 028-1234-5678 ", null);
        when(storeRepository.existsByNameIgnoreCase("Store XYZ")).thenReturn(false);
        when(storeRepository.saveAndFlush(any(Store.class))).thenAnswer(invocation -> {
            Store arg = invocation.getArgument(0);
            arg.setId(5L);
            return arg;
        });

        StoreResponseDTO response = storeService.createStore(request);

        ArgumentCaptor<Store> storeCaptor = ArgumentCaptor.forClass(Store.class);
        verify(storeRepository).saveAndFlush(storeCaptor.capture());
        Store persisted = storeCaptor.getValue();
        assertThat(persisted.getName()).isEqualTo("Store XYZ");
        assertThat(persisted.getAddress()).isEqualTo("123 Le Loi, Q1, HCM");
        assertThat(persisted.getPhone()).isEqualTo("028-1234-5678");
        assertThat(persisted.getStatus()).isEqualTo(StoreStatus.ACTIVE);
        assertThat(persisted.getCreatedAt()).isNotNull();

        assertThat(response.id()).isEqualTo(5L);
        assertThat(response.name()).isEqualTo("Store XYZ");
        assertThat(response.address()).isEqualTo("123 Le Loi, Q1, HCM");
        assertThat(response.phone()).isEqualTo("028-1234-5678");
        assertThat(response.status()).isEqualTo(StoreStatus.ACTIVE);
        assertThat(response.createdAt()).isEqualTo(persisted.getCreatedAt());
        verifyNoInteractions(userAccountRepository);
    }

    @Test
    void createStore_WithUnassignedActiveManager_SavesStoreAndLinksManager() {
        CreateStoreRequestDTO request = new CreateStoreRequestDTO("Store XYZ", "123 Le Loi, Q1, HCM", "028-1234-5678", 15L);
        UserAccount manager = createStaff(15L, "Pham Van D", "d@company.com", Role.STORE_MANAGER, AccountStatus.ACTIVE, null);

        when(storeRepository.existsByNameIgnoreCase("Store XYZ")).thenReturn(false);
        when(userAccountRepository.findWithStoreByIdAndRole(15L, Role.STORE_MANAGER)).thenReturn(Optional.of(manager));
        when(storeRepository.saveAndFlush(any(Store.class))).thenAnswer(invocation -> {
            Store arg = invocation.getArgument(0);
            arg.setId(5L);
            return arg;
        });

        StoreResponseDTO response = storeService.createStore(request);

        assertThat(response.id()).isEqualTo(5L);
        assertThat(manager.getStore()).isNotNull();
        assertThat(manager.getStore().getId()).isEqualTo(5L);
        verify(userAccountRepository).save(manager);
    }

    @Test
    void createStore_DuplicateName_ThrowsConflictDuplicateName() {
        CreateStoreRequestDTO request = new CreateStoreRequestDTO("Store XYZ", "123 Le Loi, Q1, HCM", "028-1234-5678", 15L);
        when(storeRepository.existsByNameIgnoreCase("Store XYZ")).thenReturn(true);

        assertThatThrownBy(() -> storeService.createStore(request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.DUPLICATE_NAME);
            });

        verify(storeRepository, never()).saveAndFlush(any(Store.class));
        verifyNoInteractions(userAccountRepository);
    }

    @Test
    void createStore_SaveThrowsDataIntegrityViolation_ThrowsConflictDuplicateName() {
        CreateStoreRequestDTO request = new CreateStoreRequestDTO("Store XYZ", "123 Le Loi, Q1, HCM", "028-1234-5678", null);
        when(storeRepository.existsByNameIgnoreCase("Store XYZ")).thenReturn(false);
        when(storeRepository.saveAndFlush(any(Store.class))).thenThrow(new DataIntegrityViolationException("ux_store__name"));

        assertThatThrownBy(() -> storeService.createStore(request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.DUPLICATE_NAME);
            });
    }

    @Test
    void createStore_ManagerNotFound_ThrowsNotFoundManagerNotFound() {
        CreateStoreRequestDTO request = new CreateStoreRequestDTO("Store XYZ", "123 Le Loi, Q1, HCM", "028-1234-5678", 99L);
        when(storeRepository.existsByNameIgnoreCase("Store XYZ")).thenReturn(false);
        when(userAccountRepository.findWithStoreByIdAndRole(99L, Role.STORE_MANAGER)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> storeService.createStore(request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.MANAGER_NOT_FOUND);
            });

        verify(storeRepository, never()).saveAndFlush(any(Store.class));
    }

    @Test
    void createStore_LockedManager_ThrowsNotFoundManagerNotFound() {
        CreateStoreRequestDTO request = new CreateStoreRequestDTO("Store XYZ", "123 Le Loi, Q1, HCM", "028-1234-5678", 15L);
        UserAccount lockedManager = createStaff(
            15L,
            "Locked Manager",
            "locked@company.com",
            Role.STORE_MANAGER,
            AccountStatus.LOCKED,
            null
        );

        when(storeRepository.existsByNameIgnoreCase("Store XYZ")).thenReturn(false);
        when(userAccountRepository.findWithStoreByIdAndRole(15L, Role.STORE_MANAGER)).thenReturn(Optional.of(lockedManager));

        assertThatThrownBy(() -> storeService.createStore(request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.MANAGER_NOT_FOUND);
            });

        verify(storeRepository, never()).saveAndFlush(any(Store.class));
    }

    @Test
    void createStore_ManagerAlreadyAssigned_ThrowsConflictManagerAlreadyAssigned() {
        Store existingStore = createStore(1L, "Store ABC", "1 Nguyen Hue", "028-1111-2222", StoreStatus.ACTIVE, Instant.now());
        UserAccount assignedManager = createStaff(
            15L,
            "Assigned Manager",
            "assigned@company.com",
            Role.STORE_MANAGER,
            AccountStatus.ACTIVE,
            existingStore
        );
        CreateStoreRequestDTO request = new CreateStoreRequestDTO("Store XYZ", "123 Le Loi, Q1, HCM", "028-1234-5678", 15L);

        when(storeRepository.existsByNameIgnoreCase("Store XYZ")).thenReturn(false);
        when(userAccountRepository.findWithStoreByIdAndRole(15L, Role.STORE_MANAGER)).thenReturn(Optional.of(assignedManager));

        assertThatThrownBy(() -> storeService.createStore(request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.MANAGER_ALREADY_ASSIGNED);
            });

        verify(storeRepository, never()).saveAndFlush(any(Store.class));
        verify(userAccountRepository, never()).save(any(UserAccount.class));
    }

    @Test
    void updateStore_ValidRequest_UpdatesFieldsAndPreservesStatusAndCreatedAt() {
        Instant createdAt = Instant.parse("2026-01-15T08:00:00Z");
        Store existing = createStore(5L, "Old Name", "Old Address", "028-0000-0000", StoreStatus.ACTIVE, createdAt);
        UpdateStoreRequestDTO request = new UpdateStoreRequestDTO("  Store XYZ  ", "  456 Nguyen Hue, Q1  ", " 028-9999-8888 ");

        when(storeRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(storeRepository.existsByNameIgnoreCaseAndIdNot("Store XYZ", 5L)).thenReturn(false);
        when(storeRepository.saveAndFlush(existing)).thenReturn(existing);

        StoreResponseDTO response = storeService.updateStore(5L, request);

        assertThat(existing.getName()).isEqualTo("Store XYZ");
        assertThat(existing.getAddress()).isEqualTo("456 Nguyen Hue, Q1");
        assertThat(existing.getPhone()).isEqualTo("028-9999-8888");
        assertThat(existing.getStatus()).isEqualTo(StoreStatus.ACTIVE);
        assertThat(existing.getCreatedAt()).isEqualTo(createdAt);

        assertThat(response.id()).isEqualTo(5L);
        assertThat(response.name()).isEqualTo("Store XYZ");
        assertThat(response.address()).isEqualTo("456 Nguyen Hue, Q1");
        assertThat(response.phone()).isEqualTo("028-9999-8888");
        assertThat(response.status()).isEqualTo(StoreStatus.ACTIVE);
        assertThat(response.createdAt()).isEqualTo(createdAt);
        verify(storeRepository).saveAndFlush(existing);
    }

    @Test
    void updateStore_StoreNotFound_ThrowsResourceNotFoundException() {
        UpdateStoreRequestDTO request = new UpdateStoreRequestDTO("Store XYZ", "456 Nguyen Hue", "028-9999-8888");
        when(storeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> storeService.updateStore(99L, request)).isInstanceOf(ResourceNotFoundException.class);

        verify(storeRepository, never()).existsByNameIgnoreCaseAndIdNot(any(), any());
        verify(storeRepository, never()).saveAndFlush(any(Store.class));
    }

    @Test
    void updateStore_DuplicateName_ThrowsConflictDuplicateName() {
        Store existing = createStore(5L, "Old Name", "Old Address", "028-0000-0000", StoreStatus.ACTIVE, Instant.now());
        UpdateStoreRequestDTO request = new UpdateStoreRequestDTO("Existing Store", "456 Nguyen Hue", "028-9999-8888");

        when(storeRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(storeRepository.existsByNameIgnoreCaseAndIdNot("Existing Store", 5L)).thenReturn(true);

        assertThatThrownBy(() -> storeService.updateStore(5L, request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.DUPLICATE_NAME);
            });

        verify(storeRepository, never()).saveAndFlush(any(Store.class));
    }

    @Test
    void updateStore_SaveThrowsDataIntegrityViolation_ThrowsConflictDuplicateName() {
        Store existing = createStore(5L, "Old Name", "Old Address", "028-0000-0000", StoreStatus.ACTIVE, Instant.now());
        UpdateStoreRequestDTO request = new UpdateStoreRequestDTO("Existing Store", "456 Nguyen Hue", "028-9999-8888");

        when(storeRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(storeRepository.existsByNameIgnoreCaseAndIdNot("Existing Store", 5L)).thenReturn(false);
        when(storeRepository.saveAndFlush(existing)).thenThrow(new DataIntegrityViolationException("ux_store__name"));

        assertThatThrownBy(() -> storeService.updateStore(5L, request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.DUPLICATE_NAME);
            });
    }

    @Test
    void updateStoreStatus_DeactivateWithoutActiveStaff_UpdatesStatusAndWritesAuditLog() {
        Store existing = createStore(5L, "Store XYZ", "123 Le Loi", "028-1234-5678", StoreStatus.ACTIVE, Instant.now());
        UserAccount actor = createStaff(99L, "Admin", "admin@loyalty.vn", Role.ADMIN, AccountStatus.ACTIVE, null);

        when(storeRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(userAccountRepository.countByStoreIdAndRoleAndStatus(5L, Role.STORE_MANAGER, AccountStatus.ACTIVE)).thenReturn(0L);
        when(userAccountRepository.countByStoreIdAndRoleAndStatus(5L, Role.CASHIER, AccountStatus.ACTIVE)).thenReturn(0L);
        when(storeRepository.saveAndFlush(existing)).thenReturn(existing);
        when(userAccountRepository.findById(99L)).thenReturn(Optional.of(actor));

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.of(99L));

            StoreStatusResponseDTO response = storeService.updateStoreStatus(
                5L,
                new UpdateStoreStatusRequestDTO(StoreStatus.INACTIVE, false)
            );

            assertThat(response).isEqualTo(new StoreStatusResponseDTO(5L, StoreStatus.INACTIVE));
            assertThat(existing.getStatus()).isEqualTo(StoreStatus.INACTIVE);

            ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
            verify(auditLogRepository).save(logCaptor.capture());
            AuditLog log = logCaptor.getValue();
            assertThat(log.getAction()).isEqualTo("STORE_STATUS_UPDATED");
            assertThat(log.getEntityType()).isEqualTo("STORE");
            assertThat(log.getEntityId()).isEqualTo(5L);
            assertThat(log.getOldValue()).isEqualTo("ACTIVE");
            assertThat(log.getNewValue()).isEqualTo("INACTIVE");
            assertThat(log.getCreatedAt()).isNotNull();
            assertThat(log.getActor()).isEqualTo(actor);
        }
    }

    @Test
    void updateStoreStatus_DeactivateWithActiveManagersUnconfirmed_ThrowsConfirmationRequired() {
        Store existing = createStore(5L, "Store XYZ", "123 Le Loi", "028-1234-5678", StoreStatus.ACTIVE, Instant.now());
        when(storeRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(userAccountRepository.countByStoreIdAndRoleAndStatus(5L, Role.STORE_MANAGER, AccountStatus.ACTIVE)).thenReturn(1L);
        when(userAccountRepository.countByStoreIdAndRoleAndStatus(5L, Role.CASHIER, AccountStatus.ACTIVE)).thenReturn(5L);

        assertThatThrownBy(() -> storeService.updateStoreStatus(5L, new UpdateStoreStatusRequestDTO(StoreStatus.INACTIVE, null)))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.CONFIRMATION_REQUIRED);
                assertThat(rse.getBody().getProperties()).containsEntry("activeManagers", 1L).containsEntry("activeCashiers", 5L);
            });

        assertThat(existing.getStatus()).isEqualTo(StoreStatus.ACTIVE);
        verify(storeRepository, never()).saveAndFlush(any());
        verifyNoInteractions(auditLogRepository);
    }

    @Test
    void updateStoreStatus_DeactivateWithActiveCashiersOnlyUnconfirmed_ThrowsConfirmationRequired() {
        Store existing = createStore(5L, "Store XYZ", "123 Le Loi", "028-1234-5678", StoreStatus.ACTIVE, Instant.now());
        when(storeRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(userAccountRepository.countByStoreIdAndRoleAndStatus(5L, Role.STORE_MANAGER, AccountStatus.ACTIVE)).thenReturn(0L);
        when(userAccountRepository.countByStoreIdAndRoleAndStatus(5L, Role.CASHIER, AccountStatus.ACTIVE)).thenReturn(3L);

        assertThatThrownBy(() -> storeService.updateStoreStatus(5L, new UpdateStoreStatusRequestDTO(StoreStatus.INACTIVE, false)))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.CONFIRMATION_REQUIRED);
                assertThat(rse.getBody().getProperties()).containsEntry("activeManagers", 0L).containsEntry("activeCashiers", 3L);
            });

        verify(storeRepository, never()).saveAndFlush(any());
        verifyNoInteractions(auditLogRepository);
    }

    @Test
    void updateStoreStatus_DeactivateConfirmed_SkipsStaffCountsUpdatesStatusAndWritesAuditLog() {
        Store existing = createStore(5L, "Store XYZ", "123 Le Loi", "028-1234-5678", StoreStatus.ACTIVE, Instant.now());
        UserAccount actor = createStaff(99L, "Admin", "admin@loyalty.vn", Role.ADMIN, AccountStatus.ACTIVE, null);

        when(storeRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(storeRepository.saveAndFlush(existing)).thenReturn(existing);
        when(userAccountRepository.findOneByEmailIgnoreCase("admin@loyalty.vn")).thenReturn(Optional.of(actor));

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.empty());
            mockedSecurity.when(SecurityUtils::getCurrentUserLogin).thenReturn(Optional.of("admin@loyalty.vn"));

            StoreStatusResponseDTO response = storeService.updateStoreStatus(
                5L,
                new UpdateStoreStatusRequestDTO(StoreStatus.INACTIVE, true)
            );

            assertThat(response).isEqualTo(new StoreStatusResponseDTO(5L, StoreStatus.INACTIVE));
            verify(userAccountRepository, never()).countByStoreIdAndRoleAndStatus(any(), any(), any());

            ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
            verify(auditLogRepository).save(logCaptor.capture());
            assertThat(logCaptor.getValue().getOldValue()).isEqualTo("ACTIVE");
            assertThat(logCaptor.getValue().getNewValue()).isEqualTo("INACTIVE");
            assertThat(logCaptor.getValue().getActor()).isEqualTo(actor);
        }
    }

    @Test
    void updateStoreStatus_Activate_SkipsStaffCountsUpdatesStatusAndWritesAuditLog() {
        Store existing = createStore(5L, "Store XYZ", "123 Le Loi", "028-1234-5678", StoreStatus.INACTIVE, Instant.now());

        when(storeRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(storeRepository.saveAndFlush(existing)).thenReturn(existing);

        try (MockedStatic<SecurityUtils> mockedSecurity = mockStatic(SecurityUtils.class)) {
            mockedSecurity.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.empty());
            mockedSecurity.when(SecurityUtils::getCurrentUserLogin).thenReturn(Optional.empty());

            StoreStatusResponseDTO response = storeService.updateStoreStatus(5L, new UpdateStoreStatusRequestDTO(StoreStatus.ACTIVE, null));

            assertThat(response).isEqualTo(new StoreStatusResponseDTO(5L, StoreStatus.ACTIVE));
            verify(userAccountRepository, never()).countByStoreIdAndRoleAndStatus(any(), any(), any());

            ArgumentCaptor<AuditLog> logCaptor = ArgumentCaptor.forClass(AuditLog.class);
            verify(auditLogRepository).save(logCaptor.capture());
            AuditLog log = logCaptor.getValue();
            assertThat(log.getAction()).isEqualTo("STORE_STATUS_UPDATED");
            assertThat(log.getOldValue()).isEqualTo("INACTIVE");
            assertThat(log.getNewValue()).isEqualTo("ACTIVE");
            assertThat(log.getActor()).isNull();
        }
    }

    @Test
    void updateStoreStatus_StoreNotFound_ThrowsResourceNotFoundException() {
        when(storeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() ->
            storeService.updateStoreStatus(99L, new UpdateStoreStatusRequestDTO(StoreStatus.INACTIVE, false))
        ).isInstanceOf(ResourceNotFoundException.class);

        verify(storeRepository, never()).saveAndFlush(any());
        verifyNoInteractions(userAccountRepository, auditLogRepository);
    }

    private Store createStore(Long id, String name, String address, String phone, StoreStatus status, Instant createdAt) {
        Store store = new Store();
        store.setId(id);
        store.setName(name);
        store.setAddress(address);
        store.setPhone(phone);
        store.setStatus(status);
        store.setCreatedAt(createdAt);
        return store;
    }

    private UserAccount createStaff(Long id, String name, String email, Role role, AccountStatus status, Store store) {
        UserAccount user = new UserAccount();
        user.setId(id);
        user.setName(name);
        user.setEmail(email);
        user.setRole(role);
        user.setStatus(status);
        user.setStore(store);
        return user;
    }
}
