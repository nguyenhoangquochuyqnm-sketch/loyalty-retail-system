package vn.edu.uit.loyalty.service;

import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.AuditLog;
import vn.edu.uit.loyalty.domain.Invoice;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.Voucher;
import vn.edu.uit.loyalty.domain.enumeration.InvoiceStatus;
import vn.edu.uit.loyalty.domain.enumeration.VoucherStatus;
import vn.edu.uit.loyalty.repository.AuditLogRepository;
import vn.edu.uit.loyalty.repository.InvoiceRepository;
import vn.edu.uit.loyalty.repository.SystemConfigRepository;
import vn.edu.uit.loyalty.repository.UserAccountRepository;
import vn.edu.uit.loyalty.repository.VoucherRepository;
import vn.edu.uit.loyalty.security.SecurityActorUtils;
import vn.edu.uit.loyalty.security.SecurityUtils;
import vn.edu.uit.loyalty.service.dto.request.ApplyVoucherRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.CancelVoucherRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.ApplyVoucherResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.CancelVoucherResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.CustomerVoucherResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.RemoveVoucherResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.VoucherResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ResourceNotFoundException;

@Service
@Transactional
public class VoucherService {

    private static final Logger LOG = LoggerFactory.getLogger(VoucherService.class);

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final int DEFAULT_VOUCHER_LOCK_TTL_MINUTES = 15;

    @Autowired
    private VoucherRepository voucherRepository;

    @Autowired
    private InvoiceRepository invoiceRepository;

    @Autowired
    private SystemConfigRepository systemConfigRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private UserAccountRepository userAccountRepository;

    // ──────────────────────────────────────────────────────────────
    // APPLYING / REPLACING VOUCHER ON DRAFT INVOICE (UC8)
    // ──────────────────────────────────────────────────────────────
    @Transactional
    public ApplyVoucherResponseDTO applyVoucher(Long invoiceId, ApplyVoucherRequestDTO request) {
        Instant now = Instant.now();

        // 1. CASHIER AND INVOICE VALIDATION
        // ────────────────────────────────────────────────────────────────
        Long cashierId = SecurityUtils.getCurrentUserId().orElseThrow(() ->
            new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorConstants.UNAUTHORIZED)
        );
        Long storeId = SecurityUtils.getCurrentUserStoreId().orElseThrow(() ->
            new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorConstants.MISSING_STORE_ID)
        );

        Invoice invoice = this.invoiceRepository
            .findForUpdateById(invoiceId)
            .orElseThrow(() -> new ResourceNotFoundException("Invoice", invoiceId));

        if (!invoice.getCashier().getId().equals(cashierId) || !invoice.getStore().getId().equals(storeId)) {
            throw new AccessDeniedException("This invoice doesn't belong to current cashier");
        }
        if (invoice.getStatus() != InvoiceStatus.DRAFT) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.INVOICE_NOT_DRAFT);
        }
        // ────────────────────────────────────────────────────────────────

        // 2. LOAD VOUCHER
        Voucher voucher = this.voucherRepository
            .findByCode(request.voucherCode())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, ErrorConstants.VOUCHER_NOT_FOUND));

        // 3. OWNER VALIDATION
        if (
            voucher.getMember() == null || invoice.getMember() == null || !voucher.getMember().getId().equals(invoice.getMember().getId())
        ) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorConstants.VOUCHER_OWNER_MISMATCH);
        }

        // 4. VOUCHER AVAILABILITY VALIDATION
        boolean isCurrentVoucher =
            voucher.getStatus() == VoucherStatus.PENDING_USE &&
            voucher.getInvoice() != null &&
            invoice.getId().equals(voucher.getInvoice().getId());
        boolean isExpired =
            voucher.getStatus() == VoucherStatus.EXPIRED || (voucher.getExpiryDate() != null && !voucher.getExpiryDate().isAfter(now));
        boolean lockExpired = voucher.getLockExpiresAt() != null && !voucher.getLockExpiresAt().isAfter(now);
        boolean available =
            !isExpired &&
            (voucher.getStatus() == VoucherStatus.ACTIVE ||
                (voucher.getStatus() == VoucherStatus.PENDING_USE && lockExpired) ||
                isCurrentVoucher);
        if (!available) {
            throw createVoucherUnavailableException(voucher, now);
        }

        // 5. CHECK EXISTING VOUCHER ON INVOICE
        Voucher oldVoucher = this.voucherRepository.findByInvoiceIdAndStatus(invoiceId, VoucherStatus.PENDING_USE).orElse(null);

        if (oldVoucher != null) {
            if (oldVoucher.getId().equals(voucher.getId())) {
                return new ApplyVoucherResponseDTO(invoice.getDiscountAmount(), invoice.getTotal(), oldVoucher.getLockExpiresAt(), null);
            }

            // DIFFERENT VOUCHER STILL APPLIED BUT REPLACE = FALSE
            if (!Boolean.TRUE.equals(request.replace())) {
                ResponseStatusException ex = new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.VOUCHER_ALREADY_APPLIED);
                ex.getBody().setProperty("currentVoucherCode", oldVoucher.getCode().toString());
                throw ex;
            }
        }

        // 6. CALCULATE DISCOUNT
        BigDecimal grossTotal = invoice.getGrossTotal() != null ? invoice.getGrossTotal() : BigDecimal.ZERO;
        BigDecimal discountAmount = switch (voucher.getDiscountType()) {
            case FIXED -> voucher.getDiscountValue();
            case PERCENT -> grossTotal.multiply(voucher.getDiscountValue()).divide(BigDecimal.valueOf(100), 0, RoundingMode.FLOOR);
        };
        discountAmount = discountAmount.min(grossTotal);

        // 7. MINIMUM INVOICE AMOUNT CHECK
        if (voucher.getMinInvoiceAmount() != null && grossTotal.compareTo(voucher.getMinInvoiceAmount()) < 0) {
            BigDecimal shortfall = voucher.getMinInvoiceAmount().subtract(grossTotal);
            ResponseStatusException ex = new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.BELOW_MIN_AMOUNT);
            ex.getBody().setProperty("shortfall", shortfall);
            throw ex;
        }

        // 8. VOUCHER LOCK TIME (TTL)
        int ttlMinutes = getVoucherLockTtlMinutes();
        Instant lockExpiresAt = now.plus(ttlMinutes, ChronoUnit.MINUTES);

        // 9. ATOMIC LOCK NEW VOUCHER
        int rowsUpdated = this.voucherRepository.atomicLockUpdate(
            voucher.getId(),
            invoiceId,
            voucher.getMember().getId(),
            now,
            lockExpiresAt
        );

        if (rowsUpdated == 0) {
            Voucher freshVoucher = this.voucherRepository.findById(voucher.getId()).orElse(voucher);
            throw createVoucherUnavailableException(freshVoucher, now);
        }

        // 10. RELEASE OLD VOUCHER AND AUDIT LOG (IF REPLACEMENT)
        String replacedVoucherCode = null;
        if (oldVoucher != null && !oldVoucher.getId().equals(voucher.getId())) {
            this.voucherRepository.releaseVoucher(oldVoucher.getId(), invoiceId);

            AuditLog auditLog = AuditLog.builder()
                .action("VOUCHER_REPLACED")
                .entityType("INVOICE")
                .entityId(invoiceId)
                .oldValue(oldVoucher.getCode().toString())
                .newValue(voucher.getCode().toString())
                .createdAt(now)
                .actor(invoice.getCashier())
                .build();
            this.auditLogRepository.save(auditLog);

            replacedVoucherCode = oldVoucher.getCode().toString();
        }

        // 11. UPDATE INVOICE TOTALS
        BigDecimal newTotal = grossTotal.subtract(discountAmount);
        invoice.setDiscountAmount(discountAmount);
        invoice.setTotal(newTotal);
        this.invoiceRepository.save(invoice);

        // 12. BUILD AND RETURN RESPONSE
        return new ApplyVoucherResponseDTO(discountAmount, newTotal, lockExpiresAt, replacedVoucherCode);
    }

    // ──────────────────────────────────────────────────────────────
    // REMOVE VOUCHER
    // ──────────────────────────────────────────────────────────────
    @Transactional
    public RemoveVoucherResponseDTO removeVoucher(Long invoiceId) {
        Long cashierId = SecurityUtils.getCurrentUserId().orElseThrow(() ->
            new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorConstants.UNAUTHORIZED)
        );
        Long storeId = SecurityUtils.getCurrentUserStoreId().orElseThrow(() ->
            new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorConstants.MISSING_STORE_ID)
        );

        Invoice invoice = this.invoiceRepository
            .findForUpdateById(invoiceId)
            .orElseThrow(() -> new ResourceNotFoundException("Invoice", invoiceId));

        if (!invoice.getCashier().getId().equals(cashierId) || !invoice.getStore().getId().equals(storeId)) {
            throw new AccessDeniedException("This invoice doesn't belong to current cashier");
        }
        if (invoice.getStatus() != InvoiceStatus.DRAFT) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.INVOICE_NOT_DRAFT);
        }

        Voucher voucher = this.voucherRepository
            .findByInvoiceIdAndStatus(invoiceId, VoucherStatus.PENDING_USE)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, ErrorConstants.NO_VOUCHER_APPLIED));

        int isSucccess = this.voucherRepository.releaseVoucher(voucher.getId(), invoiceId);
        if (isSucccess == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.VOUCHER_NO_LONGER_VALID);
        }

        voucher.setStatus(VoucherStatus.ACTIVE);
        voucher.setInvoice(null);
        voucher.setLockedAt(null);
        voucher.setLockExpiresAt(null);

        BigDecimal newTotal = invoice.getGrossTotal() != null ? invoice.getGrossTotal() : BigDecimal.ZERO;
        invoice.setDiscountAmount(BigDecimal.ZERO);
        invoice.setTotal(newTotal);
        this.invoiceRepository.save(invoice);

        return new RemoveVoucherResponseDTO("Voucher released", BigDecimal.ZERO, newTotal);
    }

    // ──────────────────────────────────────────────────────────────────
    // GET CUSTOMER VOUCHERS (UPDATE THE VOUCHER STATUS BEFORE RETURN)
    // ──────────────────────────────────────────────────────────────────
    @Transactional
    public PageResponseDTO<CustomerVoucherResponseDTO> getCustomerVouchers(String status, int page, int size) {
        LOG.debug("Request to get customer vouchers - status: {}, page: {}, size: {}", status, page, size);

        Long memberId = SecurityUtils.getCurrentUserMemberId().orElseThrow(() ->
            new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorConstants.UNAUTHORIZED)
        );

        final VoucherStatus targetStatus;
        if (status != null && !status.isBlank()) {
            try {
                targetStatus = VoucherStatus.valueOf(status.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.VALIDATION_ERROR);
            }
        } else {
            targetStatus = null;
        }

        int pageNumber = Math.max(1, page);
        int pageSize = Math.min(Math.max(1, size), 100);

        Instant now = Instant.now();
        Specification<Voucher> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("member").get("id"), memberId));

            if (targetStatus != null) {
                switch (targetStatus) {
                    case USED -> predicates.add(cb.equal(root.get("status"), VoucherStatus.USED));
                    case CANCELLED -> predicates.add(cb.equal(root.get("status"), VoucherStatus.CANCELLED));
                    case EXPIRED -> predicates.add(
                        cb.or(
                            cb.equal(root.get("status"), VoucherStatus.EXPIRED),
                            cb.and(
                                root.get("status").in(VoucherStatus.ACTIVE, VoucherStatus.PENDING_USE),
                                cb.lessThanOrEqualTo(root.get("expiryDate"), now)
                            )
                        )
                    );
                    case ACTIVE -> predicates.add(
                        cb.and(
                            cb.greaterThan(root.get("expiryDate"), now),
                            cb.or(
                                cb.equal(root.get("status"), VoucherStatus.ACTIVE),
                                cb.and(
                                    cb.equal(root.get("status"), VoucherStatus.PENDING_USE),
                                    cb.isNotNull(root.get("lockExpiresAt")),
                                    cb.lessThanOrEqualTo(root.get("lockExpiresAt"), now)
                                )
                            )
                        )
                    );
                    case PENDING_USE -> predicates.add(
                        cb.and(
                            cb.equal(root.get("status"), VoucherStatus.PENDING_USE),
                            cb.greaterThan(root.get("expiryDate"), now),
                            cb.or(cb.isNull(root.get("lockExpiresAt")), cb.greaterThan(root.get("lockExpiresAt"), now))
                        )
                    );
                }
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Pageable pageable = PageRequest.of(pageNumber - 1, pageSize, Sort.by(Sort.Direction.DESC, "issuedAt", "id"));
        Page<Voucher> voucherPage = this.voucherRepository.findAll(spec, pageable);

        List<Voucher> vouchersToUpdate = new ArrayList<>();
        for (Voucher voucher : voucherPage.getContent()) {
            VoucherStatus effectiveStatus = CustomerVoucherResponseDTO.computeEffectiveStatus(voucher, now);
            if (voucher.getStatus() != effectiveStatus) {
                voucher.setStatus(effectiveStatus);
                voucher.setInvoice(null);
                voucher.setLockedAt(null);
                voucher.setLockExpiresAt(null);
                vouchersToUpdate.add(voucher);
            }
        }

        if (!vouchersToUpdate.isEmpty()) {
            this.voucherRepository.saveAll(vouchersToUpdate);
        }

        List<CustomerVoucherResponseDTO> dtoList = voucherPage
            .getContent()
            .stream()
            .map(voucher -> CustomerVoucherResponseDTO.fromEntity(voucher, now))
            .toList();

        return PageResponseDTO.of(dtoList, pageNumber, pageSize, voucherPage.getTotalElements(), voucherPage.getTotalPages());
    }

    // ──────────────────────────────────────────────────────────────
    // HELPER METHODS
    // ──────────────────────────────────────────────────────────────

    private ResponseStatusException createVoucherUnavailableException(Voucher v, Instant now) {
        ResponseStatusException ex = new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.VOUCHER_UNAVAILABLE);

        boolean expired = isExpired(v, now);
        String reason = switch (v.getStatus()) {
            case USED -> "USED";
            case CANCELLED -> "CANCELLED";
            default -> expired ? "EXPIRED" : "IN_USE_ON_ANOTHER_INVOICE";
        };
        ex.getBody().setProperty("reason", reason);

        if (expired && v.getExpiryDate() != null) {
            ex.getBody().setProperty("expiredOn", v.getExpiryDate().atZone(BUSINESS_ZONE).toLocalDate().toString());
        }
        return ex;
    }

    private boolean isExpired(Voucher v, Instant now) {
        return v.getStatus() == VoucherStatus.EXPIRED || (v.getExpiryDate() != null && !v.getExpiryDate().isAfter(now));
    }

    int getVoucherLockTtlMinutes() {
        return this.systemConfigRepository
            .findByConfigKeyIgnoreCase("voucher.lockTtlMinutes")
            .or(() -> this.systemConfigRepository.findByConfigKeyIgnoreCase("voucher_lock_ttl_minutes"))
            .map(config -> {
                try {
                    return Integer.parseInt(config.getConfigValue());
                } catch (NumberFormatException e) {
                    LOG.warn(
                        "Invalid voucher.lockTtlMinutes config value: '{}', using default {}",
                        config.getConfigValue(),
                        DEFAULT_VOUCHER_LOCK_TTL_MINUTES
                    );
                    return DEFAULT_VOUCHER_LOCK_TTL_MINUTES;
                }
            })
            .orElse(DEFAULT_VOUCHER_LOCK_TTL_MINUTES);
    }

    @Transactional(readOnly = true)
    public PageResponseDTO<VoucherResponseDTO> getVouchers(Long rewardId, Long memberId, String code, String status, int page, int size) {
        LOG.debug(
            "Request to get vouchers - rewardId: {}, memberId: {}, code: {}, status: {}, page: {}, size: {}",
            rewardId,
            memberId,
            code,
            status,
            page,
            size
        );

        int pageNumber = Math.max(1, page);
        int pageSize = Math.min(Math.max(1, size), 100);

        final VoucherStatus targetStatus;
        if (status != null && !status.isBlank()) {
            try {
                targetStatus = VoucherStatus.valueOf(status.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.VALIDATION_ERROR);
            }
        } else {
            targetStatus = null;
        }

        Specification<Voucher> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (rewardId != null) {
                predicates.add(cb.equal(root.get("reward").get("id"), rewardId));
            }

            if (memberId != null) {
                predicates.add(cb.equal(root.get("member").get("id"), memberId));
            }

            if (code != null && !code.isBlank()) {
                String trimmedCode = code.trim();
                try {
                    UUID uuid = UUID.fromString(trimmedCode);
                    predicates.add(cb.equal(root.get("code"), uuid));
                } catch (IllegalArgumentException e) {
                    predicates.add(cb.like(cb.lower(root.get("code").as(String.class)), "%" + trimmedCode.toLowerCase() + "%"));
                }
            }

            if (targetStatus != null) {
                predicates.add(cb.equal(root.get("status"), targetStatus));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Pageable pageable = PageRequest.of(pageNumber - 1, pageSize, Sort.by(Sort.Direction.ASC, "id"));
        Page<Voucher> voucherPage = this.voucherRepository.findAll(spec, pageable);

        List<VoucherResponseDTO> dtoList = voucherPage.getContent().stream().map(VoucherResponseDTO::fromEntity).toList();

        return PageResponseDTO.of(dtoList, pageNumber, pageSize, voucherPage.getTotalElements(), voucherPage.getTotalPages());
    }

    @Transactional
    public CancelVoucherResponseDTO cancelVoucher(Long id, CancelVoucherRequestDTO request) {
        LOG.debug("Request to cancel voucher : {}, {}", id, request);

        Voucher voucher = this.voucherRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Voucher", id));

        Instant now = Instant.now();
        boolean isExpired = voucher.isExpired(now);
        if (voucher.getStatus() != VoucherStatus.ACTIVE || isExpired) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.VOUCHER_NOT_CANCELLABLE);
        }

        VoucherStatus previousStatus = voucher.getStatus();
        voucher.setStatus(VoucherStatus.CANCELLED);

        UserAccount actor = SecurityActorUtils.resolveCurrentActor(this.userAccountRepository);
        voucher.setCancelledBy(actor);

        Voucher saved = this.voucherRepository.saveAndFlush(voucher);

        AuditLog auditLog = AuditLog.builder()
            .action("VOUCHER_CANCELLED")
            .entityType("VOUCHER")
            .entityId(saved.getId())
            .oldValue(previousStatus != null ? previousStatus.name() : null)
            .newValue(VoucherStatus.CANCELLED.name())
            .reason(request.reason())
            .createdAt(now)
            .actor(actor)
            .build();
        this.auditLogRepository.save(auditLog);

        return new CancelVoucherResponseDTO(saved.getId(), saved.getStatus());
    }
}
