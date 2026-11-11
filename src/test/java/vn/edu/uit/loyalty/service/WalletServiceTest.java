package vn.edu.uit.loyalty.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.Wallet;
import vn.edu.uit.loyalty.repository.LedgerRepository;
import vn.edu.uit.loyalty.repository.LedgerRepository.WalletBalanceTotalsProjection;
import vn.edu.uit.loyalty.repository.WalletRepository;
import vn.edu.uit.loyalty.security.SecurityUtils;
import vn.edu.uit.loyalty.service.dto.response.WalletBalanceResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ResourceNotFoundException;

@ExtendWith(MockitoExtension.class)
class WalletServiceTest {

    @Mock
    private WalletRepository walletRepository;

    @Mock
    private LedgerRepository ledgerRepository;

    @InjectMocks
    private WalletService walletService;

    private Wallet wallet;

    @BeforeEach
    void setUp() {
        wallet = Wallet.builder().id(100L).balanceCache(5200).updatedAt(Instant.now()).build();
    }

    @Test
    void getCustomerWalletBalance_success_returnsBalances() {
        try (MockedStatic<SecurityUtils> securityUtils = mockStatic(SecurityUtils.class)) {
            securityUtils.when(SecurityUtils::getCurrentUserMemberId).thenReturn(Optional.of(1234L));
            when(walletRepository.findByMemberId(1234L)).thenReturn(Optional.of(wallet));

            WalletBalanceTotalsProjection projection = mock(WalletBalanceTotalsProjection.class);
            when(projection.getTotalEarned()).thenReturn(12000L);
            when(projection.getTotalRedeemed()).thenReturn(6000L);
            when(projection.getTotalExpired()).thenReturn(800L);
            when(ledgerRepository.sumPointsBreakdownByWalletId(100L)).thenReturn(projection);

            WalletBalanceResponseDTO response = walletService.getCustomerWalletBalance();

            assertThat(response.availableBalance()).isEqualTo(5200L);
            assertThat(response.totalEarned()).isEqualTo(12000L);
            assertThat(response.totalRedeemed()).isEqualTo(6000L);
            assertThat(response.totalExpired()).isEqualTo(800L);

            verify(walletRepository).findByMemberId(1234L);
            verify(ledgerRepository).sumPointsBreakdownByWalletId(100L);
        }
    }

    @Test
    void getCustomerWalletBalance_zeroLedger_returnsZeros() {
        try (MockedStatic<SecurityUtils> securityUtils = mockStatic(SecurityUtils.class)) {
            securityUtils.when(SecurityUtils::getCurrentUserMemberId).thenReturn(Optional.of(1234L));
            when(walletRepository.findByMemberId(1234L)).thenReturn(Optional.of(wallet));
            when(ledgerRepository.sumPointsBreakdownByWalletId(100L)).thenReturn(null);

            WalletBalanceResponseDTO response = walletService.getCustomerWalletBalance();

            assertThat(response.availableBalance()).isEqualTo(5200L);
            assertThat(response.totalEarned()).isZero();
            assertThat(response.totalRedeemed()).isZero();
            assertThat(response.totalExpired()).isZero();
        }
    }

    @Test
    void getCustomerWalletBalance_missingMemberIdInJwt_throwsUnauthorized() {
        try (MockedStatic<SecurityUtils> securityUtils = mockStatic(SecurityUtils.class)) {
            securityUtils.when(SecurityUtils::getCurrentUserMemberId).thenReturn(Optional.empty());

            assertThatThrownBy(() -> walletService.getCustomerWalletBalance())
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
                    assertThat(rse.getReason()).isEqualTo(ErrorConstants.UNAUTHORIZED);
                });
        }
    }

    @Test
    void getCustomerWalletBalance_walletNotFound_throwsResourceNotFoundException() {
        try (MockedStatic<SecurityUtils> securityUtils = mockStatic(SecurityUtils.class)) {
            securityUtils.when(SecurityUtils::getCurrentUserMemberId).thenReturn(Optional.of(9999L));
            when(walletRepository.findByMemberId(9999L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> walletService.getCustomerWalletBalance()).isInstanceOf(ResourceNotFoundException.class);
        }
    }
}
