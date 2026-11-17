package vn.edu.uit.loyalty.service;

import jakarta.annotation.Nullable;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.transaction.support.TransactionSynchronizationManager;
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
import vn.edu.uit.loyalty.security.SecurityActorUtils;
import vn.edu.uit.loyalty.security.SecurityUtils;
import vn.edu.uit.loyalty.service.dto.request.CreateCashierRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateAccountStatusRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateCashierRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.AccountStatusResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.CashierResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ResourceNotFoundException;

@Service
@Transactional
public class CashierService {

    private static final Logger LOG = LoggerFactory.getLogger(CashierService.class);
    private static final int MAX_PAGE_SIZE = 100;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private StoreRepository storeRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private InvoiceRepository invoiceRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private MailService mailService;

    @Transactional(readOnly = true)
    public PageResponseDTO<CashierResponseDTO> getCashiers(int page, int size) {
        LOG.debug("Request to get Cashiers - page: {}, size: {}", page, size);

        Store store = resolveManagerStore();

        int pageNumber = Math.max(1, page);
        int pageSize = Math.min(Math.max(1, size), MAX_PAGE_SIZE);
        Pageable pageable = PageRequest.of(pageNumber - 1, pageSize, Sort.by(Sort.Direction.ASC, "id"));

        Page<UserAccount> cashierPage = userAccountRepository.findByRoleAndStoreId(Role.CASHIER, store.getId(), pageable);
        List<CashierResponseDTO> items = cashierPage.getContent().stream().map(CashierResponseDTO::fromEntity).toList();

        return PageResponseDTO.of(items, pageNumber, pageSize, cashierPage.getTotalElements(), cashierPage.getTotalPages());
    }

    public CashierResponseDTO createCashier(CreateCashierRequestDTO request) {
        LOG.debug("Request to create Cashier : {}", request.email());

        Store store = resolveManagerStore();

        if (userAccountRepository.existsByEmailIgnoreCase(request.email())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.EMAIL_EXISTS);
        }

        UserAccount cashier = UserAccount.builder()
            .name(request.name())
            .email(request.email())
            .passwordHash(passwordEncoder.encode(request.password()))
            .role(Role.CASHIER)
            .status(AccountStatus.ACTIVE)
            .emailVerified(Boolean.TRUE)
            .createdAt(Instant.now())
            .store(store)
            .build();

        UserAccount savedCashier;
        try {
            savedCashier = userAccountRepository.saveAndFlush(cashier);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.EMAIL_EXISTS);
        }

        mailService.sendStaffCredentialsEmail(savedCashier.getEmail(), savedCashier.getName(), "Cashier", request.password());

        return CashierResponseDTO.fromCreatedEntity(savedCashier);
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    public CashierResponseDTO updateCashier(Long id, UpdateCashierRequestDTO request) {
        LOG.debug("Request to update Cashier : {}, name: {}", id, request.name());

        Store store = resolveManagerStore();
        UserAccount cashier = resolveScopedCashier(id, store.getId());

        cashier.setName(request.name());
        UserAccount savedCashier = userAccountRepository.saveAndFlush(cashier);

        return CashierResponseDTO.fromEntity(savedCashier);
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    public AccountStatusResponseDTO updateCashierStatus(Long id, UpdateAccountStatusRequestDTO request) {
        LOG.debug("Request to update Cashier status : {}, {}", id, request);

        Store store = resolveManagerStore();
        UserAccount cashier = resolveScopedCashier(id, store.getId());

        AccountStatus previousStatus = cashier.getStatus();
        cashier.setStatus(request.status());
        UserAccount savedCashier = userAccountRepository.saveAndFlush(cashier);

        if (savedCashier.getStatus() == AccountStatus.LOCKED) {
            refreshTokenRepository.revokeAllByUserId(savedCashier.getId(), Instant.now());
        }

        recordAuditLog("CASHIER_STATUS_UPDATED", savedCashier.getId(), previousStatus.name(), savedCashier.getStatus().name());

        return new AccountStatusResponseDTO(savedCashier.getId(), savedCashier.getStatus());
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    public void deleteCashier(Long id) {
        LOG.debug("Request to delete Cashier : {}", id);

        Store store = resolveManagerStore();
        UserAccount cashier = resolveScopedCashier(id, store.getId());

        if (invoiceRepository.existsByCashierId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.HAS_TRANSACTION_HISTORY);
        }

        Long cashierId = cashier.getId();
        String oldSnapshot = "name=%s, email=%s, status=%s".formatted(cashier.getName(), cashier.getEmail(), cashier.getStatus().name());

        refreshTokenRepository.deleteAllByUserId(cashierId);

        try {
            userAccountRepository.delete(cashier);
            userAccountRepository.flush();
        } catch (DataIntegrityViolationException e) {
            if (TransactionSynchronizationManager.isActualTransactionActive()) {
                TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            }
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.HAS_TRANSACTION_HISTORY);
        }

        recordAuditLog("CASHIER_DELETED", cashierId, oldSnapshot, null);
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

    Store resolveManagerStore() {
        Long storeId = SecurityUtils.getCurrentUserStoreId().orElseThrow(() ->
            new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorConstants.MISSING_STORE_ID)
        );
        Store store = storeRepository
            .findById(storeId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorConstants.MISSING_STORE_ID));
        if (store.getStatus() != StoreStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorConstants.STORE_INACTIVE);
        }
        return store;
    }

    UserAccount resolveScopedCashier(Long cashierId, Long managerStoreId) {
        UserAccount cashier = userAccountRepository
            .findWithStoreByIdAndRole(cashierId, Role.CASHIER)
            .orElseThrow(() -> new ResourceNotFoundException("Cashier", cashierId));

        Store cashierStore = cashier.getStore();
        if (cashierStore == null || !cashierStore.getId().equals(managerStoreId)) {
            auditLogRepository.saveAndFlush(
                AuditLog.builder()
                    .action("SECURITY_VIOLATION")
                    .entityType("USER_ACCOUNT")
                    .entityId(cashierId)
                    .reason("Store manager attempted to access cashier from another store")
                    .createdAt(Instant.now())
                    .actor(SecurityActorUtils.resolveCurrentActor(userAccountRepository))
                    .build()
            );
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorConstants.FORBIDDEN);
        }

        return cashier;
    }
}
