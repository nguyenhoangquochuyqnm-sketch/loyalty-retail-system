package vn.edu.uit.loyalty.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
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
import vn.edu.uit.loyalty.service.dto.response.DraftInvoiceResponseDTO;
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

    @Transactional
    public InvoiceResponseDTO addInvoiceItem(Long id, InvoiceItemRequestDTO request) {
        // Validate quantity
        if (request.quantity() == null || request.quantity() < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorConstants.INVALID_QUANTITY);
        }

        Invoice invoice = this.invoiceRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Invoice", id));

        if (invoice.getStatus() != InvoiceStatus.DRAFT) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorConstants.INVOICE_NOT_DRAFT);
        }

        Product product = this.productRepository
            .findById(request.productId())
            .filter(Product::isActive)
            .orElseThrow(() -> new ResourceNotFoundException("Product missing or inactive"));

        List<InvoiceItem> existingItems = this.invoiceItemRepository.findAllByInvoiceIdWithProduct(id);

        InvoiceItem existingItem = existingItems
            .stream()
            .filter(ii -> ii.getProduct().getId().equals(product.getId()))
            .findFirst()
            .orElse(null);

        if (existingItem != null) {
            existingItem.setQuantity(existingItem.getQuantity() + request.quantity());
        } else {
            existingItem = InvoiceItem.builder()
                .product(product)
                .invoice(invoice)
                .unitPrice(product.getPrice())
                .productName(product.getName())
                .categoryName(product.getCategory().getName())
                .categoryId(product.getCategory() != null ? product.getCategory().getId() : null)
                .quantity(request.quantity())
                .build();
            existingItems.add(existingItem);
        }
        existingItem.setLineTotal(existingItem.getUnitPrice().multiply(BigDecimal.valueOf(existingItem.getQuantity())));
        this.invoiceItemRepository.save(existingItem);

        BigDecimal grossTotal = existingItems.stream().map(InvoiceItem::getLineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);

        Voucher voucher = this.voucherRepository.findByInvoiceIdAndStatus(id, VoucherStatus.PENDING_USE).orElse(null);

        BigDecimal discount = BigDecimal.ZERO;
        if (voucher != null) {
            discount = switch (voucher.getDiscountType()) {
                case FIXED -> voucher.getDiscountValue();
                case PERCENT -> grossTotal.multiply(voucher.getDiscountValue()).divide(BigDecimal.valueOf(100), 0, RoundingMode.FLOOR);
            };
        }

        invoice.setGrossTotal(grossTotal);
        invoice.setDiscountAmount(discount);
        invoice.setTotal(grossTotal.subtract(discount));
        Invoice savedInvoice = this.invoiceRepository.save(invoice);

        return InvoiceResponseDTO.fromEntity(savedInvoice, existingItems, voucher);
    }
}
