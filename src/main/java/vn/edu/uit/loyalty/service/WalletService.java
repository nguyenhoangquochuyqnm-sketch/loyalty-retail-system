package vn.edu.uit.loyalty.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.Wallet;
import vn.edu.uit.loyalty.repository.LedgerRepository;
import vn.edu.uit.loyalty.repository.LedgerRepository.WalletBalanceTotalsProjection;
import vn.edu.uit.loyalty.repository.WalletRepository;
import vn.edu.uit.loyalty.security.SecurityUtils;
import vn.edu.uit.loyalty.service.dto.response.WalletBalanceResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ResourceNotFoundException;

@Service
@Transactional
public class WalletService {

    private static final Logger LOG = LoggerFactory.getLogger(WalletService.class);

    @Autowired
    private WalletRepository walletRepository;

    @Autowired
    private LedgerRepository ledgerRepository;

    @Transactional(readOnly = true)
    public WalletBalanceResponseDTO getCustomerWalletBalance() {
        LOG.debug("Request to get logged-in Customer wallet balance");

        Long memberId = SecurityUtils.getCurrentUserMemberId().orElseThrow(() ->
            new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorConstants.UNAUTHORIZED)
        );

        Wallet wallet = walletRepository
            .findByMemberId(memberId)
            .orElseThrow(() -> new ResourceNotFoundException("Wallet for member", memberId));

        WalletBalanceTotalsProjection totals = ledgerRepository.sumPointsBreakdownByWalletId(wallet.getId());

        long totalEarned = totals != null && totals.getTotalEarned() != null ? totals.getTotalEarned() : 0L;
        long totalRedeemed = totals != null && totals.getTotalRedeemed() != null ? totals.getTotalRedeemed() : 0L;
        long totalExpired = totals != null && totals.getTotalExpired() != null ? totals.getTotalExpired() : 0L;

        return new WalletBalanceResponseDTO(wallet.getBalanceCache(), totalEarned, totalRedeemed, totalExpired);
    }
}
