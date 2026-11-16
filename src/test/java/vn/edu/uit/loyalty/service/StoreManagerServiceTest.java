package vn.edu.uit.loyalty.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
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
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.Store;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.enumeration.AccountStatus;
import vn.edu.uit.loyalty.domain.enumeration.Role;
import vn.edu.uit.loyalty.domain.enumeration.StoreStatus;
import vn.edu.uit.loyalty.repository.UserAccountRepository;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.StoreManagerResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ResourceNotFoundException;

@ExtendWith(MockitoExtension.class)
class StoreManagerServiceTest {

    @Mock
    private UserAccountRepository userAccountRepository;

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
