package vn.edu.uit.loyalty.service;

import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.Invoice;
import vn.edu.uit.loyalty.domain.Ledger;
import vn.edu.uit.loyalty.domain.LedgerAllocation;
import vn.edu.uit.loyalty.domain.Voucher;
import vn.edu.uit.loyalty.domain.Wallet;
import vn.edu.uit.loyalty.domain.enumeration.LedgerEntryType;
import vn.edu.uit.loyalty.repository.LedgerAllocationRepository;
import vn.edu.uit.loyalty.repository.LedgerRepository;
import vn.edu.uit.loyalty.repository.WalletRepository;
import vn.edu.uit.loyalty.security.SecurityUtils;
import vn.edu.uit.loyalty.service.dto.response.CustomerLedgerEntryResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ResourceNotFoundException;

@Service
@Transactional
public class LedgerService {

    private static final Logger LOG = LoggerFactory.getLogger(LedgerService.class);

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    @Autowired
    private LedgerRepository ledgerRepository;

    @Autowired
    private WalletRepository walletRepository;

    @Autowired
    private LedgerAllocationRepository ledgerAllocationRepository;

    public record AvailableEarnLotProjection(Long earnLedgerId, Long remainingPoints) {}

    // ──────────────────────────────────────────────────────────────
    // RECORD AN EARNING LEDGER AND RETURN EARNING LEDGER
    // ──────────────────────────────────────────────────────────────
    @Transactional
    public Ledger createEarnEntry(Wallet wallet, Invoice invoice, int points) {
        if (points <= 0) {
            LOG.debug("Points to earn is <= 0 for invoice {}, skipping ledger entry", invoice.getId());
            return null;
        }

        // Check if the invoice has already been awarded points
        if (invoice.getId() != null && ledgerRepository.existsByInvoiceId(invoice.getId())) {
            LOG.warn("Invoice {} has already been awarded points", invoice.getId());
            return null;
        }

        Instant now = Instant.now();
        Instant expiresAt = now.atZone(ZoneId.of("Asia/Ho_Chi_Minh")).plusMonths(12).toInstant();

        Ledger ledger = Ledger.builder()
            .wallet(wallet)
            .invoice(invoice)
            .entryType(LedgerEntryType.EARN)
            .pointsDelta(points)
            .createdAt(now)
            .expiresAt(expiresAt)
            .build();

        wallet.addPoints(points);
        walletRepository.save(wallet);

        LOG.info("Created ledger EARN entry: {} points for wallet: {} - {}", points, wallet.getId(), now);

        return ledgerRepository.save(ledger);
    }

    public void createRedeemEntryWithFifoAllocation(Wallet wallet, Voucher voucher, Integer pointsRequired, Instant now) {
        Ledger ledger = ledgerRepository.save(
            Ledger.builder()
                .wallet(wallet)
                .entryType(LedgerEntryType.REDEEM)
                .pointsDelta(-pointsRequired)
                .voucher(voucher)
                .createdAt(now)
                .build()
        );

        List<AvailableEarnLotProjection> availableEarnLots = ledgerRepository.findAvailableEarnLots(wallet.getId(), now);

        int need = pointsRequired;
        for (AvailableEarnLotProjection a : availableEarnLots) {
            if (need == 0) break;
            int remain = a.remainingPoints().intValue();

            int take = Math.min(need, remain);
            this.ledgerAllocationRepository.save(
                LedgerAllocation.builder()
                    .spendLedger(ledger)
                    .earnLedger(ledgerRepository.findById(a.earnLedgerId()).orElseThrow())
                    .points(take)
                    .build()
            );

            need -= take;
        }

        if (need > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.INSUFFICIENT_POINTS);
        }
    }

    // ──────────────────────────────────────────────────────────────
    // RECORD AN EXPIRIED LEDGER AND RETURN EXPIERED POINTS
    // ──────────────────────────────────────────────────────────────
    @Transactional
    public int expireEarnLot(Long earnLedgerId, Instant now) {
        Long walletId = ledgerRepository.findWalletIdById(earnLedgerId).orElse(null);
        if (walletId == null) {
            return 0;
        }

        // LOCK WALLET
        Wallet wallet = walletRepository.findForUpdateById(walletId).orElseThrow();

        Ledger earn = ledgerRepository.findById(earnLedgerId).orElse(null);
        if (
            earn == null || earn.getEntryType() != LedgerEntryType.EARN || earn.getExpiresAt() == null || earn.getExpiresAt().isAfter(now)
        ) {
            return 0;
        }

        // IDEMPOTENCY
        if (ledgerRepository.existsByReferenceLedgerIdAndEntryType(earnLedgerId, LedgerEntryType.EXPIRE)) {
            return 0;
        }

        long spent = ledgerAllocationRepository.sumAllocatedPointsByEarnLedgerId(earnLedgerId);
        int remain = (int) (earn.getPointsDelta() - spent);
        if (remain <= 0) {
            return 0;
        }

        this.ledgerRepository.save(
            Ledger.builder()
                .wallet(wallet)
                .entryType(LedgerEntryType.EXPIRE)
                .pointsDelta(-remain)
                .referenceLedger(earn)
                .createdAt(now)
                .build()
        );

        int balance = wallet.getBalanceCache() != null ? wallet.getBalanceCache() : 0;
        int toDeduct = Math.min(remain, balance);
        if (toDeduct < remain) {
            LOG.warn(
                "Wallet {} balance cache ({}) is lower than expiring points ({}) for earn ledger {}; clamping to 0",
                wallet.getId(),
                balance,
                remain,
                earnLedgerId
            );
        }
        wallet.deductPoints(toDeduct);
        walletRepository.save(wallet);

        LOG.info("Created ledger EXPIRE entry: {} points for wallet: {} (earn ledger {})", remain, wallet.getId(), earnLedgerId);
        return remain;
    }

    // ──────────────────────────────────────────────────────────────
    // GETTING CUSTOMER LEDGER
    // ──────────────────────────────────────────────────────────────
    @Transactional(readOnly = true)
    public PageResponseDTO<CustomerLedgerEntryResponseDTO> getCustomerLedger(
        String type,
        LocalDate from,
        LocalDate to,
        int page,
        int size
    ) {
        LOG.debug("Request to get logged-in Customer ledger: type={}, from={}, to={}, page={}, size={}", type, from, to, page, size);

        Long memberId = SecurityUtils.getCurrentUserMemberId().orElseThrow(() ->
            new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorConstants.UNAUTHORIZED)
        );

        if (from != null && to != null && from.isAfter(to)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.INVALID_DATE_RANGE);
        }

        final LedgerEntryType entryType;
        if (type != null && !type.isBlank()) {
            try {
                entryType = LedgerEntryType.valueOf(type.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.VALIDATION_ERROR);
            }
        } else {
            entryType = null;
        }

        Wallet wallet = walletRepository
            .findByMemberId(memberId)
            .orElseThrow(() -> new ResourceNotFoundException("Wallet for member", memberId));

        int pageNumber = Math.max(1, page);
        int pageSize = Math.min(Math.max(1, size), 100);

        Specification<Ledger> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("wallet").get("id"), wallet.getId()));

            if (entryType != null) {
                predicates.add(cb.equal(root.get("entryType"), entryType));
            }

            if (from != null) {
                Instant start = from.atStartOfDay(BUSINESS_ZONE).toInstant();
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), start));
            }

            if (to != null) {
                Instant end = to.plusDays(1).atStartOfDay(BUSINESS_ZONE).toInstant();
                predicates.add(cb.lessThan(root.get("createdAt"), end));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Pageable pageable = PageRequest.of(pageNumber - 1, pageSize, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        Page<Ledger> ledgerPage = ledgerRepository.findAll(spec, pageable);

        List<CustomerLedgerEntryResponseDTO> dtoList = ledgerPage
            .getContent()
            .stream()
            .map(CustomerLedgerEntryResponseDTO::fromEntity)
            .toList();

        return PageResponseDTO.of(dtoList, pageNumber, pageSize, ledgerPage.getTotalElements(), ledgerPage.getTotalPages());
    }
}
