package vn.edu.uit.loyalty.service;

import jakarta.annotation.Nullable;
import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.AuditLog;
import vn.edu.uit.loyalty.domain.Store;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.enumeration.AccountStatus;
import vn.edu.uit.loyalty.domain.enumeration.Role;
import vn.edu.uit.loyalty.repository.AuditLogRepository;
import vn.edu.uit.loyalty.repository.RefreshTokenRepository;
import vn.edu.uit.loyalty.repository.StoreRepository;
import vn.edu.uit.loyalty.repository.UserAccountRepository;
import vn.edu.uit.loyalty.security.SecurityActorUtils;
import vn.edu.uit.loyalty.service.dto.request.AssignStoreManagerRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.CreateStoreManagerRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateAccountStatusRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.AccountStatusResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.AssignStoreManagerResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.StoreManagerResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ResourceNotFoundException;

@Service
@Transactional
public class StoreManagerService {

    private static final Logger LOG = LoggerFactory.getLogger(StoreManagerService.class);
    private static final int MAX_PAGE_SIZE = 100;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private StoreRepository storeRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private MailService mailService;

    @Transactional(readOnly = true)
    public PageResponseDTO<StoreManagerResponseDTO> getStoreManagers(
        @Nullable String q,
        @Nullable Boolean unassigned,
        @Nullable String status,
        int page,
        int size
    ) {
        LOG.debug(
            "Request to get StoreManagers - q: {}, unassigned: {}, status: {}, page: {}, size: {}",
            q,
            unassigned,
            status,
            page,
            size
        );

        AccountStatus parsedStatus = parseStatus(status);
        int pageNumber = Math.max(1, page);
        int pageSize = Math.min(Math.max(1, size), MAX_PAGE_SIZE);
        Pageable pageable = PageRequest.of(pageNumber - 1, pageSize, Sort.by(Sort.Direction.ASC, "id"));

        Specification<UserAccount> spec = buildStoreManagerSpec(q, unassigned, parsedStatus);
        Page<UserAccount> managerPage = userAccountRepository.findAll(spec, pageable);

        List<StoreManagerResponseDTO> items = managerPage.getContent().stream().map(StoreManagerResponseDTO::fromEntity).toList();

        return PageResponseDTO.of(items, pageNumber, pageSize, managerPage.getTotalElements(), managerPage.getTotalPages());
    }

    @Transactional(readOnly = true)
    public StoreManagerResponseDTO getStoreManager(Long id) {
        LOG.debug("Request to get StoreManager : {}", id);

        UserAccount manager = userAccountRepository
            .findWithStoreByIdAndRole(id, Role.STORE_MANAGER)
            .orElseThrow(() -> new ResourceNotFoundException("StoreManager", id));

        return StoreManagerResponseDTO.fromEntity(manager);
    }

    public StoreManagerResponseDTO createStoreManager(CreateStoreManagerRequestDTO request) {
        LOG.debug("Request to create StoreManager : {}", request.email());

        if (userAccountRepository.existsByEmailIgnoreCase(request.email())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.EMAIL_EXISTS);
        }

        Store store = resolveStoreAssignment(request.storeId(), null);

        UserAccount manager = UserAccount.builder()
            .name(request.name())
            .email(request.email())
            .passwordHash(passwordEncoder.encode(request.password()))
            .role(Role.STORE_MANAGER)
            .status(AccountStatus.ACTIVE)
            .emailVerified(Boolean.TRUE)
            .createdAt(Instant.now())
            .store(store)
            .build();

        UserAccount savedManager = saveStoreManager(manager, ErrorConstants.EMAIL_EXISTS);

        mailService.sendStaffCredentialsEmail(savedManager.getEmail(), savedManager.getName(), "Store Manager", request.password());

        return StoreManagerResponseDTO.fromEntity(savedManager);
    }

    public AccountStatusResponseDTO updateStoreManagerStatus(Long id, UpdateAccountStatusRequestDTO request) {
        LOG.debug("Request to update StoreManager status : {}, {}", id, request);

        UserAccount manager = userAccountRepository
            .findWithStoreByIdAndRole(id, Role.STORE_MANAGER)
            .orElseThrow(() -> new ResourceNotFoundException("StoreManager", id));

        Store assignedStore = manager.getStore();
        if (
            request.status() == AccountStatus.ACTIVE &&
            assignedStore != null &&
            userAccountRepository.existsByStoreIdAndRoleAndStatusAndIdNot(
                assignedStore.getId(),
                Role.STORE_MANAGER,
                AccountStatus.ACTIVE,
                id
            )
        ) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.STORE_ALREADY_HAS_MANAGER);
        }

        AccountStatus previousStatus = manager.getStatus();
        manager.setStatus(request.status());
        UserAccount savedManager = saveStoreManager(manager, ErrorConstants.STORE_ALREADY_HAS_MANAGER);

        if (savedManager.getStatus() == AccountStatus.LOCKED) {
            refreshTokenRepository.revokeAllByUserId(savedManager.getId(), Instant.now());
        }

        recordAuditLog("STORE_MANAGER_STATUS_UPDATED", savedManager.getId(), previousStatus.name(), savedManager.getStatus().name());

        return new AccountStatusResponseDTO(savedManager.getId(), savedManager.getStatus());
    }

    public AssignStoreManagerResponseDTO assignStoreManager(Long id, AssignStoreManagerRequestDTO request) {
        LOG.debug("Request to update StoreManager store assignment : {}, storeId: {}", id, request.storeId());

        UserAccount manager = userAccountRepository
            .findWithStoreByIdAndRole(id, Role.STORE_MANAGER)
            .orElseThrow(() -> new ResourceNotFoundException("StoreManager", id));

        Store previousStore = manager.getStore();
        Long previousStoreId = previousStore != null ? previousStore.getId() : null;

        Store newStore = resolveStoreAssignment(request.storeId(), id);
        Long newStoreId = newStore != null ? newStore.getId() : null;

        manager.setStore(newStore);
        UserAccount savedManager = saveStoreManager(manager, ErrorConstants.STORE_ALREADY_HAS_MANAGER);

        recordAuditLog(
            "STORE_MANAGER_STORE_UPDATED",
            savedManager.getId(),
            previousStoreId != null ? String.valueOf(previousStoreId) : null,
            newStoreId != null ? String.valueOf(newStoreId) : null
        );

        String message = newStoreId != null ? "Manager assigned to store" : "Manager unassigned from store";
        return new AssignStoreManagerResponseDTO(savedManager.getId(), newStoreId, message);
    }

    // ──────────────────────────────────────────────────────────────
    // HELPER METHODS
    // ──────────────────────────────────────────────────────────────

    private void recordAuditLog(String action, Long entityId, @Nullable String oldValue, @Nullable String newValue) {
        auditLogRepository.save(
            AuditLog.builder()
                .action(action)
                .entityType("USER_ACCOUNT")
                .entityId(entityId)
                .oldValue(oldValue)
                .newValue(newValue)
                .createdAt(Instant.now())
                .actor(SecurityActorUtils.resolveCurrentActor(userAccountRepository))
                .build()
        );
    }

    @Nullable
    private Store resolveStoreAssignment(@Nullable Long storeId, @Nullable Long excludeManagerId) {
        if (storeId == null) {
            return null;
        }
        Store store = storeRepository
            .findById(storeId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, ErrorConstants.STORE_NOT_FOUND));
        boolean hasOtherActiveManager =
            excludeManagerId != null
                ? userAccountRepository.existsByStoreIdAndRoleAndStatusAndIdNot(
                      store.getId(),
                      Role.STORE_MANAGER,
                      AccountStatus.ACTIVE,
                      excludeManagerId
                  )
                : userAccountRepository.existsByStoreIdAndRoleAndStatus(store.getId(), Role.STORE_MANAGER, AccountStatus.ACTIVE);
        if (hasOtherActiveManager) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.STORE_ALREADY_HAS_MANAGER);
        }
        return store;
    }

    private UserAccount saveStoreManager(UserAccount manager, String defaultConflictCode) {
        try {
            return userAccountRepository.saveAndFlush(manager);
        } catch (DataIntegrityViolationException e) {
            String message = e.getMostSpecificCause().getMessage();
            String lowerMessage = message != null ? message.toLowerCase(Locale.ROOT) : "";
            if (
                lowerMessage.contains("ux_user_account__active_store_manager") ||
                (manager.getStore() != null && lowerMessage.contains("store_id"))
            ) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.STORE_ALREADY_HAS_MANAGER);
            }
            throw new ResponseStatusException(HttpStatus.CONFLICT, defaultConflictCode);
        }
    }

    @Nullable
    private AccountStatus parseStatus(@Nullable String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        try {
            return AccountStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.INVALID_STATUS);
        }
    }

    private Specification<UserAccount> buildStoreManagerSpec(
        @Nullable String q,
        @Nullable Boolean unassigned,
        @Nullable AccountStatus status
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("role"), Role.STORE_MANAGER));

            if (q != null && !q.isBlank()) {
                String pattern = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
                Predicate nameMatch = cb.like(cb.lower(root.get("name")), pattern);
                Predicate emailMatch = cb.like(cb.lower(root.get("email")), pattern);
                predicates.add(cb.or(nameMatch, emailMatch));
            }

            if (unassigned != null) {
                predicates.add(Boolean.TRUE.equals(unassigned) ? cb.isNull(root.get("store")) : cb.isNotNull(root.get("store")));
            }

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }

            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
