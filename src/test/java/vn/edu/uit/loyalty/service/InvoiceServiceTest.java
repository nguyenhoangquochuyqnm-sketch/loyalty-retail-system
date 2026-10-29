package vn.edu.uit.loyalty.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.Invoice;
import vn.edu.uit.loyalty.domain.InvoiceItem;
import vn.edu.uit.loyalty.domain.Member;
import vn.edu.uit.loyalty.domain.Product;
import vn.edu.uit.loyalty.domain.ProductCategory;
import vn.edu.uit.loyalty.domain.Voucher;
import vn.edu.uit.loyalty.domain.enumeration.DiscountType;
import vn.edu.uit.loyalty.domain.enumeration.InvoiceStatus;
import vn.edu.uit.loyalty.domain.enumeration.VoucherStatus;
import vn.edu.uit.loyalty.repository.InvoiceItemRepository;
import vn.edu.uit.loyalty.repository.InvoiceRepository;
import vn.edu.uit.loyalty.repository.MemberRepository;
import vn.edu.uit.loyalty.repository.ProductRepository;
import vn.edu.uit.loyalty.repository.StoreRepository;
import vn.edu.uit.loyalty.repository.UserAccountRepository;
import vn.edu.uit.loyalty.repository.VoucherRepository;
import vn.edu.uit.loyalty.service.dto.request.InvoiceItemUpdateRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.InvoiceItemUpdateResponseDTO;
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

        // Update quantity to 3 -> grossTotal = 150000 >= minInvoiceAmount 100000 -> 10% discount = 15000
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
            .lockedAt(Instant.now())
            .lockExpiresAt(Instant.now().plusSeconds(600))
            .build();

        when(invoiceRepository.findById(invoiceId)).thenReturn(Optional.of(invoice));
        when(invoiceItemRepository.findAllByInvoiceIdWithProduct(invoiceId)).thenReturn(List.of(item));
        when(voucherRepository.findByInvoiceIdAndStatus(invoiceId, VoucherStatus.PENDING_USE)).thenReturn(Optional.of(voucher));
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Update quantity to 1 -> grossTotal = 50000 < minInvoiceAmount 100000 -> voucher removed!
        InvoiceItemUpdateRequestDTO request = new InvoiceItemUpdateRequestDTO(1);
        InvoiceItemUpdateResponseDTO response = invoiceService.updateInvoiceItem(invoiceId, itemId, request);

        assertThat(response.grossTotal()).isEqualByComparingTo(BigDecimal.valueOf(50000));
        assertThat(response.discountAmount()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(response.total()).isEqualByComparingTo(BigDecimal.valueOf(50000));
        assertThat(response.voucherRemoved()).isTrue();
        assertThat(response.notice()).isEqualTo(InvoiceItemUpdateResponseDTO.VOUCHER_REMOVED_NOTICE);
        assertThat(response.voucher()).isNull();

        // Verify voucher status reset to ACTIVE and invoice unlinked
        ArgumentCaptor<Voucher> voucherCaptor = ArgumentCaptor.forClass(Voucher.class);
        verify(voucherRepository).save(voucherCaptor.capture());
        Voucher savedVoucher = voucherCaptor.getValue();
        assertThat(savedVoucher.getStatus()).isEqualTo(VoucherStatus.ACTIVE);
        assertThat(savedVoucher.getInvoice()).isNull();
        assertThat(savedVoucher.getLockedAt()).isNull();
        assertThat(savedVoucher.getLockExpiresAt()).isNull();
    }

    @Test
    void updateInvoiceItem_fixedDiscountCappedAtGrossTotal() {
        Long invoiceId = 1L;
        Long itemId = 10L;

        Invoice invoice = Invoice.builder().id(invoiceId).status(InvoiceStatus.DRAFT).build();

        InvoiceItem item = InvoiceItem.builder()
            .id(itemId)
            .invoice(invoice)
            .unitPrice(BigDecimal.valueOf(10000))
            .quantity(5)
            .lineTotal(BigDecimal.valueOf(50000))
            .build();

        Voucher voucher = Voucher.builder()
            .id(300L)
            .code(UUID.randomUUID())
            .discountType(DiscountType.FIXED)
            .discountValue(BigDecimal.valueOf(40000))
            .status(VoucherStatus.PENDING_USE)
            .invoice(invoice)
            .build();

        when(invoiceRepository.findById(invoiceId)).thenReturn(Optional.of(invoice));
        when(invoiceItemRepository.findAllByInvoiceIdWithProduct(invoiceId)).thenReturn(List.of(item));
        when(voucherRepository.findByInvoiceIdAndStatus(invoiceId, VoucherStatus.PENDING_USE)).thenReturn(Optional.of(voucher));
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Update quantity to 2 -> grossTotal = 20000. Discount was 40000, capped at 20000. Total = 0.
        InvoiceItemUpdateRequestDTO request = new InvoiceItemUpdateRequestDTO(2);
        InvoiceItemUpdateResponseDTO response = invoiceService.updateInvoiceItem(invoiceId, itemId, request);

        assertThat(response.grossTotal()).isEqualByComparingTo(BigDecimal.valueOf(20000));
        assertThat(response.discountAmount()).isEqualByComparingTo(BigDecimal.valueOf(20000));
        assertThat(response.total()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(response.voucherRemoved()).isFalse();
    }

    @Test
    void updateInvoiceItem_invalidQuantity_throwsBadRequest() {
        InvoiceItemUpdateRequestDTO requestZero = new InvoiceItemUpdateRequestDTO(0);
        assertThatThrownBy(() -> invoiceService.updateInvoiceItem(1L, 10L, requestZero))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.INVALID_QUANTITY);
            });

        InvoiceItemUpdateRequestDTO requestNeg = new InvoiceItemUpdateRequestDTO(-1);
        assertThatThrownBy(() -> invoiceService.updateInvoiceItem(1L, 10L, requestNeg))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.INVALID_QUANTITY);
            });

        verifyNoInteractions(invoiceRepository);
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
            .grossTotal(BigDecimal.valueOf(80000))
            .discountAmount(BigDecimal.ZERO)
            .total(BigDecimal.valueOf(80000))
            .build();

        InvoiceItem item1 = InvoiceItem.builder()
            .id(itemId)
            .invoice(invoice)
            .unitPrice(BigDecimal.valueOf(30000))
            .quantity(1)
            .lineTotal(BigDecimal.valueOf(30000))
            .build();

        InvoiceItem item2 = InvoiceItem.builder()
            .id(20L)
            .invoice(invoice)
            .unitPrice(BigDecimal.valueOf(50000))
            .quantity(1)
            .lineTotal(BigDecimal.valueOf(50000))
            .build();

        when(invoiceRepository.findById(invoiceId)).thenReturn(Optional.of(invoice));
        when(invoiceItemRepository.findAllByInvoiceIdWithProduct(invoiceId)).thenReturn(new ArrayList<>(List.of(item1, item2)));
        when(voucherRepository.findByInvoiceIdAndStatus(invoiceId, VoucherStatus.PENDING_USE)).thenReturn(Optional.empty());
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> invocation.getArgument(0));

        InvoiceItemUpdateResponseDTO response = invoiceService.deleteInvoiceItem(invoiceId, itemId);

        assertThat(response).isNotNull();
        assertThat(response.id()).isEqualTo(invoiceId);
        assertThat(response.grossTotal()).isEqualByComparingTo(BigDecimal.valueOf(50000));
        assertThat(response.discountAmount()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(response.total()).isEqualByComparingTo(BigDecimal.valueOf(50000));
        assertThat(response.voucherRemoved()).isFalse();
        assertThat(response.notice()).isNull();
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
            .grossTotal(BigDecimal.valueOf(120000))
            .discountAmount(BigDecimal.valueOf(12000))
            .total(BigDecimal.valueOf(108000))
            .build();

        InvoiceItem item1 = InvoiceItem.builder()
            .id(itemId)
            .invoice(invoice)
            .unitPrice(BigDecimal.valueOf(60000))
            .quantity(1)
            .lineTotal(BigDecimal.valueOf(60000))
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

        // Delete item1 -> grossTotal becomes 60000 < minInvoiceAmount 100000 -> voucher removed!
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
}
