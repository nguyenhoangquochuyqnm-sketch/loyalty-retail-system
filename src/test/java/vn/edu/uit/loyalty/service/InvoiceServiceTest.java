package vn.edu.uit.loyalty.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.AuditLog;
import vn.edu.uit.loyalty.domain.Invoice;
import vn.edu.uit.loyalty.domain.InvoiceItem;
import vn.edu.uit.loyalty.domain.Ledger;
import vn.edu.uit.loyalty.domain.Member;
import vn.edu.uit.loyalty.domain.MembershipTier;
import vn.edu.uit.loyalty.domain.Product;
import vn.edu.uit.loyalty.domain.ProductCategory;
import vn.edu.uit.loyalty.domain.Store;
import vn.edu.uit.loyalty.domain.SystemConfig;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.Voucher;
import vn.edu.uit.loyalty.domain.Wallet;
import vn.edu.uit.loyalty.domain.enumeration.DiscountType;
import vn.edu.uit.loyalty.domain.enumeration.InvoiceStatus;
import vn.edu.uit.loyalty.domain.enumeration.LedgerEntryType;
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
import vn.edu.uit.loyalty.security.AuthoritiesConstants;
import vn.edu.uit.loyalty.security.SecurityUtils;
import vn.edu.uit.loyalty.service.dto.request.InvoiceItemUpdateRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.CustomerInvoiceDetailResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.CustomerInvoiceSummaryResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.InvoiceCancelResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.InvoiceConfirmResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.InvoiceItemUpdateResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.InvoiceResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.PointEvaluationResult;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ResourceNotFoundException;

@ExtendWith(MockitoExtension.class)
class InvoiceServiceTest {

    @Mock
    private InvoiceRepository invoiceRepository;

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private StoreRepository storeRepository;

    @Mock
    private UserAccountRepository userAccountRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private InvoiceItemRepository invoiceItemRepository;

    @Mock
    private VoucherRepository voucherRepository;

    @Mock
    private LedgerRepository ledgerRepository;

    @Mock
    private EarningRuleService earningRuleService;

    @Mock
    private WalletRepository walletRepository;

    @Mock
    private SystemConfigRepository systemConfigRepository;

    @Mock
    private MembershipTierService membershipTierService;

    @Mock
    private AuditLogRepository auditLogRepository;

    @InjectMocks
    private InvoiceService invoiceService;

    // ──────────────────────────────────────────────────────────────
    // updateInvoiceItem Tests
    // ──────────────────────────────────────────────────────────────

    @Test
    void updateInvoiceItem_success_withoutVoucher() {
        Long invoiceId = 1L;
        Long itemId = 10L;

        Member member = new Member();
        member.setId(100L);

        Invoice invoice = Invoice.builder()
            .id(invoiceId)
            .status(InvoiceStatus.DRAFT)
            .member(member)
            .grossTotal(BigDecimal.valueOf(50000))
            .discountAmount(BigDecimal.ZERO)
            .total(BigDecimal.valueOf(50000))
            .build();

        ProductCategory category = new ProductCategory();
        category.setId(5L);
        category.setName("Beverages");

        Product product = new Product();
        product.setId(200L);
        product.setName("Coffee");
        product.setCategory(category);

        InvoiceItem item = InvoiceItem.builder()
            .id(itemId)
            .invoice(invoice)
            .product(product)
            .productName("Coffee")
            .categoryId(5L)
            .categoryName("Beverages")
            .unitPrice(BigDecimal.valueOf(25000))
            .quantity(2)
            .lineTotal(BigDecimal.valueOf(50000))
            .build();

        when(invoiceRepository.findById(invoiceId)).thenReturn(Optional.of(invoice));
        when(invoiceItemRepository.findAllByInvoiceIdWithProduct(invoiceId)).thenReturn(List.of(item));
        when(voucherRepository.findByInvoiceIdAndStatus(invoiceId, VoucherStatus.PENDING_USE)).thenReturn(Optional.empty());
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> invocation.getArgument(0));

        InvoiceItemUpdateRequestDTO request = new InvoiceItemUpdateRequestDTO(4);
        InvoiceItemUpdateResponseDTO response = invoiceService.updateInvoiceItem(invoiceId, itemId, request);

        assertThat(response).isNotNull();
        assertThat(response.id()).isEqualTo(invoiceId);
        assertThat(response.grossTotal()).isEqualByComparingTo(BigDecimal.valueOf(100000));
        assertThat(response.discountAmount()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(response.total()).isEqualByComparingTo(BigDecimal.valueOf(100000));
        assertThat(response.voucherRemoved()).isFalse();
        assertThat(response.notice()).isNull();
        assertThat(response.voucher()).isNull();
        assertThat(response.items()).hasSize(1);
        assertThat(response.items().get(0).quantity()).isEqualTo(4);
        assertThat(response.items().get(0).lineTotal()).isEqualByComparingTo(BigDecimal.valueOf(100000));

        verify(invoiceItemRepository).save(item);
        verify(invoiceRepository).save(invoice);
        assertThat(item.getQuantity()).isEqualTo(4);
        assertThat(item.getLineTotal()).isEqualByComparingTo(BigDecimal.valueOf(100000));
    }

    @Test
    void updateInvoiceItem_success_withPercentVoucher_withinMinAmount() {
        Long invoiceId = 1L;
        Long itemId = 10L;

        Member member = new Member();
        member.setId(100L);

        Invoice invoice = Invoice.builder()
            .id(invoiceId)
            .status(InvoiceStatus.DRAFT)
            .member(member)
            .grossTotal(BigDecimal.valueOf(100000))
            .discountAmount(BigDecimal.valueOf(10000))
            .total(BigDecimal.valueOf(90000))
            .build();

        InvoiceItem item = InvoiceItem.builder()
            .id(itemId)
            .invoice(invoice)
            .unitPrice(BigDecimal.valueOf(50000))
            .quantity(2)
            .lineTotal(BigDecimal.valueOf(100000))
            .build();

        Voucher voucher = Voucher.builder()
            .id(300L)
            .code(UUID.randomUUID())
            .discountType(DiscountType.PERCENT)
            .discountValue(BigDecimal.valueOf(10))
            .minInvoiceAmount(BigDecimal.valueOf(100000))
            .status(VoucherStatus.PENDING_USE)
            .invoice(invoice)
            .build();

        when(invoiceRepository.findById(invoiceId)).thenReturn(Optional.of(invoice));
        when(invoiceItemRepository.findAllByInvoiceIdWithProduct(invoiceId)).thenReturn(List.of(item));
        when(voucherRepository.findByInvoiceIdAndStatus(invoiceId, VoucherStatus.PENDING_USE)).thenReturn(Optional.of(voucher));
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Update quantity to 3 -> grossTotal = 150000 >= minInvoiceAmount 100000 -> 10%
        // discount = 15000
        InvoiceItemUpdateRequestDTO request = new InvoiceItemUpdateRequestDTO(3);
        InvoiceItemUpdateResponseDTO response = invoiceService.updateInvoiceItem(invoiceId, itemId, request);

        assertThat(response.grossTotal()).isEqualByComparingTo(BigDecimal.valueOf(150000));
        assertThat(response.discountAmount()).isEqualByComparingTo(BigDecimal.valueOf(15000));
        assertThat(response.total()).isEqualByComparingTo(BigDecimal.valueOf(135000));
        assertThat(response.voucherRemoved()).isFalse();
        assertThat(response.notice()).isNull();
        assertThat(response.voucher()).isNotNull();
        assertThat(response.voucher().id()).isEqualTo(300L);

        verify(voucherRepository, never()).save(any(Voucher.class));
    }

    @Test
    void updateInvoiceItem_dropsBelowMinInvoiceAmount_removesVoucher() {
        Long invoiceId = 1L;
        Long itemId = 10L;

        Member member = new Member();
        member.setId(100L);

        Invoice invoice = Invoice.builder()
            .id(invoiceId)
            .status(InvoiceStatus.DRAFT)
            .member(member)
            .grossTotal(BigDecimal.valueOf(100000))
            .discountAmount(BigDecimal.valueOf(20000))
            .total(BigDecimal.valueOf(80000))
            .build();

        InvoiceItem item1 = InvoiceItem.builder()
            .id(itemId)
            .invoice(invoice)
            .unitPrice(BigDecimal.valueOf(50000))
            .quantity(2)
            .lineTotal(BigDecimal.valueOf(100000))
            .build();

        Voucher voucher = Voucher.builder()
            .id(300L)
            .code(UUID.randomUUID())
            .discountType(DiscountType.FIXED)
            .discountValue(BigDecimal.valueOf(20000))
            .minInvoiceAmount(BigDecimal.valueOf(100000))
            .status(VoucherStatus.PENDING_USE)
            .invoice(invoice)
            .lockedAt(Instant.now())
            .lockExpiresAt(Instant.now().plusSeconds(600))
            .build();

        when(invoiceRepository.findById(invoiceId)).thenReturn(Optional.of(invoice));
        when(invoiceItemRepository.findAllByInvoiceIdWithProduct(invoiceId)).thenReturn(List.of(item1));
        when(voucherRepository.findByInvoiceIdAndStatus(invoiceId, VoucherStatus.PENDING_USE)).thenReturn(Optional.of(voucher));
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Update quantity to 1 -> grossTotal 50000 < minInvoiceAmount 100000 -> voucher
        // removed!
        InvoiceItemUpdateRequestDTO request = new InvoiceItemUpdateRequestDTO(1);
        InvoiceItemUpdateResponseDTO response = invoiceService.updateInvoiceItem(invoiceId, itemId, request);

        assertThat(response.grossTotal()).isEqualByComparingTo(BigDecimal.valueOf(50000));
        assertThat(response.discountAmount()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(response.total()).isEqualByComparingTo(BigDecimal.valueOf(50000));
        assertThat(response.voucherRemoved()).isTrue();
        assertThat(response.notice()).isEqualTo(InvoiceItemUpdateResponseDTO.VOUCHER_REMOVED_NOTICE);
        assertThat(response.voucher()).isNull();

        ArgumentCaptor<Voucher> voucherCaptor = ArgumentCaptor.forClass(Voucher.class);
        verify(voucherRepository).save(voucherCaptor.capture());
        Voucher savedVoucher = voucherCaptor.getValue();
        assertThat(savedVoucher.getStatus()).isEqualTo(VoucherStatus.ACTIVE);
        assertThat(savedVoucher.getInvoice()).isNull();
        assertThat(savedVoucher.getLockedAt()).isNull();
        assertThat(savedVoucher.getLockExpiresAt()).isNull();
    }

    @Test
    void updateInvoiceItem_invalidQuantity_throwsBadRequest() {
        InvoiceItemUpdateRequestDTO request = new InvoiceItemUpdateRequestDTO(0);

        assertThatThrownBy(() -> invoiceService.updateInvoiceItem(1L, 10L, request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.INVALID_QUANTITY);
            });
    }

    @Test
    void updateInvoiceItem_invoiceNotFound_throwsNotFound() {
        when(invoiceRepository.findById(999L)).thenReturn(Optional.empty());

        InvoiceItemUpdateRequestDTO request = new InvoiceItemUpdateRequestDTO(2);
        assertThatThrownBy(() -> invoiceService.updateInvoiceItem(999L, 10L, request)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateInvoiceItem_invoiceNotDraft_throwsConflict() {
        Invoice invoice = Invoice.builder().id(1L).status(InvoiceStatus.PAID).build();
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));

        InvoiceItemUpdateRequestDTO request = new InvoiceItemUpdateRequestDTO(2);
        assertThatThrownBy(() -> invoiceService.updateInvoiceItem(1L, 10L, request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.INVOICE_NOT_DRAFT);
            });
    }

    @Test
    void updateInvoiceItem_itemNotFoundInInvoice_throwsNotFound() {
        Invoice invoice = Invoice.builder().id(1L).status(InvoiceStatus.DRAFT).build();
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));
        when(invoiceItemRepository.findAllByInvoiceIdWithProduct(1L)).thenReturn(List.of());

        InvoiceItemUpdateRequestDTO request = new InvoiceItemUpdateRequestDTO(2);
        assertThatThrownBy(() -> invoiceService.updateInvoiceItem(1L, 999L, request)).isInstanceOf(ResourceNotFoundException.class);
    }

    // ──────────────────────────────────────────────────────────────
    // deleteInvoiceItem Tests
    // ──────────────────────────────────────────────────────────────

    @Test
    void deleteInvoiceItem_success_withoutVoucher() {
        Long invoiceId = 1L;
        Long itemId = 10L;

        Member member = new Member();
        member.setId(100L);

        Invoice invoice = Invoice.builder()
            .id(invoiceId)
            .status(InvoiceStatus.DRAFT)
            .member(member)
            .grossTotal(BigDecimal.valueOf(100000))
            .discountAmount(BigDecimal.ZERO)
            .total(BigDecimal.valueOf(100000))
            .build();

        InvoiceItem item1 = InvoiceItem.builder()
            .id(itemId)
            .invoice(invoice)
            .unitPrice(BigDecimal.valueOf(40000))
            .quantity(1)
            .lineTotal(BigDecimal.valueOf(40000))
            .build();

        InvoiceItem item2 = InvoiceItem.builder()
            .id(20L)
            .invoice(invoice)
            .unitPrice(BigDecimal.valueOf(60000))
            .quantity(1)
            .lineTotal(BigDecimal.valueOf(60000))
            .build();

        when(invoiceRepository.findById(invoiceId)).thenReturn(Optional.of(invoice));
        when(invoiceItemRepository.findAllByInvoiceIdWithProduct(invoiceId)).thenReturn(new ArrayList<>(List.of(item1, item2)));
        when(voucherRepository.findByInvoiceIdAndStatus(invoiceId, VoucherStatus.PENDING_USE)).thenReturn(Optional.empty());
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> invocation.getArgument(0));

        InvoiceItemUpdateResponseDTO response = invoiceService.deleteInvoiceItem(invoiceId, itemId);

        assertThat(response).isNotNull();
        assertThat(response.grossTotal()).isEqualByComparingTo(BigDecimal.valueOf(60000));
        assertThat(response.discountAmount()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(response.total()).isEqualByComparingTo(BigDecimal.valueOf(60000));
        assertThat(response.voucherRemoved()).isFalse();
        assertThat(response.items()).hasSize(1);
        assertThat(response.items().get(0).id()).isEqualTo(20L);

        verify(invoiceItemRepository).delete(item1);
        verify(invoiceRepository).save(invoice);
    }

    @Test
    void deleteInvoiceItem_dropsBelowMinInvoiceAmount_removesVoucher() {
        Long invoiceId = 1L;
        Long itemId = 10L;

        Member member = new Member();
        member.setId(100L);

        Invoice invoice = Invoice.builder()
            .id(invoiceId)
            .status(InvoiceStatus.DRAFT)
            .member(member)
            .grossTotal(BigDecimal.valueOf(100000))
            .discountAmount(BigDecimal.valueOf(10000))
            .total(BigDecimal.valueOf(90000))
            .build();

        InvoiceItem item1 = InvoiceItem.builder()
            .id(itemId)
            .invoice(invoice)
            .unitPrice(BigDecimal.valueOf(40000))
            .quantity(1)
            .lineTotal(BigDecimal.valueOf(40000))
            .build();

        InvoiceItem item2 = InvoiceItem.builder()
            .id(20L)
            .invoice(invoice)
            .unitPrice(BigDecimal.valueOf(60000))
            .quantity(1)
            .lineTotal(BigDecimal.valueOf(60000))
            .build();

        Voucher voucher = Voucher.builder()
            .id(300L)
            .code(UUID.randomUUID())
            .discountType(DiscountType.PERCENT)
            .discountValue(BigDecimal.valueOf(10))
            .minInvoiceAmount(BigDecimal.valueOf(100000))
            .status(VoucherStatus.PENDING_USE)
            .invoice(invoice)
            .lockedAt(Instant.now())
            .lockExpiresAt(Instant.now().plusSeconds(600))
            .build();

        when(invoiceRepository.findById(invoiceId)).thenReturn(Optional.of(invoice));
        when(invoiceItemRepository.findAllByInvoiceIdWithProduct(invoiceId)).thenReturn(new ArrayList<>(List.of(item1, item2)));
        when(voucherRepository.findByInvoiceIdAndStatus(invoiceId, VoucherStatus.PENDING_USE)).thenReturn(Optional.of(voucher));
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Delete item1 -> grossTotal becomes 60000 < minInvoiceAmount 100000 -> voucher
        // removed!
        InvoiceItemUpdateResponseDTO response = invoiceService.deleteInvoiceItem(invoiceId, itemId);

        assertThat(response.grossTotal()).isEqualByComparingTo(BigDecimal.valueOf(60000));
        assertThat(response.discountAmount()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(response.total()).isEqualByComparingTo(BigDecimal.valueOf(60000));
        assertThat(response.voucherRemoved()).isTrue();
        assertThat(response.notice()).isEqualTo(InvoiceItemUpdateResponseDTO.VOUCHER_REMOVED_NOTICE);
        assertThat(response.voucher()).isNull();
        assertThat(response.items()).hasSize(1);
        assertThat(response.items().get(0).id()).isEqualTo(20L);

        verify(invoiceItemRepository).delete(item1);
        ArgumentCaptor<Voucher> voucherCaptor = ArgumentCaptor.forClass(Voucher.class);
        verify(voucherRepository).save(voucherCaptor.capture());
        Voucher savedVoucher = voucherCaptor.getValue();
        assertThat(savedVoucher.getStatus()).isEqualTo(VoucherStatus.ACTIVE);
        assertThat(savedVoucher.getInvoice()).isNull();
    }

    @Test
    void deleteInvoiceItem_lastItemDeleted_removesVoucher() {
        Long invoiceId = 1L;
        Long itemId = 10L;

        Invoice invoice = Invoice.builder().id(invoiceId).status(InvoiceStatus.DRAFT).build();

        InvoiceItem item1 = InvoiceItem.builder()
            .id(itemId)
            .invoice(invoice)
            .unitPrice(BigDecimal.valueOf(50000))
            .quantity(1)
            .lineTotal(BigDecimal.valueOf(50000))
            .build();

        Voucher voucher = Voucher.builder()
            .id(300L)
            .code(UUID.randomUUID())
            .discountType(DiscountType.FIXED)
            .discountValue(BigDecimal.valueOf(20000))
            .status(VoucherStatus.PENDING_USE)
            .invoice(invoice)
            .build();

        when(invoiceRepository.findById(invoiceId)).thenReturn(Optional.of(invoice));
        when(invoiceItemRepository.findAllByInvoiceIdWithProduct(invoiceId)).thenReturn(new ArrayList<>(List.of(item1)));
        when(voucherRepository.findByInvoiceIdAndStatus(invoiceId, VoucherStatus.PENDING_USE)).thenReturn(Optional.of(voucher));
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Delete last item -> items empty -> grossTotal 0 -> voucher removed
        InvoiceItemUpdateResponseDTO response = invoiceService.deleteInvoiceItem(invoiceId, itemId);

        assertThat(response.grossTotal()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(response.discountAmount()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(response.total()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(response.voucherRemoved()).isTrue();
        assertThat(response.items()).isEmpty();

        verify(invoiceItemRepository).delete(item1);
        verify(voucherRepository).save(voucher);
        assertThat(voucher.getStatus()).isEqualTo(VoucherStatus.ACTIVE);
        assertThat(voucher.getInvoice()).isNull();
    }

    @Test
    void deleteInvoiceItem_invoiceNotFound_throwsNotFound() {
        when(invoiceRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> invoiceService.deleteInvoiceItem(999L, 10L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteInvoiceItem_invoiceNotDraft_throwsConflict() {
        Invoice invoice = Invoice.builder().id(1L).status(InvoiceStatus.PAID).build();
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));

        assertThatThrownBy(() -> invoiceService.deleteInvoiceItem(1L, 10L))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.INVOICE_NOT_DRAFT);
            });
    }

    @Test
    void deleteInvoiceItem_itemNotFoundInInvoice_throwsNotFound() {
        Invoice invoice = Invoice.builder().id(1L).status(InvoiceStatus.DRAFT).build();
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));
        when(invoiceItemRepository.findAllByInvoiceIdWithProduct(1L)).thenReturn(List.of());

        assertThatThrownBy(() -> invoiceService.deleteInvoiceItem(1L, 999L)).isInstanceOf(ResourceNotFoundException.class);
    }

    // ──────────────────────────────────────────────────────────────
    // confirmInvoice Tests
    // ──────────────────────────────────────────────────────────────

    @Test
    void confirmInvoice_success_withoutVoucher_withPoints_andTierUpgrade() {
        Long invoiceId = 100L;
        Long cashierId = 1L;
        Long storeId = 10L;
        Long memberId = 200L;

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.of(cashierId));
            security.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(storeId));

            UserAccount cashier = new UserAccount();
            cashier.setId(cashierId);

            Store store = new Store();
            store.setId(storeId);

            MembershipTier bronzeTier = new MembershipTier();
            bronzeTier.setId(1L);
            bronzeTier.setName("Bronze");
            bronzeTier.setRankOrder(1);
            bronzeTier.setPointMultiplier(BigDecimal.ONE);
            bronzeTier.setEvaluationMonths(12);

            MembershipTier silverTier = new MembershipTier();
            silverTier.setId(2L);
            silverTier.setName("Silver");
            silverTier.setRankOrder(2);
            silverTier.setPointMultiplier(BigDecimal.valueOf(1.2));
            silverTier.setEvaluationMonths(12);

            Member member = new Member();
            member.setId(memberId);
            member.setTier(bronzeTier);

            Invoice invoice = Invoice.builder()
                .id(invoiceId)
                .status(InvoiceStatus.DRAFT)
                .cashier(cashier)
                .store(store)
                .member(member)
                .grossTotal(BigDecimal.valueOf(500000))
                .discountAmount(BigDecimal.ZERO)
                .total(BigDecimal.valueOf(500000))
                .build();

            InvoiceItem item = InvoiceItem.builder()
                .id(1L)
                .invoice(invoice)
                .unitPrice(BigDecimal.valueOf(500000))
                .quantity(1)
                .lineTotal(BigDecimal.valueOf(500000))
                .build();

            Wallet wallet = Wallet.builder().id(1L).member(member).balanceCache(100).build();

            when(invoiceRepository.findForUpdateById(invoiceId)).thenReturn(Optional.of(invoice));
            when(invoiceItemRepository.findAllByInvoiceIdWithProduct(invoiceId)).thenReturn(List.of(item));
            when(voucherRepository.findByInvoiceIdAndStatus(invoiceId, VoucherStatus.PENDING_USE)).thenReturn(Optional.empty());
            when(invoiceRepository.countByInvoiceNoStartingWith(anyString())).thenReturn(0L);
            when(earningRuleService.calculatePoints(eq(invoice), eq(List.of(item)), eq(bronzeTier), any(Instant.class))).thenReturn(
                new PointEvaluationResult(50, BigDecimal.ONE)
            );
            when(walletRepository.findByMemberId(memberId)).thenReturn(Optional.of(wallet));
            when(systemConfigRepository.findByConfigKeyIgnoreCase("points.expiryMonths")).thenReturn(Optional.empty());
            when(systemConfigRepository.findByConfigKeyIgnoreCase("point_expiry_months")).thenReturn(Optional.empty());
            when(membershipTierService.evaluateTierUpgrade(eq(member), eq(bronzeTier), any(Instant.class))).thenReturn("Silver");

            InvoiceConfirmResponseDTO response = invoiceService.confirmInvoice(invoiceId);

            assertThat(response).isNotNull();
            assertThat(response.invoiceNo()).startsWith("INV-");
            assertThat(response.grossTotal()).isEqualByComparingTo(BigDecimal.valueOf(500000));
            assertThat(response.discountAmount()).isEqualByComparingTo(BigDecimal.ZERO);
            assertThat(response.totalPaid()).isEqualByComparingTo(BigDecimal.valueOf(500000));
            assertThat(response.pointsEarned()).isEqualTo(50);
            assertThat(response.newTier()).isEqualTo("Silver");

            assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.PAID);
            assertThat(invoice.getPaidAt()).isNotNull();
            assertThat(wallet.getBalanceCache()).isEqualTo(150);

            verify(walletRepository).save(wallet);
            verify(ledgerRepository).save(any(Ledger.class));
            verify(membershipTierService).evaluateTierUpgrade(eq(member), eq(bronzeTier), any(Instant.class));
        }
    }

    @Test
    void confirmInvoice_success_withVoucher_zeroPoints_noLedgerWritten() {
        Long invoiceId = 100L;
        Long cashierId = 1L;
        Long storeId = 10L;
        Long memberId = 200L;

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.of(cashierId));
            security.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(storeId));

            UserAccount cashier = new UserAccount();
            cashier.setId(cashierId);

            Store store = new Store();
            store.setId(storeId);

            MembershipTier tier = new MembershipTier();
            tier.setId(1L);
            tier.setName("Bronze");
            tier.setRankOrder(1);
            tier.setPointMultiplier(BigDecimal.ONE);
            tier.setEvaluationMonths(12);

            Member member = new Member();
            member.setId(memberId);
            member.setTier(tier);

            Invoice invoice = Invoice.builder()
                .id(invoiceId)
                .status(InvoiceStatus.DRAFT)
                .cashier(cashier)
                .store(store)
                .member(member)
                .grossTotal(BigDecimal.valueOf(200000))
                .discountAmount(BigDecimal.valueOf(50000))
                .total(BigDecimal.valueOf(150000))
                .build();

            InvoiceItem item = InvoiceItem.builder()
                .id(1L)
                .invoice(invoice)
                .unitPrice(BigDecimal.valueOf(200000))
                .quantity(1)
                .lineTotal(BigDecimal.valueOf(200000))
                .build();

            Voucher voucher = Voucher.builder()
                .id(10L)
                .discountType(DiscountType.FIXED)
                .discountValue(BigDecimal.valueOf(50000))
                .status(VoucherStatus.PENDING_USE)
                .lockExpiresAt(Instant.now().plusSeconds(300))
                .expiryDate(Instant.now().plusSeconds(86400))
                .build();

            when(invoiceRepository.findForUpdateById(invoiceId)).thenReturn(Optional.of(invoice));
            when(invoiceItemRepository.findAllByInvoiceIdWithProduct(invoiceId)).thenReturn(List.of(item));
            when(voucherRepository.findByInvoiceIdAndStatus(invoiceId, VoucherStatus.PENDING_USE)).thenReturn(Optional.of(voucher));
            when(invoiceRepository.countByInvoiceNoStartingWith(anyString())).thenReturn(5L);
            // 0 points earned
            when(earningRuleService.calculatePoints(eq(invoice), eq(List.of(item)), eq(tier), any(Instant.class))).thenReturn(
                new PointEvaluationResult(0, BigDecimal.ONE)
            );
            when(membershipTierService.evaluateTierUpgrade(eq(member), eq(tier), any(Instant.class))).thenReturn(null);

            InvoiceConfirmResponseDTO response = invoiceService.confirmInvoice(invoiceId);

            assertThat(response).isNotNull();
            assertThat(response.invoiceNo()).endsWith("006");
            assertThat(response.grossTotal()).isEqualByComparingTo(BigDecimal.valueOf(200000));
            assertThat(response.discountAmount()).isEqualByComparingTo(BigDecimal.valueOf(50000));
            assertThat(response.totalPaid()).isEqualByComparingTo(BigDecimal.valueOf(150000));
            assertThat(response.pointsEarned()).isEqualTo(0);
            assertThat(response.newTier()).isNull();

            assertThat(voucher.getStatus()).isEqualTo(VoucherStatus.USED);
            verify(voucherRepository).save(voucher);

            // Points = 0: No wallet update, no EARN ledger row written!
            verify(walletRepository, never()).save(any(Wallet.class));
            verify(ledgerRepository, never()).save(any(Ledger.class));
        }
    }

    @Test
    void confirmInvoice_idempotent_alreadyPaid_returnsStoredResult() {
        Long invoiceId = 100L;
        Long cashierId = 1L;
        Long storeId = 10L;

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.of(cashierId));
            security.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(storeId));

            UserAccount cashier = new UserAccount();
            cashier.setId(cashierId);

            Store store = new Store();
            store.setId(storeId);

            Invoice paidInvoice = Invoice.builder()
                .id(invoiceId)
                .invoiceNo("INV-20261005-001")
                .status(InvoiceStatus.PAID)
                .cashier(cashier)
                .store(store)
                .grossTotal(BigDecimal.valueOf(500000))
                .discountAmount(BigDecimal.valueOf(50000))
                .total(BigDecimal.valueOf(450000))
                .build();

            Ledger ledger = Ledger.builder().pointsDelta(50).build();

            when(invoiceRepository.findForUpdateById(invoiceId)).thenReturn(Optional.of(paidInvoice));
            when(ledgerRepository.findByInvoiceId(invoiceId)).thenReturn(Optional.of(ledger));

            InvoiceConfirmResponseDTO response = invoiceService.confirmInvoice(invoiceId);

            assertThat(response).isNotNull();
            assertThat(response.invoiceNo()).isEqualTo("INV-20261005-001");
            assertThat(response.grossTotal()).isEqualByComparingTo(BigDecimal.valueOf(500000));
            assertThat(response.discountAmount()).isEqualByComparingTo(BigDecimal.valueOf(50000));
            assertThat(response.totalPaid()).isEqualByComparingTo(BigDecimal.valueOf(450000));
            assertThat(response.pointsEarned()).isEqualTo(50);
            assertThat(response.newTier()).isNull();

            // Verify no changes to DB
            verify(invoiceItemRepository, never()).findAllByInvoiceIdWithProduct(any());
            verify(earningRuleService, never()).calculatePoints(any(), any(), any(), any());
            verify(walletRepository, never()).save(any());
            verify(ledgerRepository, never()).save(any());
        }
    }

    @Test
    void confirmInvoice_invoiceNotFound_throwsNotFound() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.of(1L));
            security.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(10L));

            when(invoiceRepository.findForUpdateById(999L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> invoiceService.confirmInvoice(999L)).isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Test
    void confirmInvoice_invoiceCancelled_throwsConflict() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.of(1L));
            security.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(10L));

            Invoice invoice = Invoice.builder().id(1L).status(InvoiceStatus.CANCELLED).build();
            when(invoiceRepository.findForUpdateById(1L)).thenReturn(Optional.of(invoice));

            assertThatThrownBy(() -> invoiceService.confirmInvoice(1L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(rse.getReason()).isEqualTo(ErrorConstants.INVOICE_CANCELLED);
                });
        }
    }

    @Test
    void confirmInvoice_cashierMismatch_throwsAccessDenied() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.of(1L));
            security.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(10L));

            UserAccount otherCashier = new UserAccount();
            otherCashier.setId(2L);

            Store store = new Store();
            store.setId(10L);

            Invoice invoice = Invoice.builder().id(1L).status(InvoiceStatus.DRAFT).cashier(otherCashier).store(store).build();
            when(invoiceRepository.findForUpdateById(1L)).thenReturn(Optional.of(invoice));

            assertThatThrownBy(() -> invoiceService.confirmInvoice(1L)).isInstanceOf(AccessDeniedException.class);
        }
    }

    @Test
    void confirmInvoice_emptyItems_throwsBadRequest() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.of(1L));
            security.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(10L));

            UserAccount cashier = new UserAccount();
            cashier.setId(1L);

            Store store = new Store();
            store.setId(10L);

            Invoice invoice = Invoice.builder().id(1L).status(InvoiceStatus.DRAFT).cashier(cashier).store(store).build();
            when(invoiceRepository.findForUpdateById(1L)).thenReturn(Optional.of(invoice));
            when(invoiceItemRepository.findAllByInvoiceIdWithProduct(1L)).thenReturn(List.of());

            assertThatThrownBy(() -> invoiceService.confirmInvoice(1L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(rse.getReason()).isEqualTo(ErrorConstants.EMPTY_ITEMS);
                });
        }
    }

    @Test
    void confirmInvoice_voucherLockExpired_throwsConflict() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.of(1L));
            security.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(10L));

            UserAccount cashier = new UserAccount();
            cashier.setId(1L);

            Store store = new Store();
            store.setId(10L);

            Invoice invoice = Invoice.builder().id(1L).status(InvoiceStatus.DRAFT).cashier(cashier).store(store).build();

            InvoiceItem item = InvoiceItem.builder()
                .id(10L)
                .unitPrice(BigDecimal.valueOf(100000))
                .quantity(1)
                .lineTotal(BigDecimal.valueOf(100000))
                .build();

            Voucher expiredVoucher = Voucher.builder()
                .id(20L)
                .status(VoucherStatus.PENDING_USE)
                .lockExpiresAt(Instant.now().minusSeconds(10)) // lock expired in the past
                .build();

            when(invoiceRepository.findForUpdateById(1L)).thenReturn(Optional.of(invoice));
            when(invoiceItemRepository.findAllByInvoiceIdWithProduct(1L)).thenReturn(List.of(item));
            when(voucherRepository.findByInvoiceIdAndStatus(1L, VoucherStatus.PENDING_USE)).thenReturn(Optional.of(expiredVoucher));

            assertThatThrownBy(() -> invoiceService.confirmInvoice(1L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(rse.getReason()).isEqualTo(ErrorConstants.VOUCHER_NO_LONGER_VALID);
                });
        }
    }

    @Test
    void confirmInvoice_voucherTaken_throwsConflict() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.of(1L));
            security.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(10L));

            UserAccount cashier = new UserAccount();
            cashier.setId(1L);

            Store store = new Store();
            store.setId(10L);

            // Draft had discount > 0 from a voucher that was applied earlier
            Invoice invoice = Invoice.builder()
                .id(1L)
                .status(InvoiceStatus.DRAFT)
                .cashier(cashier)
                .store(store)
                .discountAmount(BigDecimal.valueOf(50000))
                .build();

            InvoiceItem item = InvoiceItem.builder()
                .id(10L)
                .unitPrice(BigDecimal.valueOf(100000))
                .quantity(1)
                .lineTotal(BigDecimal.valueOf(100000))
                .build();

            when(invoiceRepository.findForUpdateById(1L)).thenReturn(Optional.of(invoice));
            when(invoiceItemRepository.findAllByInvoiceIdWithProduct(1L)).thenReturn(List.of(item));
            // But now voucher is no longer PENDING_USE (it was taken or unlocked)
            when(voucherRepository.findByInvoiceIdAndStatus(1L, VoucherStatus.PENDING_USE)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> invoiceService.confirmInvoice(1L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(rse.getReason()).isEqualTo(ErrorConstants.VOUCHER_NO_LONGER_VALID);
                });
        }
    }

    // ──────────────────────────────────────────────────────────────
    // getInvoice Tests
    // ──────────────────────────────────────────────────────────────

    @Test
    void getInvoice_draft_success() {
        Long invoiceId = 2001L;
        Long cashierId = 10L;

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.of(cashierId));
            security.when(() -> SecurityUtils.hasCurrentUserThisAuthority(AuthoritiesConstants.ADMIN)).thenReturn(false);

            UserAccount cashier = new UserAccount();
            cashier.setId(cashierId);

            Member member = new Member();
            member.setId(1234L);

            Invoice invoice = Invoice.builder()
                .id(invoiceId)
                .status(InvoiceStatus.DRAFT)
                .cashier(cashier)
                .member(member)
                .grossTotal(BigDecimal.valueOf(500000))
                .discountAmount(BigDecimal.valueOf(50000))
                .total(BigDecimal.valueOf(450000))
                .build();

            Product product = new Product();
            product.setId(101L);

            InvoiceItem item = InvoiceItem.builder()
                .id(9001L)
                .product(product)
                .productName("Premium Coffee")
                .categoryName("Drinks")
                .unitPrice(BigDecimal.valueOf(50000))
                .quantity(10)
                .lineTotal(BigDecimal.valueOf(500000))
                .build();

            Voucher voucher = Voucher.builder()
                .id(55L)
                .code(UUID.fromString("a3b8f1d2-0000-0000-0000-000000000000"))
                .discountType(DiscountType.FIXED)
                .discountValue(BigDecimal.valueOf(50000))
                .status(VoucherStatus.PENDING_USE)
                .lockExpiresAt(Instant.parse("2026-10-05T08:45:00Z"))
                .invoice(invoice)
                .build();

            when(invoiceRepository.findById(invoiceId)).thenReturn(Optional.of(invoice));
            when(invoiceItemRepository.findAllByInvoiceIdWithProduct(invoiceId)).thenReturn(List.of(item));
            when(voucherRepository.findByInvoiceIdAndStatus(invoiceId, VoucherStatus.PENDING_USE)).thenReturn(Optional.of(voucher));

            InvoiceResponseDTO response = invoiceService.getInvoice(invoiceId);

            assertThat(response).isNotNull();
            assertThat(response.id()).isEqualTo(invoiceId);
            assertThat(response.invoiceNo()).isNull();
            assertThat(response.status()).isEqualTo(InvoiceStatus.DRAFT);
            assertThat(response.memberId()).isEqualTo(1234L);
            assertThat(response.items()).hasSize(1);
            assertThat(response.items().get(0).id()).isEqualTo(9001L);
            assertThat(response.items().get(0).productId()).isEqualTo(101L);
            assertThat(response.items().get(0).productName()).isEqualTo("Premium Coffee");
            assertThat(response.items().get(0).categoryName()).isEqualTo("Drinks");
            assertThat(response.items().get(0).unitPrice()).isEqualByComparingTo(BigDecimal.valueOf(50000));
            assertThat(response.items().get(0).quantity()).isEqualTo(10);
            assertThat(response.items().get(0).lineTotal()).isEqualByComparingTo(BigDecimal.valueOf(500000));
            assertThat(response.grossTotal()).isEqualByComparingTo(BigDecimal.valueOf(500000));
            assertThat(response.discountAmount()).isEqualByComparingTo(BigDecimal.valueOf(50000));
            assertThat(response.total()).isEqualByComparingTo(BigDecimal.valueOf(450000));
            assertThat(response.voucher()).isNotNull();
            assertThat(response.voucher().id()).isEqualTo(55L);
            assertThat(response.voucher().code()).isEqualTo("a3b8f1d2-0000-0000-0000-000000000000");
            assertThat(response.voucher().lockExpiresAt()).isEqualTo(Instant.parse("2026-10-05T08:45:00Z"));

            verify(invoiceRepository, never()).save(any(Invoice.class));
        }
    }

    @Test
    void getInvoice_ownPaid_success() {
        Long invoiceId = 2001L;
        Long cashierId = 10L;

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.of(cashierId));
            security.when(() -> SecurityUtils.hasCurrentUserThisAuthority(AuthoritiesConstants.ADMIN)).thenReturn(false);

            UserAccount cashier = new UserAccount();
            cashier.setId(cashierId);

            Member member = new Member();
            member.setId(1234L);

            Invoice paidInvoice = Invoice.builder()
                .id(invoiceId)
                .invoiceNo("INV-20261005-001")
                .status(InvoiceStatus.PAID)
                .cashier(cashier)
                .member(member)
                .grossTotal(BigDecimal.valueOf(500000))
                .discountAmount(BigDecimal.valueOf(50000))
                .total(BigDecimal.valueOf(450000))
                .build();

            InvoiceItem item = InvoiceItem.builder()
                .id(9001L)
                .unitPrice(BigDecimal.valueOf(50000))
                .quantity(10)
                .lineTotal(BigDecimal.valueOf(500000))
                .build();

            Voucher voucher = Voucher.builder()
                .id(55L)
                .code(UUID.randomUUID())
                .discountType(DiscountType.FIXED)
                .discountValue(BigDecimal.valueOf(50000))
                .status(VoucherStatus.USED)
                .build();

            when(invoiceRepository.findById(invoiceId)).thenReturn(Optional.of(paidInvoice));
            when(invoiceItemRepository.findAllByInvoiceIdWithProduct(invoiceId)).thenReturn(List.of(item));
            when(voucherRepository.findByInvoiceIdAndStatus(invoiceId, VoucherStatus.USED)).thenReturn(Optional.of(voucher));

            InvoiceResponseDTO response = invoiceService.getInvoice(invoiceId);

            assertThat(response).isNotNull();
            assertThat(response.id()).isEqualTo(invoiceId);
            assertThat(response.invoiceNo()).isEqualTo("INV-20261005-001");
            assertThat(response.status()).isEqualTo(InvoiceStatus.PAID);
            assertThat(response.grossTotal()).isEqualByComparingTo(BigDecimal.valueOf(500000));
            assertThat(response.discountAmount()).isEqualByComparingTo(BigDecimal.valueOf(50000));
            assertThat(response.total()).isEqualByComparingTo(BigDecimal.valueOf(450000));
            assertThat(response.items()).hasSize(1);
            assertThat(response.voucher()).isNotNull();

            verify(invoiceRepository, never()).save(any(Invoice.class));
        }
    }

    @Test
    void getInvoice_otherCashier_throwsAccessDenied() {
        Long invoiceId = 2001L;

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.of(10L));
            security.when(() -> SecurityUtils.hasCurrentUserThisAuthority(AuthoritiesConstants.ADMIN)).thenReturn(false);

            UserAccount otherCashier = new UserAccount();
            otherCashier.setId(20L);

            Invoice invoice = Invoice.builder().id(invoiceId).status(InvoiceStatus.DRAFT).cashier(otherCashier).build();

            when(invoiceRepository.findById(invoiceId)).thenReturn(Optional.of(invoice));

            assertThatThrownBy(() -> invoiceService.getInvoice(invoiceId)).isInstanceOf(AccessDeniedException.class);
        }
    }

    @Test
    void getInvoice_asAdmin_success() {
        Long invoiceId = 2001L;

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(() -> SecurityUtils.hasCurrentUserThisAuthority(AuthoritiesConstants.ADMIN)).thenReturn(true);

            UserAccount cashier = new UserAccount();
            cashier.setId(20L);

            Invoice paidInvoice = Invoice.builder()
                .id(invoiceId)
                .status(InvoiceStatus.PAID)
                .cashier(cashier)
                .grossTotal(BigDecimal.valueOf(100000))
                .discountAmount(BigDecimal.ZERO)
                .total(BigDecimal.valueOf(100000))
                .build();

            when(invoiceRepository.findById(invoiceId)).thenReturn(Optional.of(paidInvoice));
            when(invoiceItemRepository.findAllByInvoiceIdWithProduct(invoiceId)).thenReturn(List.of());
            when(voucherRepository.findByInvoiceIdAndStatus(invoiceId, VoucherStatus.USED)).thenReturn(Optional.empty());

            InvoiceResponseDTO response = invoiceService.getInvoice(invoiceId);

            assertThat(response).isNotNull();
            assertThat(response.status()).isEqualTo(InvoiceStatus.PAID);
        }
    }

    @Test
    void getInvoice_cancelled_throwsConflict() {
        Invoice invoice = Invoice.builder().id(1L).status(InvoiceStatus.CANCELLED).build();
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));

        assertThatThrownBy(() -> invoiceService.getInvoice(1L))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.INVOICE_CANCELLED);
            });
    }

    @Test
    void getInvoice_notFound_throwsNotFound() {
        when(invoiceRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> invoiceService.getInvoice(999L)).isInstanceOf(ResourceNotFoundException.class);
    }

    // ──────────────────────────────────────────────────────────────
    // 4.11 cancelInvoice & Scheduled Job Tests
    // ──────────────────────────────────────────────────────────────

    @Test
    void cancelInvoice_success_withAppliedVoucher() {
        Long invoiceId = 100L;
        Long cashierId = 1L;
        Long storeId = 10L;

        UserAccount cashier = new UserAccount();
        cashier.setId(cashierId);

        Store store = new Store();
        store.setId(storeId);

        Invoice invoice = Invoice.builder().id(invoiceId).status(InvoiceStatus.DRAFT).cashier(cashier).store(store).build();

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.of(cashierId));
            security.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(storeId));

            when(invoiceRepository.findForUpdateById(invoiceId)).thenReturn(Optional.of(invoice));

            InvoiceCancelResponseDTO response = invoiceService.cancelInvoice(invoiceId);

            assertThat(response).isNotNull();
            assertThat(response.id()).isEqualTo(invoiceId);
            assertThat(response.status()).isEqualTo(InvoiceStatus.CANCELLED);

            assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.CANCELLED);
            verify(invoiceRepository).save(invoice);
            verify(voucherRepository).releaseVouchersByInvoice(invoiceId);

            verifyNoInteractions(ledgerRepository);
            verifyNoInteractions(walletRepository);
        }
    }

    @Test
    void cancelInvoice_success_withoutVoucher() {
        Long invoiceId = 100L;
        Long cashierId = 1L;
        Long storeId = 10L;

        UserAccount cashier = new UserAccount();
        cashier.setId(cashierId);

        Store store = new Store();
        store.setId(storeId);

        Invoice invoice = Invoice.builder().id(invoiceId).status(InvoiceStatus.DRAFT).cashier(cashier).store(store).build();

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.of(cashierId));
            security.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(storeId));

            when(invoiceRepository.findForUpdateById(invoiceId)).thenReturn(Optional.of(invoice));

            InvoiceCancelResponseDTO response = invoiceService.cancelInvoice(invoiceId);

            assertThat(response).isNotNull();
            assertThat(response.id()).isEqualTo(invoiceId);
            assertThat(response.status()).isEqualTo(InvoiceStatus.CANCELLED);

            assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.CANCELLED);
            verify(invoiceRepository).save(invoice);
            verify(voucherRepository).releaseVouchersByInvoice(invoiceId);

            verifyNoInteractions(ledgerRepository);
            verifyNoInteractions(walletRepository);
        }
    }

    @Test
    void cancelInvoice_cashierMismatch_throwsAccessDenied() {
        Long cashierId = 1L;
        Long otherCashierId = 999L;
        Long storeId = 10L;

        UserAccount otherCashier = new UserAccount();
        otherCashier.setId(otherCashierId);

        Store store = new Store();
        store.setId(storeId);

        Invoice invoice = Invoice.builder().id(100L).status(InvoiceStatus.DRAFT).cashier(otherCashier).store(store).build();

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.of(cashierId));
            security.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(storeId));

            when(invoiceRepository.findForUpdateById(100L)).thenReturn(Optional.of(invoice));

            assertThatThrownBy(() -> invoiceService.cancelInvoice(100L)).isInstanceOf(AccessDeniedException.class);
        }
    }

    @Test
    void cancelInvoice_storeMismatch_throwsAccessDenied() {
        Long cashierId = 1L;
        Long storeId = 10L;
        Long otherStoreId = 999L;

        UserAccount cashier = new UserAccount();
        cashier.setId(cashierId);

        Store otherStore = new Store();
        otherStore.setId(otherStoreId);

        Invoice invoice = Invoice.builder().id(100L).status(InvoiceStatus.DRAFT).cashier(cashier).store(otherStore).build();

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.of(cashierId));
            security.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(storeId));

            when(invoiceRepository.findForUpdateById(100L)).thenReturn(Optional.of(invoice));

            assertThatThrownBy(() -> invoiceService.cancelInvoice(100L)).isInstanceOf(AccessDeniedException.class);
        }
    }

    @Test
    void cancelExpiredDraft_success() {
        Invoice draft = Invoice.builder().id(101L).status(InvoiceStatus.DRAFT).build();
        when(invoiceRepository.findForUpdateById(101L)).thenReturn(Optional.of(draft));

        boolean result = invoiceService.cancelExpiredDraft(101L);

        assertThat(result).isTrue();
        assertThat(draft.getStatus()).isEqualTo(InvoiceStatus.CANCELLED);
        verify(voucherRepository).releaseVouchersByInvoice(101L);
    }

    @Test
    void cancelExpiredDraft_notFoundOrNotDraft_returnsFalse() {
        when(invoiceRepository.findForUpdateById(101L)).thenReturn(Optional.empty());
        boolean resultNotFound = invoiceService.cancelExpiredDraft(101L);
        assertThat(resultNotFound).isFalse();

        Invoice paidInvoice = Invoice.builder().id(102L).status(InvoiceStatus.PAID).build();
        when(invoiceRepository.findForUpdateById(102L)).thenReturn(Optional.of(paidInvoice));
        boolean resultPaid = invoiceService.cancelExpiredDraft(102L);
        assertThat(resultPaid).isFalse();
        verify(voucherRepository, never()).releaseVouchersByInvoice(102L);
    }

    @Test
    void getDraftTtlMinutes_success() {
        when(systemConfigRepository.findByConfigKeyIgnoreCase("invoice.draftTtlMinutes")).thenReturn(
            Optional.of(SystemConfig.builder().configValue("15").build())
        );

        int ttl = invoiceService.getDraftTtlMinutes();
        assertThat(ttl).isEqualTo(15);
    }

    @Test
    void getDraftTtlMinutes_fallbackToUnderscoreKey() {
        when(systemConfigRepository.findByConfigKeyIgnoreCase("invoice.draftTtlMinutes")).thenReturn(Optional.empty());
        when(systemConfigRepository.findByConfigKeyIgnoreCase("invoice_draft_ttl_minutes")).thenReturn(
            Optional.of(SystemConfig.builder().configValue("20").build())
        );

        int ttl = invoiceService.getDraftTtlMinutes();
        assertThat(ttl).isEqualTo(20);
    }

    @Test
    void getDraftTtlMinutes_defaultTtlFallback() {
        when(systemConfigRepository.findByConfigKeyIgnoreCase("invoice.draftTtlMinutes")).thenReturn(Optional.empty());
        when(systemConfigRepository.findByConfigKeyIgnoreCase("invoice_draft_ttl_minutes")).thenReturn(Optional.empty());

        int ttl = invoiceService.getDraftTtlMinutes();
        assertThat(ttl).isEqualTo(30);
    }

    @Test
    void getDraftTtlMinutes_invalidConfigValue_usesDefault() {
        when(systemConfigRepository.findByConfigKeyIgnoreCase("invoice.draftTtlMinutes")).thenReturn(
            Optional.of(SystemConfig.builder().configValue("not-a-number").build())
        );

        int ttl = invoiceService.getDraftTtlMinutes();
        assertThat(ttl).isEqualTo(30);
    }

    @Test
    void getPointExpiryMonths_canonicalKey_success() {
        when(systemConfigRepository.findByConfigKeyIgnoreCase("points.expiryMonths")).thenReturn(
            Optional.of(SystemConfig.builder().configValue("18").build())
        );

        int months = invoiceService.getPointExpiryMonths();
        assertThat(months).isEqualTo(18);
    }

    @Test
    void getPointExpiryMonths_fallbackToUnderscoreKey() {
        when(systemConfigRepository.findByConfigKeyIgnoreCase("points.expiryMonths")).thenReturn(Optional.empty());
        when(systemConfigRepository.findByConfigKeyIgnoreCase("point_expiry_months")).thenReturn(
            Optional.of(SystemConfig.builder().configValue("24").build())
        );

        int months = invoiceService.getPointExpiryMonths();
        assertThat(months).isEqualTo(24);
    }

    @Test
    void getPointExpiryMonths_invalidConfigValue_usesDefault() {
        when(systemConfigRepository.findByConfigKeyIgnoreCase("points.expiryMonths")).thenReturn(
            Optional.of(SystemConfig.builder().configValue("not-a-number").build())
        );

        int months = invoiceService.getPointExpiryMonths();
        assertThat(months).isEqualTo(12);
    }

    @Test
    void getCustomerInvoices_success_withPointsEarned() {
        Long memberId = 100L;
        try (MockedStatic<SecurityUtils> securityUtils = mockStatic(SecurityUtils.class)) {
            securityUtils.when(SecurityUtils::getCurrentUserMemberId).thenReturn(Optional.of(memberId));

            Store store1 = new Store();
            store1.setId(1L);
            store1.setName("Store ABC");

            Store store2 = new Store();
            store2.setId(2L);
            store2.setName("Store XYZ");

            Member member = new Member();
            member.setId(memberId);

            Invoice inv1 = Invoice.builder()
                .id(1001L)
                .invoiceNo("INV-20261005-001")
                .store(store1)
                .member(member)
                .status(InvoiceStatus.PAID)
                .total(BigDecimal.valueOf(450000))
                .paidAt(Instant.parse("2026-10-05T08:30:00Z"))
                .build();

            Invoice inv2 = Invoice.builder()
                .id(1002L)
                .invoiceNo("INV-20261006-002")
                .store(store2)
                .member(member)
                .status(InvoiceStatus.PAID)
                .total(BigDecimal.valueOf(120000))
                .paidAt(Instant.parse("2026-10-06T14:15:00Z"))
                .build();

            List<Invoice> invoiceList = List.of(inv2, inv1);
            Page<Invoice> page = new PageImpl<>(invoiceList, PageRequest.of(0, 20), invoiceList.size());

            when(invoiceRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);

            Ledger earnLedger = Ledger.builder().id(501L).invoice(inv1).entryType(LedgerEntryType.EARN).pointsDelta(50).build();

            when(ledgerRepository.findAllByInvoiceIdInAndEntryType(List.of(1002L, 1001L), LedgerEntryType.EARN)).thenReturn(
                List.of(earnLedger)
            );

            PageResponseDTO<CustomerInvoiceSummaryResponseDTO> response = invoiceService.getCustomerInvoices(null, null, 1, 20);

            assertThat(response.data()).hasSize(2);
            assertThat(response.pagination().totalElements()).isEqualTo(2);
            assertThat(response.pagination().page()).isEqualTo(1);
            assertThat(response.pagination().size()).isEqualTo(20);

            // inv2: no earn ledger -> 0 points
            assertThat(response.data().get(0).id()).isEqualTo(1002L);
            assertThat(response.data().get(0).invoiceNo()).isEqualTo("INV-20261006-002");
            assertThat(response.data().get(0).storeName()).isEqualTo("Store XYZ");
            assertThat(response.data().get(0).total()).isEqualTo(BigDecimal.valueOf(120000));
            assertThat(response.data().get(0).pointsEarned()).isEqualTo(0);
            assertThat(response.data().get(0).paidAt()).isEqualTo(Instant.parse("2026-10-06T14:15:00Z"));

            // inv1: earn ledger -> 50 points
            assertThat(response.data().get(1).id()).isEqualTo(1001L);
            assertThat(response.data().get(1).invoiceNo()).isEqualTo("INV-20261005-001");
            assertThat(response.data().get(1).storeName()).isEqualTo("Store ABC");
            assertThat(response.data().get(1).total()).isEqualTo(BigDecimal.valueOf(450000));
            assertThat(response.data().get(1).pointsEarned()).isEqualTo(50);
            assertThat(response.data().get(1).paidAt()).isEqualTo(Instant.parse("2026-10-05T08:30:00Z"));

            ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
            verify(invoiceRepository).findAll(any(Specification.class), pageableCaptor.capture());
            Pageable capturedPageable = pageableCaptor.getValue();
            assertThat(capturedPageable.getPageNumber()).isEqualTo(0);
            assertThat(capturedPageable.getPageSize()).isEqualTo(20);
            assertThat(capturedPageable.getSort().getOrderFor("paidAt")).isNotNull();
            assertThat(capturedPageable.getSort().getOrderFor("paidAt").isDescending()).isTrue();
        }
    }

    @Test
    void getCustomerInvoices_withDateRange_filtersCorrectly() {
        Long memberId = 100L;
        try (MockedStatic<SecurityUtils> securityUtils = mockStatic(SecurityUtils.class)) {
            securityUtils.when(SecurityUtils::getCurrentUserMemberId).thenReturn(Optional.of(memberId));

            when(invoiceRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(
                new PageImpl<>(List.of(), PageRequest.of(0, 20), 0)
            );

            PageResponseDTO<CustomerInvoiceSummaryResponseDTO> response = invoiceService.getCustomerInvoices(
                LocalDate.of(2026, 10, 1),
                LocalDate.of(2026, 10, 31),
                1,
                20
            );

            assertThat(response.data()).isEmpty();
            verify(invoiceRepository).findAll(any(Specification.class), any(Pageable.class));
            verifyNoInteractions(ledgerRepository);
        }
    }

    @Test
    void getCustomerInvoices_invalidDateRange_throwsBadRequest() {
        Long memberId = 100L;
        try (MockedStatic<SecurityUtils> securityUtils = mockStatic(SecurityUtils.class)) {
            securityUtils.when(SecurityUtils::getCurrentUserMemberId).thenReturn(Optional.of(memberId));

            assertThatThrownBy(() -> invoiceService.getCustomerInvoices(LocalDate.of(2026, 10, 31), LocalDate.of(2026, 10, 1), 1, 20))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(rse.getReason()).isEqualTo(ErrorConstants.INVALID_DATE_RANGE);
                });

            verifyNoInteractions(invoiceRepository);
            verifyNoInteractions(ledgerRepository);
        }
    }

    @Test
    void getCustomerInvoices_unauthorized_throwsUnauthorized() {
        try (MockedStatic<SecurityUtils> securityUtils = mockStatic(SecurityUtils.class)) {
            securityUtils.when(SecurityUtils::getCurrentUserMemberId).thenReturn(Optional.empty());

            assertThatThrownBy(() -> invoiceService.getCustomerInvoices(null, null, 1, 20))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
                    assertThat(rse.getReason()).isEqualTo(ErrorConstants.UNAUTHORIZED);
                });

            verifyNoInteractions(invoiceRepository);
            verifyNoInteractions(ledgerRepository);
        }
    }

    @Test
    void getCustomerInvoiceDetail_success_withVoucherAndPoints() {
        Long memberId = 100L;
        Long invoiceId = 1001L;

        try (MockedStatic<SecurityUtils> securityUtils = mockStatic(SecurityUtils.class)) {
            securityUtils.when(SecurityUtils::getCurrentUserMemberId).thenReturn(Optional.of(memberId));

            Member member = new Member();
            member.setId(memberId);

            Store store = new Store();
            store.setId(1L);
            store.setName("Store ABC");

            Invoice invoice = Invoice.builder()
                .id(invoiceId)
                .invoiceNo("INV-20261005-001")
                .store(store)
                .member(member)
                .status(InvoiceStatus.PAID)
                .grossTotal(BigDecimal.valueOf(500000))
                .discountAmount(BigDecimal.valueOf(50000))
                .total(BigDecimal.valueOf(450000))
                .paidAt(Instant.parse("2026-10-05T08:30:00Z"))
                .build();

            InvoiceItem item1 = InvoiceItem.builder()
                .id(1L)
                .productName("Premium Coffee")
                .categoryName("Beverages")
                .unitPrice(BigDecimal.valueOf(50000))
                .quantity(3)
                .lineTotal(BigDecimal.valueOf(150000))
                .build();

            InvoiceItem item2 = InvoiceItem.builder()
                .id(2L)
                .productName("Organic Tea")
                .categoryName("Beverages")
                .unitPrice(BigDecimal.valueOf(350000))
                .quantity(1)
                .lineTotal(BigDecimal.valueOf(350000))
                .build();

            UUID voucherCode = UUID.fromString("a3b8f1d2-0000-0000-0000-000000000000");
            Voucher voucher = Voucher.builder()
                .id(55L)
                .code(voucherCode)
                .discountType(DiscountType.FIXED)
                .discountValue(BigDecimal.valueOf(50000))
                .status(VoucherStatus.USED)
                .build();

            Ledger earnLedger = Ledger.builder().id(501L).invoice(invoice).entryType(LedgerEntryType.EARN).pointsDelta(50).build();

            when(invoiceRepository.findWithRelationshipsById(invoiceId)).thenReturn(Optional.of(invoice));
            when(invoiceItemRepository.findAllByInvoiceIdWithProduct(invoiceId)).thenReturn(List.of(item1, item2));
            when(voucherRepository.findByInvoiceIdAndStatus(invoiceId, VoucherStatus.USED)).thenReturn(Optional.of(voucher));
            when(ledgerRepository.findByInvoiceId(invoiceId)).thenReturn(Optional.of(earnLedger));

            CustomerInvoiceDetailResponseDTO response = invoiceService.getCustomerInvoiceDetail(invoiceId);

            assertThat(response.id()).isEqualTo(1001L);
            assertThat(response.invoiceNo()).isEqualTo("INV-20261005-001");
            assertThat(response.storeName()).isEqualTo("Store ABC");
            assertThat(response.paidAt()).isEqualTo(Instant.parse("2026-10-05T08:30:00Z"));
            assertThat(response.grossTotal()).isEqualTo(BigDecimal.valueOf(500000));
            assertThat(response.discountAmount()).isEqualTo(BigDecimal.valueOf(50000));
            assertThat(response.total()).isEqualTo(BigDecimal.valueOf(450000));
            assertThat(response.pointsEarned()).isEqualTo(50);

            assertThat(response.items()).hasSize(2);
            assertThat(response.items().get(0).productName()).isEqualTo("Premium Coffee");
            assertThat(response.items().get(0).categoryName()).isEqualTo("Beverages");
            assertThat(response.items().get(0).unitPrice()).isEqualTo(BigDecimal.valueOf(50000));
            assertThat(response.items().get(0).quantity()).isEqualTo(3);
            assertThat(response.items().get(0).lineTotal()).isEqualTo(BigDecimal.valueOf(150000));

            assertThat(response.voucher()).isNotNull();
            assertThat(response.voucher().code()).isEqualTo("a3b8f1d2-0000-0000-0000-000000000000");
            assertThat(response.voucher().discountType()).isEqualTo(DiscountType.FIXED);
            assertThat(response.voucher().discountValue()).isEqualTo(BigDecimal.valueOf(50000));

            verifyNoInteractions(auditLogRepository);
        }
    }

    @Test
    void getCustomerInvoiceDetail_success_withoutVoucherAndZeroPoints() {
        Long memberId = 100L;
        Long invoiceId = 1002L;

        try (MockedStatic<SecurityUtils> securityUtils = mockStatic(SecurityUtils.class)) {
            securityUtils.when(SecurityUtils::getCurrentUserMemberId).thenReturn(Optional.of(memberId));

            Member member = new Member();
            member.setId(memberId);

            Store store = new Store();
            store.setId(1L);
            store.setName("Store ABC");

            Invoice invoice = Invoice.builder()
                .id(invoiceId)
                .invoiceNo("INV-20261006-002")
                .store(store)
                .member(member)
                .status(InvoiceStatus.PAID)
                .grossTotal(BigDecimal.valueOf(120000))
                .discountAmount(null)
                .total(BigDecimal.valueOf(120000))
                .paidAt(Instant.parse("2026-10-06T14:15:00Z"))
                .build();

            when(invoiceRepository.findWithRelationshipsById(invoiceId)).thenReturn(Optional.of(invoice));
            when(invoiceItemRepository.findAllByInvoiceIdWithProduct(invoiceId)).thenReturn(List.of());
            when(voucherRepository.findByInvoiceIdAndStatus(invoiceId, VoucherStatus.USED)).thenReturn(Optional.empty());
            when(ledgerRepository.findByInvoiceId(invoiceId)).thenReturn(Optional.empty());

            CustomerInvoiceDetailResponseDTO response = invoiceService.getCustomerInvoiceDetail(invoiceId);

            assertThat(response.id()).isEqualTo(1002L);
            assertThat(response.discountAmount()).isEqualTo(BigDecimal.ZERO);
            assertThat(response.voucher()).isNull();
            assertThat(response.pointsEarned()).isEqualTo(0);
            assertThat(response.items()).isEmpty();
        }
    }

    @Test
    void getCustomerInvoiceDetail_otherMemberInvoice_logsSecurityViolationAndThrowsForbidden() {
        Long currentMemberId = 100L;
        Long otherMemberId = 200L;
        Long currentUserId = 42L;
        Long invoiceId = 1001L;

        try (MockedStatic<SecurityUtils> securityUtils = mockStatic(SecurityUtils.class)) {
            securityUtils.when(SecurityUtils::getCurrentUserMemberId).thenReturn(Optional.of(currentMemberId));
            securityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.of(currentUserId));

            Member otherMember = new Member();
            otherMember.setId(otherMemberId);

            Store store = new Store();
            store.setId(1L);
            store.setName("Store ABC");

            Invoice invoice = Invoice.builder()
                .id(invoiceId)
                .invoiceNo("INV-20261005-001")
                .store(store)
                .member(otherMember)
                .status(InvoiceStatus.PAID)
                .grossTotal(BigDecimal.valueOf(500000))
                .discountAmount(BigDecimal.ZERO)
                .total(BigDecimal.valueOf(500000))
                .paidAt(Instant.parse("2026-10-05T08:30:00Z"))
                .build();

            UserAccount actor = new UserAccount();
            actor.setId(currentUserId);

            when(invoiceRepository.findWithRelationshipsById(invoiceId)).thenReturn(Optional.of(invoice));
            when(userAccountRepository.findById(currentUserId)).thenReturn(Optional.of(actor));

            assertThatThrownBy(() -> invoiceService.getCustomerInvoiceDetail(invoiceId))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
                    assertThat(rse.getReason()).isEqualTo(ErrorConstants.FORBIDDEN);
                });

            ArgumentCaptor<AuditLog> auditCaptor = ArgumentCaptor.forClass(AuditLog.class);
            verify(auditLogRepository).saveAndFlush(auditCaptor.capture());
            AuditLog savedAudit = auditCaptor.getValue();
            assertThat(savedAudit.getAction()).isEqualTo("SECURITY_VIOLATION");
            assertThat(savedAudit.getEntityType()).isEqualTo("INVOICE");
            assertThat(savedAudit.getEntityId()).isEqualTo(invoiceId);
            assertThat(savedAudit.getActor()).isEqualTo(actor);
            assertThat(savedAudit.getReason()).isEqualTo("Customer attempted to access another member's invoice");
            assertThat(savedAudit.getCreatedAt()).isNotNull();

            verifyNoInteractions(invoiceItemRepository, voucherRepository, ledgerRepository);
        }
    }

    @Test
    void getCustomerInvoiceDetail_invoiceNotFound_throwsNotFound() {
        Long memberId = 100L;
        Long invoiceId = 9999L;

        try (MockedStatic<SecurityUtils> securityUtils = mockStatic(SecurityUtils.class)) {
            securityUtils.when(SecurityUtils::getCurrentUserMemberId).thenReturn(Optional.of(memberId));
            when(invoiceRepository.findWithRelationshipsById(invoiceId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> invoiceService.getCustomerInvoiceDetail(invoiceId)).isInstanceOf(ResourceNotFoundException.class);

            verifyNoInteractions(auditLogRepository, invoiceItemRepository, voucherRepository, ledgerRepository);
        }
    }

    @Test
    void getCustomerInvoiceDetail_invoiceNotPaid_throwsNotFound() {
        Long memberId = 100L;
        Long invoiceId = 1003L;

        try (MockedStatic<SecurityUtils> securityUtils = mockStatic(SecurityUtils.class)) {
            securityUtils.when(SecurityUtils::getCurrentUserMemberId).thenReturn(Optional.of(memberId));

            Member member = new Member();
            member.setId(memberId);

            Store store = new Store();
            store.setId(1L);
            store.setName("Store ABC");

            Invoice draftInvoice = Invoice.builder()
                .id(invoiceId)
                .store(store)
                .member(member)
                .status(InvoiceStatus.DRAFT)
                .grossTotal(BigDecimal.valueOf(100000))
                .total(BigDecimal.valueOf(100000))
                .build();

            when(invoiceRepository.findWithRelationshipsById(invoiceId)).thenReturn(Optional.of(draftInvoice));

            assertThatThrownBy(() -> invoiceService.getCustomerInvoiceDetail(invoiceId)).isInstanceOf(ResourceNotFoundException.class);

            verifyNoInteractions(auditLogRepository, invoiceItemRepository, voucherRepository, ledgerRepository);
        }
    }

    @Test
    void getCustomerInvoiceDetail_unauthorized_throwsUnauthorized() {
        try (MockedStatic<SecurityUtils> securityUtils = mockStatic(SecurityUtils.class)) {
            securityUtils.when(SecurityUtils::getCurrentUserMemberId).thenReturn(Optional.empty());

            assertThatThrownBy(() -> invoiceService.getCustomerInvoiceDetail(1001L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
                    assertThat(rse.getReason()).isEqualTo(ErrorConstants.UNAUTHORIZED);
                });

            verifyNoInteractions(invoiceRepository, auditLogRepository, invoiceItemRepository, voucherRepository, ledgerRepository);
        }
    }
}
