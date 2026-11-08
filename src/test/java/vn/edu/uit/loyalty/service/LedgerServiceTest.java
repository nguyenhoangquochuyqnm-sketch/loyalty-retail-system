package vn.edu.uit.loyalty.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import vn.edu.uit.loyalty.domain.Ledger;
import vn.edu.uit.loyalty.domain.Wallet;
import vn.edu.uit.loyalty.domain.enumeration.LedgerEntryType;
import vn.edu.uit.loyalty.repository.LedgerAllocationRepository;
import vn.edu.uit.loyalty.repository.LedgerRepository;
import vn.edu.uit.loyalty.repository.WalletRepository;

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
}
