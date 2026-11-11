package vn.edu.uit.loyalty.service.dto.response;

import java.io.Serializable;

public record WalletBalanceResponseDTO(
    long availableBalance,
    long totalEarned,
    long totalRedeemed,
    long totalExpired
) implements Serializable {}
