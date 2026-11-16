package vn.edu.uit.loyalty.service;

import jakarta.annotation.Nullable;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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
import vn.edu.uit.loyalty.service.dto.response.StoreListItemResponseDTO.ManagerSummaryDTO;
import vn.edu.uit.loyalty.service.dto.response.StoreResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.StoreStatusResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ResourceNotFoundException;

@Service
@Transactional
public class StoreService {

    private static final Logger LOG = LoggerFactory.getLogger(StoreService.class);
    private static final int MAX_PAGE_SIZE = 100;

    @Autowired
    private StoreRepository storeRepository;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Transactional(readOnly = true)
    public PageResponseDTO<StoreListItemResponseDTO> getStores(@Nullable Boolean hasManager, @Nullable String status, int page, int size) {
        LOG.debug("Request to get Stores - hasManager: {}, status: {}, page: {}, size: {}", hasManager, status, page, size);

        StoreStatus parsedStatus = parseStatus(status);
        int pageNumber = Math.max(1, page);
        int pageSize = Math.min(Math.max(1, size), MAX_PAGE_SIZE);
        Pageable pageable = PageRequest.of(pageNumber - 1, pageSize, Sort.by(Sort.Direction.ASC, "id"));

        Specification<Store> spec = buildStoreSpec(hasManager, parsedStatus);
        Page<Store> storePage = storeRepository.findAll(spec, pageable);

        List<Store> stores = storePage.getContent();
        if (stores.isEmpty()) {
            return PageResponseDTO.of(List.of(), pageNumber, pageSize, storePage.getTotalElements(), storePage.getTotalPages());
        }

        List<Long> storeIds = stores.stream().map(Store::getId).toList();
        List<UserAccount> staffAccounts = userAccountRepository.findByStoreIdInAndRoleIn(
            storeIds,
            List.of(Role.STORE_MANAGER, Role.CASHIER)
        );

        Map<Long, ManagerSummaryDTO> managersByStoreId = new HashMap<>();
        Map<Long, Long> cashierCountsByStoreId = new HashMap<>();

        for (UserAccount account : staffAccounts) {
            Store store = account.getStore();
            if (store == null) {
                continue;
            }
            Long storeId = store.getId();
            if (account.getRole() == Role.STORE_MANAGER && account.getStatus() == AccountStatus.ACTIVE) {
                managersByStoreId.put(storeId, ManagerSummaryDTO.fromEntity(account));
            } else if (account.getRole() == Role.CASHIER) {
                cashierCountsByStoreId.merge(storeId, 1L, Long::sum);
            }
        }

        List<StoreListItemResponseDTO> items = stores
            .stream()
            .map(store -> {
                Long storeId = store.getId();
                return StoreListItemResponseDTO.fromEntity(
                    store,
                    managersByStoreId.get(storeId),
                    cashierCountsByStoreId.getOrDefault(storeId, 0L)
                );
            })
            .toList();

        return PageResponseDTO.of(items, pageNumber, pageSize, storePage.getTotalElements(), storePage.getTotalPages());
    }

    public StoreResponseDTO createStore(CreateStoreRequestDTO request) {
        LOG.debug("Request to create Store : {}", request);

        if (storeRepository.existsByNameIgnoreCase(request.name())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.DUPLICATE_NAME);
        }

        UserAccount manager = resolveAssignableManager(request.managerId());

        Store store = Store.builder()
            .name(request.name())
            .address(request.address())
            .phone(request.phone())
            .status(StoreStatus.ACTIVE)
            .createdAt(Instant.now())
            .build();

        Store savedStore = saveStore(store);

        if (manager != null) {
            manager.setStore(savedStore);
            userAccountRepository.save(manager);
        }

        return StoreResponseDTO.fromEntity(savedStore);
    }

    public StoreResponseDTO updateStore(Long id, UpdateStoreRequestDTO request) {
        LOG.debug("Request to update Store : {}, {}", id, request);

        Store store = storeRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Store", id));

        if (storeRepository.existsByNameIgnoreCaseAndIdNot(request.name(), id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.DUPLICATE_NAME);
        }

        store.setName(request.name());
        store.setAddress(request.address());
        store.setPhone(request.phone());

        return StoreResponseDTO.fromEntity(saveStore(store));
    }

    public StoreStatusResponseDTO updateStoreStatus(Long id, UpdateStoreStatusRequestDTO request) {
        LOG.debug("Request to update Store status : {}, {}", id, request);

        Store store = storeRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Store", id));

        if (request.status() == StoreStatus.INACTIVE && !Boolean.TRUE.equals(request.confirm())) {
            long activeManagers = userAccountRepository.countByStoreIdAndRoleAndStatus(id, Role.STORE_MANAGER, AccountStatus.ACTIVE);
            long activeCashiers = userAccountRepository.countByStoreIdAndRoleAndStatus(id, Role.CASHIER, AccountStatus.ACTIVE);
            if (activeManagers > 0 || activeCashiers > 0) {
                ResponseStatusException ex = new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.CONFIRMATION_REQUIRED);
                ex.getBody().setProperty("activeManagers", activeManagers);
                ex.getBody().setProperty("activeCashiers", activeCashiers);
                throw ex;
            }
        }

        StoreStatus previousStatus = store.getStatus();
        store.setStatus(request.status());
        Store savedStore = storeRepository.saveAndFlush(store);

        auditLogRepository.save(
            AuditLog.builder()
                .action("STORE_STATUS_UPDATED")
                .entityType("STORE")
                .entityId(savedStore.getId())
                .oldValue(previousStatus.name())
                .newValue(savedStore.getStatus().name())
                .createdAt(Instant.now())
                .actor(resolveCurrentActor())
                .build()
        );

        return new StoreStatusResponseDTO(savedStore.getId(), savedStore.getStatus());
    }

    // ──────────────────────────────────────────────────────────────
    // HELPER METHODS
    // ──────────────────────────────────────────────────────────────

    @Nullable
    private UserAccount resolveCurrentActor() {
        return SecurityUtils.getCurrentUserId()
            .flatMap(userAccountRepository::findById)
            .or(() -> SecurityUtils.getCurrentUserLogin().flatMap(userAccountRepository::findOneByEmailIgnoreCase))
            .orElse(null);
    }

    @Nullable
    private UserAccount resolveAssignableManager(@Nullable Long managerId) {
        if (managerId == null) {
            return null;
        }
        UserAccount manager = userAccountRepository
            .findWithStoreByIdAndRole(managerId, Role.STORE_MANAGER)
            .filter(account -> account.getStatus() == AccountStatus.ACTIVE)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, ErrorConstants.MANAGER_NOT_FOUND));
        if (manager.getStore() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.MANAGER_ALREADY_ASSIGNED);
        }
        return manager;
    }

    private Store saveStore(Store store) {
        try {
            return storeRepository.saveAndFlush(store);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.DUPLICATE_NAME);
        }
    }

    @Nullable
    private StoreStatus parseStatus(@Nullable String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        try {
            return StoreStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.INVALID_STATUS);
        }
    }

    private Specification<Store> buildStoreSpec(@Nullable Boolean hasManager, @Nullable StoreStatus status) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (hasManager != null) {
                Subquery<Long> managerSubquery = query.subquery(Long.class);
                Root<UserAccount> userRoot = managerSubquery.from(UserAccount.class);
                managerSubquery
                    .select(cb.literal(1L))
                    .where(
                        cb.equal(userRoot.get("store"), root),
                        cb.equal(userRoot.get("role"), Role.STORE_MANAGER),
                        cb.equal(userRoot.get("status"), AccountStatus.ACTIVE)
                    );
                predicates.add(Boolean.TRUE.equals(hasManager) ? cb.exists(managerSubquery) : cb.not(cb.exists(managerSubquery)));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
