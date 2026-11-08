package vn.edu.uit.loyalty.service.dto.response;

import java.io.Serializable;
import java.time.Instant;
import vn.edu.uit.loyalty.domain.Voucher;
import vn.edu.uit.loyalty.domain.enumeration.VoucherStatus;

public record VoucherResponseDTO(
    Long id,
    String code,
    String rewardName,
    String memberName,
    VoucherStatus status,
    Instant issuedAt,
    Instant expiryDate
) implements Serializable {
    public static VoucherResponseDTO fromEntity(Voucher voucher) {
        String rewardName = voucher.getReward() != null ? voucher.getReward().getName() : null;
        String memberName = null;
        if (voucher.getMember() != null && voucher.getMember().getUser() != null) {
            memberName = voucher.getMember().getUser().getName();
        }
        return new VoucherResponseDTO(
            voucher.getId(),
            voucher.getCode() != null ? voucher.getCode().toString() : null,
            rewardName,
            memberName,
            voucher.getStatus(),
            voucher.getIssuedAt(),
            voucher.getExpiryDate()
        );
    }
}
