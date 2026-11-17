package vn.edu.uit.loyalty.service;

import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.AuditLog;
import vn.edu.uit.loyalty.domain.Store;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.enumeration.Role;
import vn.edu.uit.loyalty.domain.enumeration.StoreStatus;
import vn.edu.uit.loyalty.repository.AuditLogRepository;
import vn.edu.uit.loyalty.repository.StoreRepository;
import vn.edu.uit.loyalty.repository.UserAccountRepository;
import vn.edu.uit.loyalty.security.SecurityActorUtils;
import vn.edu.uit.loyalty.security.SecurityUtils;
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

    // ──────────────────────────────────────────────────────────────
    // HELPER METHODS
    // ──────────────────────────────────────────────────────────────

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

    @Transactional(noRollbackFor = ResponseStatusException.class)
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
