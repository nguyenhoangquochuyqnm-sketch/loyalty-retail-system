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
import vn.edu.uit.loyalty.security.SecurityUtils;
import vn.edu.uit.loyalty.service.dto.request.CreateStoreManagerRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateAccountStatusRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.AccountStatusResponseDTO;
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

        Store store = resolveStoreAssignment(request.storeId());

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

        auditLogRepository.save(
            AuditLog.builder()
                .action("STORE_MANAGER_STATUS_UPDATED")
                .entityType("USER_ACCOUNT")
                .entityId(savedManager.getId())
                .oldValue(previousStatus.name())
                .newValue(savedManager.getStatus().name())
                .createdAt(Instant.now())
                .actor(resolveCurrentActor())
                .build()
        );

        return new AccountStatusResponseDTO(savedManager.getId(), savedManager.getStatus());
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
    private Store resolveStoreAssignment(@Nullable Long storeId) {
        if (storeId == null) {
            return null;
        }
        Store store = storeRepository
            .findById(storeId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, ErrorConstants.STORE_NOT_FOUND));
        if (userAccountRepository.existsByStoreIdAndRoleAndStatus(store.getId(), Role.STORE_MANAGER, AccountStatus.ACTIVE)) {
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
