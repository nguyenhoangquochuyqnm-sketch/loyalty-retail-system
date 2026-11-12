package vn.edu.uit.loyalty.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.Invoice;
import vn.edu.uit.loyalty.domain.Ledger;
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

@ExtendWith(MockitoExtension.class)
class LedgerServiceTest {

    @Mock
    private LedgerRepository ledgerRepository;

    @Mock
    private WalletRepository walletRepository;

    @Mock
    private LedgerAllocationRepository ledgerAllocationRepository;

    @InjectMocks
    private LedgerService ledgerService;

    private Wallet testWallet;
    private Ledger testEarnLedger;
    private Instant now;

    @BeforeEach
    void setUp() {
        now = Instant.now();
        testWallet = Wallet.builder().id(1L).balanceCache(500).build();

        testEarnLedger = Ledger.builder()
            .id(100L)
            .wallet(testWallet)
            .entryType(LedgerEntryType.EARN)
            .pointsDelta(100)
            .createdAt(now.minus(365, ChronoUnit.DAYS))
            .expiresAt(now.minus(1, ChronoUnit.DAYS))
            .build();
    }

    @Test
    void expireEarnLot_walletIdNotFound_returnsZero() {
        when(ledgerRepository.findWalletIdById(100L)).thenReturn(Optional.empty());

        int result = ledgerService.expireEarnLot(100L, now);

        assertThat(result).isZero();
        verify(walletRepository, never()).findForUpdateById(any());
    }

    @Test
    void expireEarnLot_earnNotFound_returnsZero() {
        when(ledgerRepository.findWalletIdById(100L)).thenReturn(Optional.of(1L));
        when(walletRepository.findForUpdateById(1L)).thenReturn(Optional.of(testWallet));
        when(ledgerRepository.findById(100L)).thenReturn(Optional.empty());

        int result = ledgerService.expireEarnLot(100L, now);

        assertThat(result).isZero();
        verify(ledgerRepository, never()).save(any());
    }

    @Test
    void expireEarnLot_notEarnType_returnsZero() {
        testEarnLedger.setEntryType(LedgerEntryType.REDEEM);
        when(ledgerRepository.findWalletIdById(100L)).thenReturn(Optional.of(1L));
        when(walletRepository.findForUpdateById(1L)).thenReturn(Optional.of(testWallet));
        when(ledgerRepository.findById(100L)).thenReturn(Optional.of(testEarnLedger));

        int result = ledgerService.expireEarnLot(100L, now);

        assertThat(result).isZero();
        verify(ledgerRepository, never()).save(any());
    }

    @Test
    void expireEarnLot_expiresAtInFuture_returnsZero() {
        testEarnLedger.setExpiresAt(now.plus(1, ChronoUnit.DAYS));
        when(ledgerRepository.findWalletIdById(100L)).thenReturn(Optional.of(1L));
        when(walletRepository.findForUpdateById(1L)).thenReturn(Optional.of(testWallet));
        when(ledgerRepository.findById(100L)).thenReturn(Optional.of(testEarnLedger));

        int result = ledgerService.expireEarnLot(100L, now);

        assertThat(result).isZero();
        verify(ledgerRepository, never()).save(any());
    }

    @Test
    void expireEarnLot_alreadyExpired_returnsZero() {
        when(ledgerRepository.findWalletIdById(100L)).thenReturn(Optional.of(1L));
        when(walletRepository.findForUpdateById(1L)).thenReturn(Optional.of(testWallet));
        when(ledgerRepository.findById(100L)).thenReturn(Optional.of(testEarnLedger));
        when(ledgerRepository.existsByReferenceLedgerIdAndEntryType(100L, LedgerEntryType.EXPIRE)).thenReturn(true);

        int result = ledgerService.expireEarnLot(100L, now);

        assertThat(result).isZero();
        verify(ledgerRepository, never()).save(any());
    }

    @Test
    void expireEarnLot_allPointsAlreadySpent_returnsZero() {
        when(ledgerRepository.findWalletIdById(100L)).thenReturn(Optional.of(1L));
        when(walletRepository.findForUpdateById(1L)).thenReturn(Optional.of(testWallet));
        when(ledgerRepository.findById(100L)).thenReturn(Optional.of(testEarnLedger));
        when(ledgerRepository.existsByReferenceLedgerIdAndEntryType(100L, LedgerEntryType.EXPIRE)).thenReturn(false);
        when(ledgerAllocationRepository.sumAllocatedPointsByEarnLedgerId(100L)).thenReturn(100L);

        int result = ledgerService.expireEarnLot(100L, now);

        assertThat(result).isZero();
        verify(ledgerRepository, never()).save(any());
    }

    @Test
    void expireEarnLot_success_expiresRemainingPointsAndDeductsWallet() {
        when(ledgerRepository.findWalletIdById(100L)).thenReturn(Optional.of(1L));
        when(walletRepository.findForUpdateById(1L)).thenReturn(Optional.of(testWallet));
        when(ledgerRepository.findById(100L)).thenReturn(Optional.of(testEarnLedger));
        when(ledgerRepository.existsByReferenceLedgerIdAndEntryType(100L, LedgerEntryType.EXPIRE)).thenReturn(false);
        when(ledgerAllocationRepository.sumAllocatedPointsByEarnLedgerId(100L)).thenReturn(40L);

        int result = ledgerService.expireEarnLot(100L, now);

        assertThat(result).isEqualTo(60);
        assertThat(testWallet.getBalanceCache()).isEqualTo(440); // 500 - 60

        ArgumentCaptor<Ledger> captor = ArgumentCaptor.forClass(Ledger.class);
        verify(ledgerRepository).save(captor.capture());
        Ledger savedExpire = captor.getValue();
        assertThat(savedExpire.getEntryType()).isEqualTo(LedgerEntryType.EXPIRE);
        assertThat(savedExpire.getPointsDelta()).isEqualTo(-60);
        assertThat(savedExpire.getReferenceLedger()).isEqualTo(testEarnLedger);
        assertThat(savedExpire.getWallet()).isEqualTo(testWallet);
        verify(walletRepository).save(testWallet);
    }

    @Test
    void expireEarnLot_balanceLowerThanExpiring_clampsToZero() {
        testWallet.setBalanceCache(30);
        when(ledgerRepository.findWalletIdById(100L)).thenReturn(Optional.of(1L));
        when(walletRepository.findForUpdateById(1L)).thenReturn(Optional.of(testWallet));
        when(ledgerRepository.findById(100L)).thenReturn(Optional.of(testEarnLedger));
        when(ledgerRepository.existsByReferenceLedgerIdAndEntryType(100L, LedgerEntryType.EXPIRE)).thenReturn(false);
        when(ledgerAllocationRepository.sumAllocatedPointsByEarnLedgerId(100L)).thenReturn(0L);

        int result = ledgerService.expireEarnLot(100L, now);

        assertThat(result).isEqualTo(100);
        assertThat(testWallet.getBalanceCache()).isEqualTo(0);
        verify(walletRepository).save(testWallet);
    }

    @Test
    void expireEarnLot_walletBalanceCacheNull_safeAgainstNpe() {
        testWallet.setBalanceCache(null);
        when(ledgerRepository.findWalletIdById(100L)).thenReturn(Optional.of(1L));
        when(walletRepository.findForUpdateById(1L)).thenReturn(Optional.of(testWallet));
        when(ledgerRepository.findById(100L)).thenReturn(Optional.of(testEarnLedger));
        when(ledgerRepository.existsByReferenceLedgerIdAndEntryType(100L, LedgerEntryType.EXPIRE)).thenReturn(false);
        when(ledgerAllocationRepository.sumAllocatedPointsByEarnLedgerId(100L)).thenReturn(0L);

        int result = ledgerService.expireEarnLot(100L, now);

        assertThat(result).isEqualTo(100);
        verify(walletRepository).save(testWallet);
    }

    @Test
    void getCustomerLedger_success_paginatedWithFilters() {
        try (MockedStatic<SecurityUtils> securityUtils = mockStatic(SecurityUtils.class)) {
            securityUtils.when(SecurityUtils::getCurrentUserMemberId).thenReturn(Optional.of(1234L));
            when(walletRepository.findByMemberId(1234L)).thenReturn(Optional.of(testWallet));

            Invoice invoice = Invoice.builder().id(10L).invoiceNo("INV-20261005-001").build();
            Voucher voucher = Voucher.builder().id(20L).code(UUID.fromString("a3b8f1d2-0000-0000-0000-000000000000")).build();

            Ledger earn = Ledger.builder()
                .id(501L)
                .wallet(testWallet)
                .entryType(LedgerEntryType.EARN)
                .pointsDelta(50)
                .expiresAt(now.plus(365, ChronoUnit.DAYS))
                .invoice(invoice)
                .createdAt(now)
                .build();

            Ledger redeem = Ledger.builder()
                .id(498L)
                .wallet(testWallet)
                .entryType(LedgerEntryType.REDEEM)
                .pointsDelta(-100)
                .voucher(voucher)
                .createdAt(now.minus(1, ChronoUnit.DAYS))
                .build();

            when(ledgerRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(
                new PageImpl<>(List.of(earn, redeem), Pageable.ofSize(20), 2)
            );

            PageResponseDTO<CustomerLedgerEntryResponseDTO> result = ledgerService.getCustomerLedger(
                "EARN",
                LocalDate.of(2026, 10, 1),
                LocalDate.of(2026, 10, 5),
                1,
                20
            );

            assertThat(result.data()).hasSize(2);
            assertThat(result.pagination().page()).isEqualTo(1);
            assertThat(result.pagination().size()).isEqualTo(20);
            assertThat(result.pagination().totalElements()).isEqualTo(2);

            CustomerLedgerEntryResponseDTO earnDto = result.data().get(0);
            assertThat(earnDto.id()).isEqualTo(501L);
            assertThat(earnDto.entryType()).isEqualTo(LedgerEntryType.EARN);
            assertThat(earnDto.pointsDelta()).isEqualTo(50);
            assertThat(earnDto.invoiceNo()).isEqualTo("INV-20261005-001");
            assertThat(earnDto.voucherCode()).isNull();

            CustomerLedgerEntryResponseDTO redeemDto = result.data().get(1);
            assertThat(redeemDto.id()).isEqualTo(498L);
            assertThat(redeemDto.entryType()).isEqualTo(LedgerEntryType.REDEEM);
            assertThat(redeemDto.pointsDelta()).isEqualTo(-100);
            assertThat(redeemDto.voucherCode()).isEqualTo("a3b8f1d2-0000-0000-0000-000000000000");
            assertThat(redeemDto.invoiceNo()).isNull();
        }
    }

    @Test
    void getCustomerLedger_invalidDateRange_throwsBadRequest() {
        try (MockedStatic<SecurityUtils> securityUtils = mockStatic(SecurityUtils.class)) {
            securityUtils.when(SecurityUtils::getCurrentUserMemberId).thenReturn(Optional.of(1234L));

            assertThatThrownBy(() -> ledgerService.getCustomerLedger(null, LocalDate.of(2026, 10, 10), LocalDate.of(2026, 10, 5), 1, 20))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(rse.getReason()).isEqualTo(ErrorConstants.INVALID_DATE_RANGE);
                });
        }
    }

    @Test
    void getCustomerLedger_invalidType_throwsValidationException() {
        try (MockedStatic<SecurityUtils> securityUtils = mockStatic(SecurityUtils.class)) {
            securityUtils.when(SecurityUtils::getCurrentUserMemberId).thenReturn(Optional.of(1234L));

            assertThatThrownBy(() -> ledgerService.getCustomerLedger("INVALID_TYPE", null, null, 1, 20))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(rse.getReason()).isEqualTo(ErrorConstants.VALIDATION_ERROR);
                });
        }
    }

    @Test
    void getCustomerLedger_unauthorized_throws401() {
        try (MockedStatic<SecurityUtils> securityUtils = mockStatic(SecurityUtils.class)) {
            securityUtils.when(SecurityUtils::getCurrentUserMemberId).thenReturn(Optional.empty());

            assertThatThrownBy(() -> ledgerService.getCustomerLedger(null, null, null, 1, 20))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
                    assertThat(rse.getReason()).isEqualTo(ErrorConstants.UNAUTHORIZED);
                });
        }
    }

    @Test
    void getCustomerLedger_walletNotFound_throwsResourceNotFoundException() {
        try (MockedStatic<SecurityUtils> securityUtils = mockStatic(SecurityUtils.class)) {
            securityUtils.when(SecurityUtils::getCurrentUserMemberId).thenReturn(Optional.of(9999L));
            when(walletRepository.findByMemberId(9999L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> ledgerService.getCustomerLedger(null, null, null, 1, 20)).isInstanceOf(
                ResourceNotFoundException.class
            );
        }
    }
}
