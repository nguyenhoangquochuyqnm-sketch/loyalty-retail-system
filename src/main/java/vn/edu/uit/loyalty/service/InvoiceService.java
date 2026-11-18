package vn.edu.uit.loyalty.service;

import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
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
import vn.edu.uit.loyalty.domain.InvoiceItem;
import vn.edu.uit.loyalty.domain.Ledger;
import vn.edu.uit.loyalty.domain.Member;
import vn.edu.uit.loyalty.domain.MembershipTier;
import vn.edu.uit.loyalty.domain.Product;
import vn.edu.uit.loyalty.domain.Store;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.Voucher;
import vn.edu.uit.loyalty.domain.Wallet;
import vn.edu.uit.loyalty.domain.enumeration.InvoiceStatus;
import vn.edu.uit.loyalty.domain.enumeration.LedgerEntryType;
import vn.edu.uit.loyalty.domain.enumeration.StoreStatus;
import vn.edu.uit.loyalty.domain.enumeration.VoucherStatus;
import vn.edu.uit.loyalty.repository.AuditLogRepository;
import vn.edu.uit.loyalty.repository.InvoiceItemRepository;
import vn.edu.uit.loyalty.repository.InvoiceRepository;
import vn.edu.uit.loyalty.repository.LedgerRepository;
import vn.edu.uit.loyalty.repository.MemberRepository;
import vn.edu.uit.loyalty.repository.ProductRepository;
import vn.edu.uit.loyalty.repository.StoreRepository;
import vn.edu.uit.loyalty.repository.SystemConfigRepository;
import vn.edu.uit.loyalty.repository.UserAccountRepository;
import vn.edu.uit.loyalty.repository.VoucherRepository;
import vn.edu.uit.loyalty.repository.WalletRepository;
import vn.edu.uit.loyalty.security.SecurityActorUtils;
import vn.edu.uit.loyalty.security.SecurityUtils;
import vn.edu.uit.loyalty.security.UserNotActivatedException;
import vn.edu.uit.loyalty.service.dto.request.DraftInvoiceRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.InvoiceItemRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.InvoiceItemUpdateRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.CustomerInvoiceDetailResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.CustomerInvoiceSummaryResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.DraftInvoiceResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.InvoiceCancelResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.InvoiceConfirmResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.InvoiceItemUpdateResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.InvoiceResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.PointEvaluationResult;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ResourceNotFoundException;

@Service
@Transactional
public class InvoiceService {

    private static final Logger LOG = LoggerFactory.getLogger(InvoiceService.class);

    @Autowired
    private InvoiceRepository invoiceRepository;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private StoreRepository storeRepository;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private InvoiceItemRepository invoiceItemRepository;

    @Autowired
    private VoucherRepository voucherRepository;

    @Autowired
    private LedgerRepository ledgerRepository;

    @Autowired
    private EarningRuleService earningRuleService;

    @Autowired
    private WalletRepository walletRepository;

    @Autowired
    private SystemConfigRepository systemConfigRepository;

    @Autowired
    private MembershipTierService membershipTierService;

    @Autowired
    private AuditLogRepository auditLogRepository;

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final int DEFAULT_POINT_EXPIRY_MONTHS = 12;
    private static final int DEFAULT_DRAFT_TTL_MINUTES = 30;

    // ──────────────────────────────────────────────────────────────
    // CREATING DRAFT INVOICE
    // ──────────────────────────────────────────────────────────────
    public DraftInvoiceResponseDTO createDraftInvoice(DraftInvoiceRequestDTO request) {
        LOG.debug("Request to create draft Invoice for member : {}", request.memberId());

        Member member = memberRepository
            .findWithRelationshipsById(request.memberId())
            .orElseThrow(() -> new ResourceNotFoundException("Member", request.memberId()));

        if (member.getUser() == null || !member.getUser().isActivated() || !Boolean.TRUE.equals(member.getUser().getEmailVerified())) {
            throw new UserNotActivatedException("Member with id " + request.memberId() + " is not activated");
        }

        Long cashierId = SecurityUtils.getCurrentUserId().orElseThrow(() ->
            new ResponseStatusException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED")
        );

        Long storeId = SecurityUtils.getCurrentUserStoreId().orElseThrow(() ->
            new ResponseStatusException(HttpStatus.FORBIDDEN, "MISSING_STORE_ID")
        );

        Store store = storeRepository
            .findById(storeId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "INVALID_STORE_ID"));

        if (store.getStatus() != StoreStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "STORE_INACTIVE");
        }

        UserAccount cashier = userAccountRepository
            .findById(cashierId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "CASHIER_NOT_FOUND"));

        Invoice invoice = Invoice.builder()
            .status(InvoiceStatus.DRAFT)
            .grossTotal(BigDecimal.ZERO)
            .discountAmount(BigDecimal.ZERO)
            .total(BigDecimal.ZERO)
            .member(member)
            .store(store)
            .cashier(cashier)
            .createdAt(Instant.now())
            .invoiceNo(null)
            .build();

        Invoice saved = invoiceRepository.save(invoice);

        return new DraftInvoiceResponseDTO(
            saved.getId(),
            saved.getStatus(),
            saved.getMember().getId(),
            saved.getStore().getId(),
            List.of(),
            saved.getGrossTotal(),
            saved.getDiscountAmount(),
            saved.getTotal(),
            null
        );
    }

    // ──────────────────────────────────────────────────────────────
    // ADDING INVOICE ITEM
    // ──────────────────────────────────────────────────────────────
    public InvoiceResponseDTO addInvoiceItem(Long id, InvoiceItemRequestDTO request) {
        // Validate quantity
        if (request.quantity() < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.INVALID_QUANTITY);
        }

        Invoice currentInvoice = this.invoiceRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Invoice", id));

        if (currentInvoice.getStatus() != InvoiceStatus.DRAFT) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.INVOICE_NOT_DRAFT);
        }

        Product product = this.productRepository
            .findById(request.productId())
            .filter(Product::isActive)
            .orElseThrow(() -> new ResourceNotFoundException("Product missing or inactive"));

        List<InvoiceItem> currentItems = new ArrayList<>(this.invoiceItemRepository.findAllByInvoiceIdWithProduct(id));

        InvoiceItem currentItem = currentItems
            .stream()
            .filter(ii -> ii.getProduct().getId().equals(product.getId()))
            .findFirst()
            .orElse(null);

        if (currentItem != null) {
            currentItem.setQuantity(currentItem.getQuantity() + request.quantity());
        } else {
            currentItem = InvoiceItem.builder()
                .product(product)
                .invoice(currentInvoice)
                .unitPrice(product.getPrice())
                .productName(product.getName())
                .categoryName(product.getCategory().getName())
                .categoryId(product.getCategory() != null ? product.getCategory().getId() : null)
                .quantity(request.quantity())
                .build();
            currentItems.add(currentItem);
        }
        currentItem.setLineTotal(currentItem.getUnitPrice().multiply(BigDecimal.valueOf(currentItem.getQuantity())));
        this.invoiceItemRepository.save(currentItem);

        BigDecimal grossTotal = currentItems.stream().map(InvoiceItem::getLineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);

        Voucher voucher = this.voucherRepository.findByInvoiceIdAndStatus(id, VoucherStatus.PENDING_USE).orElse(null);

        BigDecimal discount = BigDecimal.ZERO;

        if (voucher != null) {
            discount = switch (voucher.getDiscountType()) {
                case FIXED -> voucher.getDiscountValue();
                case PERCENT -> grossTotal.multiply(voucher.getDiscountValue()).divide(BigDecimal.valueOf(100), 0, RoundingMode.FLOOR);
            };
            discount = discount.min(grossTotal);
        }

        currentInvoice.setGrossTotal(grossTotal);
        currentInvoice.setDiscountAmount(discount);
        currentInvoice.setTotal(grossTotal.subtract(discount));
        Invoice savedInvoice = this.invoiceRepository.save(currentInvoice);

        return InvoiceResponseDTO.fromEntity(savedInvoice, currentItems, voucher);
    }

    // ──────────────────────────────────────────────────────────────
    // UPDATING INVOICE ITEM
    // ──────────────────────────────────────────────────────────────
    public InvoiceItemUpdateResponseDTO updateInvoiceItem(Long invoiceId, Long itemId, InvoiceItemUpdateRequestDTO request) {
        // Validate quantity
        if (request.quantity() < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.INVALID_QUANTITY);
        }

        Invoice currentInvoice = this.invoiceRepository
            .findById(invoiceId)
            .orElseThrow(() -> new ResourceNotFoundException("Invoice", invoiceId));

        if (currentInvoice.getStatus() != InvoiceStatus.DRAFT) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.INVOICE_NOT_DRAFT);
        }

        List<InvoiceItem> currentItems = new ArrayList<>(this.invoiceItemRepository.findAllByInvoiceIdWithProduct(invoiceId));

        InvoiceItem currentItem = currentItems
            .stream()
            .filter(i -> i.getId().equals(itemId))
            .findFirst()
            .orElseThrow(() -> new ResourceNotFoundException("Invoice Item", itemId));

        currentItem.setQuantity(request.quantity());
        currentItem.setLineTotal(currentItem.getUnitPrice().multiply(BigDecimal.valueOf(currentItem.getQuantity())));
        this.invoiceItemRepository.save(currentItem);

        return InvoiceTotalsUpdateAndResponse(currentInvoice, currentItems);
    }

    // ──────────────────────────────────────────────────────────────
    // DELETING INVOICE ITEM
    // ──────────────────────────────────────────────────────────────
    public InvoiceItemUpdateResponseDTO deleteInvoiceItem(Long invoiceId, Long itemId) {
        Invoice currentInvoice = this.invoiceRepository
            .findById(invoiceId)
            .orElseThrow(() -> new ResourceNotFoundException("Invoice", invoiceId));

        if (currentInvoice.getStatus() != InvoiceStatus.DRAFT) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.INVOICE_NOT_DRAFT);
        }

        List<InvoiceItem> currentItems = new ArrayList<>(this.invoiceItemRepository.findAllByInvoiceIdWithProduct(invoiceId));

        InvoiceItem currentItem = currentItems
            .stream()
            .filter(i -> i.getId().equals(itemId))
            .findFirst()
            .orElseThrow(() -> new ResourceNotFoundException("Invoice Item", itemId));

        this.invoiceItemRepository.delete(currentItem);
        currentItems.remove(currentItem);

        return InvoiceTotalsUpdateAndResponse(currentInvoice, currentItems);
    }

    // ──────────────────────────────────────────────────────────────
    // CONFIRMING INVOICE (DRAFT -> PAID)
    // ──────────────────────────────────────────────────────────────
    public InvoiceConfirmResponseDTO confirmInvoice(Long invoiceId) {
        Long cashierId = SecurityUtils.getCurrentUserId().orElseThrow(() ->
            new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorConstants.UNAUTHORIZED)
        );
        Long storeId = SecurityUtils.getCurrentUserStoreId().orElseThrow(() ->
            new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorConstants.MISSING_STORE_ID)
        );

        Invoice invoice = this.invoiceRepository
            .findForUpdateById(invoiceId)
            .orElseThrow(() -> new ResourceNotFoundException("Invoice", invoiceId));

        if (invoice.getStatus() == InvoiceStatus.CANCELLED) throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            ErrorConstants.INVOICE_CANCELLED
        );

        // CASHIER & STORE VALIDATION
        if (!invoice.getCashier().getId().equals(cashierId) || !invoice.getStore().getId().equals(storeId)) throw new AccessDeniedException(
            "This invoice doesn't belong to current cashier"
        );

        // RETURN THE PREVIOUS RESULT IF THE INVOICE IS PAID (IDEMPOTENT)
        if (invoice.getStatus() == InvoiceStatus.PAID) {
            int previousPoint = this.ledgerRepository.findByInvoiceId(invoiceId).map(Ledger::getPointsDelta).orElse(0);

            return new InvoiceConfirmResponseDTO(
                invoice.getInvoiceNo(),
                invoice.getGrossTotal(),
                invoice.getDiscountAmount(),
                invoice.getTotal(),
                previousPoint,
                null
            );
        }

        List<InvoiceItem> items = this.invoiceItemRepository.findAllByInvoiceIdWithProduct(invoiceId);

        // EMPTY INVOICE CANT BE CONFIRMED
        if (items.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.EMPTY_ITEMS);
        }

        // RECALCULATE GROSSTOTAL
        BigDecimal grossTotal = items.stream().map(InvoiceItem::getLineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        invoice.setGrossTotal(grossTotal);

        BigDecimal discountAmount = BigDecimal.ZERO;
        Instant now = Instant.now();

        Voucher voucher = this.voucherRepository.findByInvoiceIdAndStatus(invoiceId, VoucherStatus.PENDING_USE).orElse(null);

        // DISCOUNT APPLIED BUT VOUCHER NO LONGER VALID
        if (voucher == null && invoice.getDiscountAmount() != null && invoice.getDiscountAmount().compareTo(BigDecimal.ZERO) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.VOUCHER_NO_LONGER_VALID);
        }

        // VOUCHER: PENDING -> USED
        if (voucher != null) {
            if (
                (voucher.getLockExpiresAt() != null && voucher.getLockExpiresAt().isBefore(now)) ||
                (voucher.getExpiryDate() != null && voucher.getExpiryDate().isBefore(now))
            ) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.VOUCHER_NO_LONGER_VALID);
            }

            voucher.setStatus(VoucherStatus.USED);
            voucher.setUsedAt(now);
            this.voucherRepository.save(voucher);

            discountAmount = switch (voucher.getDiscountType()) {
                case FIXED -> voucher.getDiscountValue();
                case PERCENT -> grossTotal.multiply(voucher.getDiscountValue()).divide(BigDecimal.valueOf(100), 0, RoundingMode.FLOOR);
            };
            discountAmount = discountAmount.min(grossTotal);
        }

        // INVOICE: DRAFT -> PAID ────────────────────────────────────
        invoice.setDiscountAmount(discountAmount);
        BigDecimal totalPaid = grossTotal.subtract(discountAmount);
        invoice.setTotal(totalPaid);
        invoice.setStatus(InvoiceStatus.PAID);
        invoice.setPaidAt(now);
        invoice.setInvoiceNo(generateInvoiceNo(now));

        Member member = invoice.getMember();
        MembershipTier currentTier = member.getTier();

        // calculate points
        PointEvaluationResult pointResult = earningRuleService.calculatePoints(invoice, items, currentTier, now);

        int pointsEarned = pointResult.pointsEarned();
        invoice.setMultiplierSnapshot(pointResult.multiplierSnapshot());
        this.invoiceRepository.saveAndFlush(invoice);
        // ──────────────────────────────────────────────────────────────

        // WALLET & LEDGER: Only if points > 0
        if (pointsEarned > 0) {
            Wallet wallet = this.walletRepository
                .findByMemberId(member.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Wallet's member", member.getId()));
            wallet.addPoints(pointsEarned);
            this.walletRepository.save(wallet);

            int expiryMonths = getPointExpiryMonths();
            Instant expiresAt = now.atZone(BUSINESS_ZONE).plusMonths(expiryMonths).toInstant();
            Ledger earnEntry = Ledger.builder()
                .entryType(LedgerEntryType.EARN)
                .pointsDelta(pointsEarned)
                .expiresAt(expiresAt)
                .createdAt(now)
                .wallet(wallet)
                .invoice(invoice)
                .build();
            this.ledgerRepository.save(earnEntry);
        }

        String newTier = this.membershipTierService.evaluateTierUpgrade(member, currentTier, now);

        return new InvoiceConfirmResponseDTO(invoice.getInvoiceNo(), grossTotal, discountAmount, totalPaid, pointsEarned, newTier);
    }

    // ──────────────────────────────────────────────────────────────
    // GETTING INVOICE
    // ──────────────────────────────────────────────────────────────
    @Transactional(readOnly = true)
    public InvoiceResponseDTO getInvoice(Long id) {
        Invoice invoice = this.invoiceRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Invoice", id));

        if (invoice.getStatus() == InvoiceStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.INVOICE_CANCELLED);
        }

        if (!SecurityUtils.hasCurrentUserThisAuthority(vn.edu.uit.loyalty.security.AuthoritiesConstants.ADMIN)) {
            Long cashierId = SecurityUtils.getCurrentUserId().orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorConstants.UNAUTHORIZED)
            );

            if (invoice.getCashier() == null || !invoice.getCashier().getId().equals(cashierId)) {
                throw new AccessDeniedException("This invoice doesn't belong to current cashier");
            }
        }

        List<InvoiceItem> items = this.invoiceItemRepository.findAllByInvoiceIdWithProduct(id);
        VoucherStatus expectedStatus = invoice.getStatus() == InvoiceStatus.PAID ? VoucherStatus.USED : VoucherStatus.PENDING_USE;
        Voucher voucher = this.voucherRepository.findByInvoiceIdAndStatus(id, expectedStatus).orElse(null);

        return InvoiceResponseDTO.fromEntity(invoice, items, voucher);
    }

    // ──────────────────────────────────────────────────────────────
    // CANCEL DRAFT INVOICE
    // ──────────────────────────────────────────────────────────────
    public InvoiceCancelResponseDTO cancelInvoice(Long invoiceId) {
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

        cancelDraftAndReleaseVouchers(invoice);

        return new InvoiceCancelResponseDTO(invoice.getId(), invoice.getStatus());
    }

    // ──────────────────────────────────────────────────────────────
    // HELPER METHODS
    // ──────────────────────────────────────────────────────────────

    private InvoiceItemUpdateResponseDTO InvoiceTotalsUpdateAndResponse(Invoice currentInvoice, List<InvoiceItem> currentItems) {
        Long invoiceId = currentInvoice.getId();
        BigDecimal grossTotal = currentItems.stream().map(InvoiceItem::getLineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);

        Voucher currentVoucher = this.voucherRepository.findByInvoiceIdAndStatus(invoiceId, VoucherStatus.PENDING_USE).orElse(null);

        BigDecimal discount = BigDecimal.ZERO;
        boolean voucherRemoved = false;

        if (currentVoucher != null) {
            if (
                (currentVoucher.getMinInvoiceAmount() != null && grossTotal.compareTo(currentVoucher.getMinInvoiceAmount()) < 0) ||
                currentItems.isEmpty()
            ) {
                currentVoucher.setStatus(VoucherStatus.ACTIVE);
                currentVoucher.setInvoice(null);
                currentVoucher.setLockedAt(null);
                currentVoucher.setLockExpiresAt(null);
                this.voucherRepository.save(currentVoucher);
                currentVoucher = null;
                voucherRemoved = true;
            } else {
                discount = switch (currentVoucher.getDiscountType()) {
                    case FIXED -> currentVoucher.getDiscountValue();
                    case PERCENT -> grossTotal
                        .multiply(currentVoucher.getDiscountValue())
                        .divide(BigDecimal.valueOf(100), 0, RoundingMode.FLOOR);
                };
                discount = discount.min(grossTotal);
            }
        }

        currentInvoice.setGrossTotal(grossTotal);
        currentInvoice.setDiscountAmount(discount);
        currentInvoice.setTotal(grossTotal.subtract(discount));
        Invoice savedInvoice = this.invoiceRepository.save(currentInvoice);

        return InvoiceItemUpdateResponseDTO.fromEntity(savedInvoice, currentItems, currentVoucher, voucherRemoved);
    }

    private String generateInvoiceNo(Instant paidAt) {
        String dateStr = paidAt.atZone(BUSINESS_ZONE).format(DATE_FMT);
        String prefix = "INV-" + dateStr + "-";
        long count = invoiceRepository.countByInvoiceNoStartingWith(prefix);
        return prefix + "%03d".formatted(count + 1);
    }

    int getPointExpiryMonths() {
        return this.systemConfigRepository
            .findByConfigKeyIgnoreCase("points.expiryMonths")
            .or(() -> this.systemConfigRepository.findByConfigKeyIgnoreCase("point_expiry_months"))
            .map(config -> {
                try {
                    return Integer.parseInt(config.getConfigValue());
                } catch (NumberFormatException e) {
                    LOG.warn(
                        "Invalid points.expiryMonths config value: '{}', using default {}",
                        config.getConfigValue(),
                        DEFAULT_POINT_EXPIRY_MONTHS
                    );
                    return DEFAULT_POINT_EXPIRY_MONTHS;
                }
            })
            .orElse(DEFAULT_POINT_EXPIRY_MONTHS);
    }

    @Transactional
    public boolean cancelExpiredDraft(Long invoiceId) {
        Invoice invoice = this.invoiceRepository.findForUpdateById(invoiceId).orElse(null);

        // ANOTHER FLOW HAS LOCKED THE ROW (PAID/CANCELED)
        if (invoice == null || invoice.getStatus() != InvoiceStatus.DRAFT) {
            return false;
        }
        cancelDraftAndReleaseVouchers(invoice);
        return true;
    }

    private void cancelDraftAndReleaseVouchers(Invoice invoice) {
        invoice.setStatus(InvoiceStatus.CANCELLED);
        this.invoiceRepository.save(invoice);
        this.voucherRepository.releaseVouchersByInvoice(invoice.getId());
    }

    @Transactional(readOnly = true)
    public int getDraftTtlMinutes() {
        return this.systemConfigRepository
            .findByConfigKeyIgnoreCase("invoice.draftTtlMinutes")
            .or(() -> this.systemConfigRepository.findByConfigKeyIgnoreCase("invoice_draft_ttl_minutes"))
            .map(config -> {
                try {
                    return Integer.parseInt(config.getConfigValue());
                } catch (NumberFormatException e) {
                    LOG.warn(
                        "Invalid invoice.draftTtlMinutes config value: '{}', using default {}",
                        config.getConfigValue(),
                        DEFAULT_DRAFT_TTL_MINUTES
                    );
                    return DEFAULT_DRAFT_TTL_MINUTES;
                }
            })
            .orElse(DEFAULT_DRAFT_TTL_MINUTES);
    }

    @Transactional(readOnly = true)
    public PageResponseDTO<CustomerInvoiceSummaryResponseDTO> getCustomerInvoices(LocalDate from, LocalDate to, int page, int size) {
        LOG.debug("Request to get customer invoices - from: {}, to: {}, page: {}, size: {}", from, to, page, size);

        Long memberId = SecurityUtils.getCurrentUserMemberId().orElseThrow(() ->
            new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorConstants.UNAUTHORIZED)
        );

        if (from != null && to != null && from.isAfter(to)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.INVALID_DATE_RANGE);
        }

        int pageNumber = Math.max(1, page);
        int pageSize = Math.min(Math.max(1, size), 100);

        Specification<Invoice> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("member").get("id"), memberId));
            predicates.add(cb.equal(root.get("status"), InvoiceStatus.PAID));

            if (from != null) {
                Instant start = from.atStartOfDay(BUSINESS_ZONE).toInstant();
                predicates.add(cb.greaterThanOrEqualTo(root.get("paidAt"), start));
            }

            if (to != null) {
                Instant end = to.plusDays(1).atStartOfDay(BUSINESS_ZONE).toInstant();
                predicates.add(cb.lessThan(root.get("paidAt"), end));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Pageable pageable = PageRequest.of(pageNumber - 1, pageSize, Sort.by(Sort.Direction.DESC, "paidAt", "id"));
        Page<Invoice> invoicePage = this.invoiceRepository.findAll(spec, pageable);

        List<Long> invoiceIds = invoicePage.getContent().stream().map(Invoice::getId).toList();

        Map<Long, Integer> pointsByInvoiceId;
        if (invoiceIds.isEmpty()) {
            pointsByInvoiceId = Map.of();
        } else {
            List<Ledger> earnLedgers = this.ledgerRepository.findAllByInvoiceIdInAndEntryType(invoiceIds, LedgerEntryType.EARN);
            pointsByInvoiceId = earnLedgers.stream().collect(Collectors.toMap(l -> l.getInvoice().getId(), Ledger::getPointsDelta));
        }

        List<CustomerInvoiceSummaryResponseDTO> dtoList = invoicePage
            .getContent()
            .stream()
            .map(invoice -> CustomerInvoiceSummaryResponseDTO.fromEntity(invoice, pointsByInvoiceId.getOrDefault(invoice.getId(), 0)))
            .toList();

        return PageResponseDTO.of(dtoList, pageNumber, pageSize, invoicePage.getTotalElements(), invoicePage.getTotalPages());
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    public CustomerInvoiceDetailResponseDTO getCustomerInvoiceDetail(Long id) {
        LOG.debug("Request to get customer invoice detail : {}", id);

        Long memberId = SecurityUtils.getCurrentUserMemberId().orElseThrow(() ->
            new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorConstants.UNAUTHORIZED)
        );

        Invoice invoice = this.invoiceRepository
            .findWithRelationshipsById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Invoice", id));

        if (!invoice.getMember().getId().equals(memberId)) {
            UserAccount actor = SecurityActorUtils.resolveCurrentActor(this.userAccountRepository);
            AuditLog auditLog = AuditLog.builder()
                .action("SECURITY_VIOLATION")
                .entityType("INVOICE")
                .entityId(id)
                .reason("Customer attempted to access another member's invoice")
                .createdAt(Instant.now())
                .actor(actor)
                .build();
            this.auditLogRepository.saveAndFlush(auditLog);
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorConstants.FORBIDDEN);
        }

        if (invoice.getStatus() != InvoiceStatus.PAID) {
            throw new ResourceNotFoundException("Invoice", id);
        }

        List<InvoiceItem> items = this.invoiceItemRepository.findAllByInvoiceIdWithProduct(id);
        Voucher usedVoucher = this.voucherRepository.findByInvoiceIdAndStatus(id, VoucherStatus.USED).orElse(null);
        int pointsEarned = this.ledgerRepository
            .findByInvoiceId(id)
            .filter(ledger -> ledger.getEntryType() == LedgerEntryType.EARN)
            .map(Ledger::getPointsDelta)
            .orElse(0);

        return CustomerInvoiceDetailResponseDTO.fromEntity(invoice, items, usedVoucher, pointsEarned);
    }
}
