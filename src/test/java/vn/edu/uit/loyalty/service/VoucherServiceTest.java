package vn.edu.uit.loyalty.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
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
import vn.edu.uit.loyalty.domain.Member;
import vn.edu.uit.loyalty.domain.Reward;
import vn.edu.uit.loyalty.domain.Store;
import vn.edu.uit.loyalty.domain.SystemConfig;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.Voucher;
import vn.edu.uit.loyalty.domain.enumeration.DiscountType;
import vn.edu.uit.loyalty.domain.enumeration.InvoiceStatus;
import vn.edu.uit.loyalty.domain.enumeration.VoucherStatus;
import vn.edu.uit.loyalty.repository.AuditLogRepository;
import vn.edu.uit.loyalty.repository.InvoiceRepository;
import vn.edu.uit.loyalty.repository.SystemConfigRepository;
import vn.edu.uit.loyalty.repository.UserAccountRepository;
import vn.edu.uit.loyalty.repository.VoucherRepository;
import vn.edu.uit.loyalty.security.SecurityUtils;
import vn.edu.uit.loyalty.service.dto.request.ApplyVoucherRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.CancelVoucherRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.ApplyVoucherResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.CancelVoucherResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.RemoveVoucherResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.VoucherResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ResourceNotFoundException;

@ExtendWith(MockitoExtension.class)
class VoucherServiceTest {

    @Mock
    private VoucherRepository voucherRepository;

    @Mock
    private InvoiceRepository invoiceRepository;

    @Mock
    private SystemConfigRepository systemConfigRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    @Mock
    private UserAccountRepository userAccountRepository;

    @InjectMocks
    private VoucherService voucherService;

    private MockedStatic<SecurityUtils> mockedSecurityUtils;

    private final Long cashierId = 1L;
    private final Long storeId = 2L;
    private final Long memberId = 3L;
    private final Long invoiceId = 100L;

    private UserAccount cashier;
    private Store store;
    private Member member;
    private Invoice invoice;

    @BeforeEach
    void setUp() {
        mockedSecurityUtils = mockStatic(SecurityUtils.class);
        mockedSecurityUtils.when(SecurityUtils::getCurrentUserId).thenReturn(Optional.of(cashierId));
        mockedSecurityUtils.when(SecurityUtils::getCurrentUserStoreId).thenReturn(Optional.of(storeId));

        cashier = new UserAccount();
        cashier.setId(cashierId);

        store = new Store();
        store.setId(storeId);

        member = new Member();
        member.setId(memberId);

        invoice = Invoice.builder()
            .id(invoiceId)
            .status(InvoiceStatus.DRAFT)
            .cashier(cashier)
            .store(store)
            .member(member)
            .grossTotal(BigDecimal.valueOf(500000))
            .discountAmount(BigDecimal.ZERO)
            .total(BigDecimal.valueOf(500000))
            .build();
    }

    @AfterEach
    void tearDown() {
        mockedSecurityUtils.close();
    }

    @Test
    void applyVoucher_fixedDiscount_success() {
        UUID code = UUID.randomUUID();
        Voucher voucher = Voucher.builder()
            .id(10L)
            .code(code)
            .member(member)
            .discountType(DiscountType.FIXED)
            .discountValue(BigDecimal.valueOf(50000))
            .minInvoiceAmount(BigDecimal.valueOf(200000))
            .status(VoucherStatus.ACTIVE)
            .expiryDate(Instant.now().plus(7, ChronoUnit.DAYS))
            .build();

        when(invoiceRepository.findForUpdateById(invoiceId)).thenReturn(Optional.of(invoice));
        when(voucherRepository.findByCode(code)).thenReturn(Optional.of(voucher));
        when(voucherRepository.findByInvoiceIdAndStatus(invoiceId, VoucherStatus.PENDING_USE)).thenReturn(Optional.empty());
        when(systemConfigRepository.findByConfigKeyIgnoreCase("voucher_lock_ttl_minutes")).thenReturn(Optional.empty());
        when(voucherRepository.atomicLockUpdate(eq(10L), eq(invoiceId), eq(memberId), any(Instant.class), any(Instant.class))).thenReturn(
            1
        );

        ApplyVoucherRequestDTO request = new ApplyVoucherRequestDTO(code, false);
        ApplyVoucherResponseDTO response = voucherService.applyVoucher(invoiceId, request);

        assertThat(response).isNotNull();
        assertThat(response.discountAmount()).isEqualByComparingTo(BigDecimal.valueOf(50000));
        assertThat(response.newTotal()).isEqualByComparingTo(BigDecimal.valueOf(450000));
        assertThat(response.replacedVoucherCode()).isNull();
        assertThat(response.lockExpiresAt()).isNotNull();

        verify(invoiceRepository).save(invoice);
        assertThat(invoice.getDiscountAmount()).isEqualByComparingTo(BigDecimal.valueOf(50000));
        assertThat(invoice.getTotal()).isEqualByComparingTo(BigDecimal.valueOf(450000));
        verify(voucherRepository, never()).releaseVoucher(any(), any());
    }

    @Test
    void applyVoucher_percentDiscount_success() {
        UUID code = UUID.randomUUID();
        Voucher voucher = Voucher.builder()
            .id(10L)
            .code(code)
            .member(member)
            .discountType(DiscountType.PERCENT)
            .discountValue(BigDecimal.valueOf(15)) // 15% of 500,000 = 75,000
            .status(VoucherStatus.ACTIVE)
            .expiryDate(Instant.now().plus(7, ChronoUnit.DAYS))
            .build();

        when(invoiceRepository.findForUpdateById(invoiceId)).thenReturn(Optional.of(invoice));
        when(voucherRepository.findByCode(code)).thenReturn(Optional.of(voucher));
        when(voucherRepository.findByInvoiceIdAndStatus(invoiceId, VoucherStatus.PENDING_USE)).thenReturn(Optional.empty());
        when(systemConfigRepository.findByConfigKeyIgnoreCase("voucher_lock_ttl_minutes")).thenReturn(
            Optional.of(new SystemConfig().configValue("20"))
        );
        when(voucherRepository.atomicLockUpdate(eq(10L), eq(invoiceId), eq(memberId), any(Instant.class), any(Instant.class))).thenReturn(
            1
        );

        ApplyVoucherRequestDTO request = new ApplyVoucherRequestDTO(code, false);
        ApplyVoucherResponseDTO response = voucherService.applyVoucher(invoiceId, request);

        assertThat(response).isNotNull();
        assertThat(response.discountAmount()).isEqualByComparingTo(BigDecimal.valueOf(75000));
        assertThat(response.newTotal()).isEqualByComparingTo(BigDecimal.valueOf(425000));
        assertThat(response.replacedVoucherCode()).isNull();
    }

    @Test
    void applyVoucher_idempotent_sameVoucherAlreadyApplied_returns200() {
        UUID code = UUID.randomUUID();
        Instant lockExpiry = Instant.now().plus(10, ChronoUnit.MINUTES);
        Voucher voucher = Voucher.builder()
            .id(10L)
            .code(code)
            .member(member)
            .invoice(invoice)
            .discountType(DiscountType.FIXED)
            .discountValue(BigDecimal.valueOf(50000))
            .status(VoucherStatus.PENDING_USE)
            .lockExpiresAt(lockExpiry)
            .expiryDate(Instant.now().plus(7, ChronoUnit.DAYS))
            .build();

        invoice.setDiscountAmount(BigDecimal.valueOf(50000));
        invoice.setTotal(BigDecimal.valueOf(450000));

        when(invoiceRepository.findForUpdateById(invoiceId)).thenReturn(Optional.of(invoice));
        when(voucherRepository.findByCode(code)).thenReturn(Optional.of(voucher));
        when(voucherRepository.findByInvoiceIdAndStatus(invoiceId, VoucherStatus.PENDING_USE)).thenReturn(Optional.of(voucher));

        ApplyVoucherRequestDTO request = new ApplyVoucherRequestDTO(code, false);
        ApplyVoucherResponseDTO response = voucherService.applyVoucher(invoiceId, request);

        assertThat(response).isNotNull();
        assertThat(response.discountAmount()).isEqualByComparingTo(BigDecimal.valueOf(50000));
        assertThat(response.newTotal()).isEqualByComparingTo(BigDecimal.valueOf(450000));
        assertThat(response.lockExpiresAt()).isEqualTo(lockExpiry);
        assertThat(response.replacedVoucherCode()).isNull();

        verify(voucherRepository, never()).atomicLockUpdate(any(), any(), any(), any(), any());
        verify(invoiceRepository, never()).save(any());
    }

    @Test
    void applyVoucher_replacement_success_releasesOldAndAuditLogs() {
        UUID oldCode = UUID.randomUUID();
        Voucher oldVoucher = Voucher.builder()
            .id(10L)
            .code(oldCode)
            .member(member)
            .invoice(invoice)
            .discountType(DiscountType.FIXED)
            .discountValue(BigDecimal.valueOf(20000))
            .status(VoucherStatus.PENDING_USE)
            .build();

        UUID newCode = UUID.randomUUID();
        Voucher newVoucher = Voucher.builder()
            .id(20L)
            .code(newCode)
            .member(member)
            .discountType(DiscountType.FIXED)
            .discountValue(BigDecimal.valueOf(50000))
            .status(VoucherStatus.ACTIVE)
            .expiryDate(Instant.now().plus(7, ChronoUnit.DAYS))
            .build();

        when(invoiceRepository.findForUpdateById(invoiceId)).thenReturn(Optional.of(invoice));
        when(voucherRepository.findByCode(newCode)).thenReturn(Optional.of(newVoucher));
        when(voucherRepository.findByInvoiceIdAndStatus(invoiceId, VoucherStatus.PENDING_USE)).thenReturn(Optional.of(oldVoucher));
        when(voucherRepository.atomicLockUpdate(eq(20L), eq(invoiceId), eq(memberId), any(Instant.class), any(Instant.class))).thenReturn(
            1
        );

        ApplyVoucherRequestDTO request = new ApplyVoucherRequestDTO(newCode, true);
        ApplyVoucherResponseDTO response = voucherService.applyVoucher(invoiceId, request);

        assertThat(response).isNotNull();
        assertThat(response.discountAmount()).isEqualByComparingTo(BigDecimal.valueOf(50000));
        assertThat(response.newTotal()).isEqualByComparingTo(BigDecimal.valueOf(450000));
        assertThat(response.replacedVoucherCode()).isEqualTo(oldCode.toString());

        verify(voucherRepository).releaseVoucher(10L, invoiceId);

        ArgumentCaptor<AuditLog> auditCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(auditCaptor.capture());
        AuditLog savedLog = auditCaptor.getValue();
        assertThat(savedLog.getAction()).isEqualTo("VOUCHER_REPLACED");
        assertThat(savedLog.getEntityType()).isEqualTo("INVOICE");
        assertThat(savedLog.getEntityId()).isEqualTo(invoiceId);
        assertThat(savedLog.getOldValue()).isEqualTo(oldCode.toString());
        assertThat(savedLog.getNewValue()).isEqualTo(newCode.toString());
        assertThat(savedLog.getActor()).isEqualTo(cashier);
    }

    @Test
    void applyVoucher_differentVoucherAlreadyApplied_replaceFalse_throwsConflict() {
        UUID oldCode = UUID.randomUUID();
        Voucher oldVoucher = Voucher.builder().id(10L).code(oldCode).member(member).status(VoucherStatus.PENDING_USE).build();

        UUID newCode = UUID.randomUUID();
        Voucher newVoucher = Voucher.builder()
            .id(20L)
            .code(newCode)
            .member(member)
            .discountType(DiscountType.FIXED)
            .discountValue(BigDecimal.valueOf(50000))
            .status(VoucherStatus.ACTIVE)
            .expiryDate(Instant.now().plus(7, ChronoUnit.DAYS))
            .build();

        when(invoiceRepository.findForUpdateById(invoiceId)).thenReturn(Optional.of(invoice));
        when(voucherRepository.findByCode(newCode)).thenReturn(Optional.of(newVoucher));
        when(voucherRepository.findByInvoiceIdAndStatus(invoiceId, VoucherStatus.PENDING_USE)).thenReturn(Optional.of(oldVoucher));

        ApplyVoucherRequestDTO request = new ApplyVoucherRequestDTO(newCode, false);

        assertThatThrownBy(() -> voucherService.applyVoucher(invoiceId, request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.VOUCHER_ALREADY_APPLIED);
                assertThat(rse.getBody().getProperties()).containsEntry("currentVoucherCode", oldCode.toString());
            });

        verify(voucherRepository, never()).atomicLockUpdate(any(), any(), any(), any(), any());
    }

    @Test
    void applyVoucher_invoiceNotDraft_throwsConflict() {
        invoice.setStatus(InvoiceStatus.PAID);
        when(invoiceRepository.findForUpdateById(invoiceId)).thenReturn(Optional.of(invoice));

        ApplyVoucherRequestDTO request = new ApplyVoucherRequestDTO(UUID.randomUUID(), false);

        assertThatThrownBy(() -> voucherService.applyVoucher(invoiceId, request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.INVOICE_NOT_DRAFT);
            });
    }

    @Test
    void applyVoucher_voucherNotFound_throwsNotFound() {
        UUID code = UUID.randomUUID();
        when(invoiceRepository.findForUpdateById(invoiceId)).thenReturn(Optional.of(invoice));
        when(voucherRepository.findByCode(code)).thenReturn(Optional.empty());

        ApplyVoucherRequestDTO request = new ApplyVoucherRequestDTO(code, false);

        assertThatThrownBy(() -> voucherService.applyVoucher(invoiceId, request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.VOUCHER_NOT_FOUND);
            });
    }

    @Test
    void applyVoucher_ownerMismatch_throwsForbidden() {
        Member otherMember = new Member();
        otherMember.setId(999L);

        UUID code = UUID.randomUUID();
        Voucher voucher = Voucher.builder().id(10L).code(code).member(otherMember).build();

        when(invoiceRepository.findForUpdateById(invoiceId)).thenReturn(Optional.of(invoice));
        when(voucherRepository.findByCode(code)).thenReturn(Optional.of(voucher));

        ApplyVoucherRequestDTO request = new ApplyVoucherRequestDTO(code, false);

        assertThatThrownBy(() -> voucherService.applyVoucher(invoiceId, request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.VOUCHER_OWNER_MISMATCH);
            });
    }

    @Test
    void applyVoucher_voucherUsed_throwsVoucherUnavailable() {
        UUID code = UUID.randomUUID();
        Voucher voucher = Voucher.builder()
            .id(10L)
            .code(code)
            .member(member)
            .status(VoucherStatus.USED)
            .expiryDate(Instant.now().plus(7, ChronoUnit.DAYS))
            .build();

        when(invoiceRepository.findForUpdateById(invoiceId)).thenReturn(Optional.of(invoice));
        when(voucherRepository.findByCode(code)).thenReturn(Optional.of(voucher));

        ApplyVoucherRequestDTO request = new ApplyVoucherRequestDTO(code, false);

        assertThatThrownBy(() -> voucherService.applyVoucher(invoiceId, request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.VOUCHER_UNAVAILABLE);
                assertThat(rse.getBody().getProperties()).containsEntry("reason", "USED");
            });
    }

    @Test
    void applyVoucher_voucherCancelled_throwsVoucherUnavailable() {
        UUID code = UUID.randomUUID();
        Voucher voucher = Voucher.builder()
            .id(10L)
            .code(code)
            .member(member)
            .status(VoucherStatus.CANCELLED)
            .expiryDate(Instant.now().plus(7, ChronoUnit.DAYS))
            .build();

        when(invoiceRepository.findForUpdateById(invoiceId)).thenReturn(Optional.of(invoice));
        when(voucherRepository.findByCode(code)).thenReturn(Optional.of(voucher));

        ApplyVoucherRequestDTO request = new ApplyVoucherRequestDTO(code, false);

        assertThatThrownBy(() -> voucherService.applyVoucher(invoiceId, request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.VOUCHER_UNAVAILABLE);
                assertThat(rse.getBody().getProperties()).containsEntry("reason", "CANCELLED");
            });
    }

    @Test
    void applyVoucher_voucherExpired_throwsVoucherUnavailable_withExpiredOn() {
        UUID code = UUID.randomUUID();
        Instant pastDate = Instant.now().minus(2, ChronoUnit.DAYS);
        Voucher voucher = Voucher.builder().id(10L).code(code).member(member).status(VoucherStatus.ACTIVE).expiryDate(pastDate).build();

        when(invoiceRepository.findForUpdateById(invoiceId)).thenReturn(Optional.of(invoice));
        when(voucherRepository.findByCode(code)).thenReturn(Optional.of(voucher));

        ApplyVoucherRequestDTO request = new ApplyVoucherRequestDTO(code, false);

        assertThatThrownBy(() -> voucherService.applyVoucher(invoiceId, request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.VOUCHER_UNAVAILABLE);
                assertThat(rse.getBody().getProperties()).containsEntry("reason", "EXPIRED");
                assertThat(rse.getBody().getProperties()).containsKey("expiredOn");
            });
    }

    @Test
    void applyVoucher_voucherInUseOnAnotherInvoice_throwsVoucherUnavailable() {
        Invoice otherInvoice = new Invoice();
        otherInvoice.setId(999L);

        UUID code = UUID.randomUUID();
        Voucher voucher = Voucher.builder()
            .id(10L)
            .code(code)
            .member(member)
            .invoice(otherInvoice)
            .status(VoucherStatus.PENDING_USE)
            .lockExpiresAt(Instant.now().plus(10, ChronoUnit.MINUTES))
            .expiryDate(Instant.now().plus(7, ChronoUnit.DAYS))
            .build();

        when(invoiceRepository.findForUpdateById(invoiceId)).thenReturn(Optional.of(invoice));
        when(voucherRepository.findByCode(code)).thenReturn(Optional.of(voucher));

        ApplyVoucherRequestDTO request = new ApplyVoucherRequestDTO(code, false);

        assertThatThrownBy(() -> voucherService.applyVoucher(invoiceId, request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.VOUCHER_UNAVAILABLE);
                assertThat(rse.getBody().getProperties()).containsEntry("reason", "IN_USE_ON_ANOTHER_INVOICE");
            });
    }

    @Test
    void applyVoucher_belowMinAmount_throwsBadRequest_withShortfall() {
        UUID code = UUID.randomUUID();
        Voucher voucher = Voucher.builder()
            .id(10L)
            .code(code)
            .member(member)
            .discountType(DiscountType.FIXED)
            .discountValue(BigDecimal.valueOf(50000))
            .minInvoiceAmount(BigDecimal.valueOf(600000)) // grossTotal is 500,000 -> shortfall 100,000
            .status(VoucherStatus.ACTIVE)
            .expiryDate(Instant.now().plus(7, ChronoUnit.DAYS))
            .build();

        when(invoiceRepository.findForUpdateById(invoiceId)).thenReturn(Optional.of(invoice));
        when(voucherRepository.findByCode(code)).thenReturn(Optional.of(voucher));
        when(voucherRepository.findByInvoiceIdAndStatus(invoiceId, VoucherStatus.PENDING_USE)).thenReturn(Optional.empty());

        ApplyVoucherRequestDTO request = new ApplyVoucherRequestDTO(code, false);

        assertThatThrownBy(() -> voucherService.applyVoucher(invoiceId, request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.BELOW_MIN_AMOUNT);
                assertThat(rse.getBody().getProperties()).containsEntry("shortfall", BigDecimal.valueOf(100000));
            });
    }

    @Test
    void applyVoucher_atomicLockFails_throwsVoucherUnavailable() {
        UUID code = UUID.randomUUID();
        Voucher voucher = Voucher.builder()
            .id(10L)
            .code(code)
            .member(member)
            .discountType(DiscountType.FIXED)
            .discountValue(BigDecimal.valueOf(50000))
            .status(VoucherStatus.ACTIVE)
            .expiryDate(Instant.now().plus(7, ChronoUnit.DAYS))
            .build();

        when(invoiceRepository.findForUpdateById(invoiceId)).thenReturn(Optional.of(invoice));
        when(voucherRepository.findByCode(code)).thenReturn(Optional.of(voucher));
        when(voucherRepository.findByInvoiceIdAndStatus(invoiceId, VoucherStatus.PENDING_USE)).thenReturn(Optional.empty());
        when(systemConfigRepository.findByConfigKeyIgnoreCase("voucher_lock_ttl_minutes")).thenReturn(Optional.empty());
        when(voucherRepository.atomicLockUpdate(eq(10L), eq(invoiceId), eq(memberId), any(Instant.class), any(Instant.class))).thenReturn(
            0
        );
        when(voucherRepository.findById(10L)).thenReturn(Optional.of(voucher));

        ApplyVoucherRequestDTO request = new ApplyVoucherRequestDTO(code, false);

        assertThatThrownBy(() -> voucherService.applyVoucher(invoiceId, request))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.VOUCHER_UNAVAILABLE);
            });
    }

    @Test
    void applyVoucher_cashierMismatch_throwsAccessDenied() {
        UserAccount otherCashier = new UserAccount();
        otherCashier.setId(999L);
        invoice.setCashier(otherCashier);

        when(invoiceRepository.findForUpdateById(invoiceId)).thenReturn(Optional.of(invoice));

        ApplyVoucherRequestDTO request = new ApplyVoucherRequestDTO(UUID.randomUUID(), false);

        assertThatThrownBy(() -> voucherService.applyVoucher(invoiceId, request)).isInstanceOf(AccessDeniedException.class);
    }

    // ──────────────────────────────────────────────────────────────
    // REMOVE VOUCHER (4.10)
    // ──────────────────────────────────────────────────────────────

    @Test
    void removeVoucher_success() {
        invoice.setGrossTotal(BigDecimal.valueOf(500000));
        invoice.setDiscountAmount(BigDecimal.valueOf(50000));
        invoice.setTotal(BigDecimal.valueOf(450000));

        Voucher voucher = Voucher.builder()
            .id(10L)
            .code(UUID.randomUUID())
            .member(member)
            .invoice(invoice)
            .status(VoucherStatus.PENDING_USE)
            .lockedAt(Instant.now().minus(5, ChronoUnit.MINUTES))
            .lockExpiresAt(Instant.now().plus(10, ChronoUnit.MINUTES))
            .build();

        when(invoiceRepository.findForUpdateById(invoiceId)).thenReturn(Optional.of(invoice));
        when(voucherRepository.findByInvoiceIdAndStatus(invoiceId, VoucherStatus.PENDING_USE)).thenReturn(Optional.of(voucher));
        when(voucherRepository.releaseVoucher(10L, invoiceId)).thenReturn(1);

        RemoveVoucherResponseDTO response = voucherService.removeVoucher(invoiceId);

        assertThat(response).isNotNull();
        assertThat(response.message()).isEqualTo("Voucher released");
        assertThat(response.discountAmount()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(response.newTotal()).isEqualByComparingTo(BigDecimal.valueOf(500000));

        verify(voucherRepository).releaseVoucher(10L, invoiceId);
        assertThat(voucher.getStatus()).isEqualTo(VoucherStatus.ACTIVE);
        assertThat(voucher.getInvoice()).isNull();
        assertThat(voucher.getLockedAt()).isNull();
        assertThat(voucher.getLockExpiresAt()).isNull();

        assertThat(invoice.getDiscountAmount()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(invoice.getTotal()).isEqualByComparingTo(BigDecimal.valueOf(500000));
        verify(invoiceRepository).save(invoice);
    }

    @Test
    void removeVoucher_noVoucherApplied_throwsNotFound() {
        when(invoiceRepository.findForUpdateById(invoiceId)).thenReturn(Optional.of(invoice));
        when(voucherRepository.findByInvoiceIdAndStatus(invoiceId, VoucherStatus.PENDING_USE)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> voucherService.removeVoucher(invoiceId))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.NO_VOUCHER_APPLIED);
            });

        verify(voucherRepository, never()).releaseVoucher(any(), any());
    }

    @Test
    void removeVoucher_invoiceNotFound_throwsNotFound() {
        when(invoiceRepository.findForUpdateById(invoiceId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> voucherService.removeVoucher(invoiceId)).isInstanceOf(ResourceNotFoundException.class);

        verify(voucherRepository, never()).findByInvoiceIdAndStatus(any(), any());
    }

    @Test
    void removeVoucher_invoiceNotDraft_throwsConflict() {
        invoice.setStatus(InvoiceStatus.PAID);
        when(invoiceRepository.findForUpdateById(invoiceId)).thenReturn(Optional.of(invoice));

        assertThatThrownBy(() -> voucherService.removeVoucher(invoiceId))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.INVOICE_NOT_DRAFT);
            });

        verify(voucherRepository, never()).findByInvoiceIdAndStatus(any(), any());
    }

    @Test
    void removeVoucher_cashierMismatch_throwsAccessDenied() {
        UserAccount otherCashier = new UserAccount();
        otherCashier.setId(999L);
        invoice.setCashier(otherCashier);

        when(invoiceRepository.findForUpdateById(invoiceId)).thenReturn(Optional.of(invoice));

        assertThatThrownBy(() -> voucherService.removeVoucher(invoiceId)).isInstanceOf(AccessDeniedException.class);

        verify(voucherRepository, never()).findByInvoiceIdAndStatus(any(), any());
    }

    @Test
    void removeVoucher_storeMismatch_throwsAccessDenied() {
        Store otherStore = new Store();
        otherStore.setId(999L);
        invoice.setStore(otherStore);

        when(invoiceRepository.findForUpdateById(invoiceId)).thenReturn(Optional.of(invoice));

        assertThatThrownBy(() -> voucherService.removeVoucher(invoiceId)).isInstanceOf(AccessDeniedException.class);

        verify(voucherRepository, never()).findByInvoiceIdAndStatus(any(), any());
    }

    @Test
    void getVouchers_success_returnsPagedVouchers() {
        UUID code = UUID.randomUUID();
        Instant issuedAt = Instant.parse("2026-09-20T10:00:00Z");
        Instant expiryDate = Instant.parse("2026-12-20T23:59:59Z");

        Reward reward = Reward.builder().id(10L).name("50K Discount Voucher").build();
        UserAccount memberUser = UserAccount.builder().id(11L).name("Nguyen Van A").build();
        Member memberObj = Member.builder().id(3L).user(memberUser).build();

        Voucher testVoucher = Voucher.builder()
            .id(55L)
            .code(code)
            .reward(reward)
            .member(memberObj)
            .status(VoucherStatus.ACTIVE)
            .issuedAt(issuedAt)
            .expiryDate(expiryDate)
            .build();

        Page<Voucher> pagedResult = new PageImpl<>(List.of(testVoucher), PageRequest.of(0, 20), 1);
        when(voucherRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(pagedResult);

        PageResponseDTO<VoucherResponseDTO> response = voucherService.getVouchers(null, null, null, null, 1, 20);

        assertThat(response).isNotNull();
        assertThat(response.data()).hasSize(1);
        VoucherResponseDTO dto = response.data().get(0);
        assertThat(dto.id()).isEqualTo(55L);
        assertThat(dto.code()).isEqualTo(code.toString());
        assertThat(dto.rewardName()).isEqualTo("50K Discount Voucher");
        assertThat(dto.memberName()).isEqualTo("Nguyen Van A");
        assertThat(dto.status()).isEqualTo(VoucherStatus.ACTIVE);
        assertThat(dto.issuedAt()).isEqualTo(issuedAt);
        assertThat(dto.expiryDate()).isEqualTo(expiryDate);

        assertThat(response.pagination().page()).isEqualTo(1);
        assertThat(response.pagination().size()).isEqualTo(20);
        assertThat(response.pagination().totalElements()).isEqualTo(1);
        assertThat(response.pagination().totalPages()).isEqualTo(1);
    }

    @Test
    void getVouchers_filterByAllParameters_success() {
        Page<Voucher> emptyPage = new PageImpl<>(List.of(), PageRequest.of(0, 20), 0);
        when(voucherRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(emptyPage);

        UUID code = UUID.randomUUID();
        PageResponseDTO<VoucherResponseDTO> response = voucherService.getVouchers(10L, 3L, code.toString(), "ACTIVE", 1, 20);

        assertThat(response).isNotNull();
        assertThat(response.data()).isEmpty();

        verify(voucherRepository).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    void getVouchers_partialCodeFilter_success() {
        Page<Voucher> emptyPage = new PageImpl<>(List.of(), PageRequest.of(0, 20), 0);
        when(voucherRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(emptyPage);

        PageResponseDTO<VoucherResponseDTO> response = voucherService.getVouchers(null, null, "a3b8f1d2", null, 1, 20);

        assertThat(response).isNotNull();
        verify(voucherRepository).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    void getVouchers_invalidStatus_throwsBadRequest() {
        assertThatThrownBy(() -> voucherService.getVouchers(null, null, null, "INVALID_STATUS", 1, 20))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.VALIDATION_ERROR);
            });

        verify(voucherRepository, never()).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    void getVouchers_clampsPageAndSize() {
        Page<Voucher> emptyPage = new PageImpl<>(List.of(), PageRequest.of(0, 100), 0);
        when(voucherRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(emptyPage);

        PageResponseDTO<VoucherResponseDTO> response = voucherService.getVouchers(null, null, null, null, -5, 200);

        assertThat(response).isNotNull();
        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(voucherRepository).findAll(any(Specification.class), pageableCaptor.capture());
        Pageable captured = pageableCaptor.getValue();
        assertThat(captured.getPageNumber()).isEqualTo(0);
        assertThat(captured.getPageSize()).isEqualTo(100);
    }

    @Test
    void cancelVoucher_success_cancelsAndInsertsAuditLog() {
        Instant expiryDate = Instant.now().plus(30, ChronoUnit.DAYS);
        Voucher voucher = Voucher.builder().id(55L).status(VoucherStatus.ACTIVE).expiryDate(expiryDate).build();

        when(voucherRepository.findById(55L)).thenReturn(Optional.of(voucher));
        when(userAccountRepository.findById(cashierId)).thenReturn(Optional.of(cashier));
        when(voucherRepository.saveAndFlush(any(Voucher.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CancelVoucherResponseDTO response = voucherService.cancelVoucher(55L, new CancelVoucherRequestDTO("Issued by mistake"));

        assertThat(response).isNotNull();
        assertThat(response.id()).isEqualTo(55L);
        assertThat(response.status()).isEqualTo(VoucherStatus.CANCELLED);

        assertThat(voucher.getStatus()).isEqualTo(VoucherStatus.CANCELLED);
        assertThat(voucher.getCancelledBy()).isEqualTo(cashier);

        ArgumentCaptor<AuditLog> auditCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(auditCaptor.capture());
        AuditLog savedLog = auditCaptor.getValue();
        assertThat(savedLog.getAction()).isEqualTo("VOUCHER_CANCELLED");
        assertThat(savedLog.getEntityType()).isEqualTo("VOUCHER");
        assertThat(savedLog.getEntityId()).isEqualTo(55L);
        assertThat(savedLog.getOldValue()).isEqualTo("ACTIVE");
        assertThat(savedLog.getNewValue()).isEqualTo("CANCELLED");
        assertThat(savedLog.getReason()).isEqualTo("Issued by mistake");
        assertThat(savedLog.getActor()).isEqualTo(cashier);
        assertThat(savedLog.getCreatedAt()).isNotNull();
    }

    @Test
    void cancelVoucher_notFound_throwsResourceNotFoundException() {
        when(voucherRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> voucherService.cancelVoucher(999L, new CancelVoucherRequestDTO("Mistake"))).isInstanceOf(
            ResourceNotFoundException.class
        );

        verify(voucherRepository, never()).saveAndFlush(any());
        verifyNoInteractions(auditLogRepository);
    }

    @Test
    void cancelVoucher_statusUsed_throwsConflict() {
        Voucher voucher = Voucher.builder().id(55L).status(VoucherStatus.USED).expiryDate(Instant.now().plus(30, ChronoUnit.DAYS)).build();

        when(voucherRepository.findById(55L)).thenReturn(Optional.of(voucher));

        assertThatThrownBy(() -> voucherService.cancelVoucher(55L, new CancelVoucherRequestDTO("Mistake")))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.VOUCHER_NOT_CANCELLABLE);
            });

        verify(voucherRepository, never()).saveAndFlush(any());
        verifyNoInteractions(auditLogRepository);
    }

    @Test
    void cancelVoucher_statusPendingUse_throwsConflict() {
        Voucher voucher = Voucher.builder()
            .id(55L)
            .status(VoucherStatus.PENDING_USE)
            .expiryDate(Instant.now().plus(30, ChronoUnit.DAYS))
            .build();

        when(voucherRepository.findById(55L)).thenReturn(Optional.of(voucher));

        assertThatThrownBy(() -> voucherService.cancelVoucher(55L, new CancelVoucherRequestDTO("Mistake")))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.VOUCHER_NOT_CANCELLABLE);
            });

        verify(voucherRepository, never()).saveAndFlush(any());
        verifyNoInteractions(auditLogRepository);
    }

    @Test
    void cancelVoucher_statusExpired_throwsConflict() {
        Voucher voucher = Voucher.builder()
            .id(55L)
            .status(VoucherStatus.EXPIRED)
            .expiryDate(Instant.now().minus(5, ChronoUnit.DAYS))
            .build();

        when(voucherRepository.findById(55L)).thenReturn(Optional.of(voucher));

        assertThatThrownBy(() -> voucherService.cancelVoucher(55L, new CancelVoucherRequestDTO("Mistake")))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.VOUCHER_NOT_CANCELLABLE);
            });

        verify(voucherRepository, never()).saveAndFlush(any());
        verifyNoInteractions(auditLogRepository);
    }

    @Test
    void cancelVoucher_statusCancelled_throwsConflict() {
        Voucher voucher = Voucher.builder()
            .id(55L)
            .status(VoucherStatus.CANCELLED)
            .expiryDate(Instant.now().plus(30, ChronoUnit.DAYS))
            .build();

        when(voucherRepository.findById(55L)).thenReturn(Optional.of(voucher));

        assertThatThrownBy(() -> voucherService.cancelVoucher(55L, new CancelVoucherRequestDTO("Mistake")))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.VOUCHER_NOT_CANCELLABLE);
            });

        verify(voucherRepository, never()).saveAndFlush(any());
        verifyNoInteractions(auditLogRepository);
    }

    @Test
    void cancelVoucher_statusActiveButExpiredByDate_throwsConflict() {
        Voucher voucher = Voucher.builder()
            .id(55L)
            .status(VoucherStatus.ACTIVE)
            .expiryDate(Instant.now().minus(1, ChronoUnit.DAYS))
            .build();

        when(voucherRepository.findById(55L)).thenReturn(Optional.of(voucher));

        assertThatThrownBy(() -> voucherService.cancelVoucher(55L, new CancelVoucherRequestDTO("Mistake")))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(rse.getReason()).isEqualTo(ErrorConstants.VOUCHER_NOT_CANCELLABLE);
            });

        verify(voucherRepository, never()).saveAndFlush(any());
        verifyNoInteractions(auditLogRepository);
    }
}
