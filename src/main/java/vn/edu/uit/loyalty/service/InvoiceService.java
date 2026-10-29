package vn.edu.uit.loyalty.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.Invoice;
import vn.edu.uit.loyalty.domain.InvoiceItem;
import vn.edu.uit.loyalty.domain.Member;
import vn.edu.uit.loyalty.domain.Product;
import vn.edu.uit.loyalty.domain.Store;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.Voucher;
import vn.edu.uit.loyalty.domain.enumeration.InvoiceStatus;
import vn.edu.uit.loyalty.domain.enumeration.StoreStatus;
import vn.edu.uit.loyalty.domain.enumeration.VoucherStatus;
import vn.edu.uit.loyalty.repository.InvoiceItemRepository;
import vn.edu.uit.loyalty.repository.InvoiceRepository;
import vn.edu.uit.loyalty.repository.MemberRepository;
import vn.edu.uit.loyalty.repository.ProductRepository;
import vn.edu.uit.loyalty.repository.StoreRepository;
import vn.edu.uit.loyalty.repository.UserAccountRepository;
import vn.edu.uit.loyalty.repository.VoucherRepository;
import vn.edu.uit.loyalty.security.SecurityUtils;
import vn.edu.uit.loyalty.security.UserNotActivatedException;
import vn.edu.uit.loyalty.service.dto.request.DraftInvoiceRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.InvoiceItemRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.InvoiceItemUpdateRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.DraftInvoiceResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.InvoiceItemUpdateResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.InvoiceResponseDTO;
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
            Collections.emptyList(),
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
    // HELPER METHOD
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
}
