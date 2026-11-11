package vn.edu.uit.loyalty.service.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import vn.edu.uit.loyalty.domain.Voucher;
import vn.edu.uit.loyalty.domain.enumeration.DiscountType;
import vn.edu.uit.loyalty.domain.enumeration.VoucherStatus;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record CustomerVoucherResponseDTO(
    Long id,
    String code,
    String rewardName,
    DiscountType discountType,
    BigDecimal discountValue,
    BigDecimal minInvoiceAmount,
    VoucherStatus status,
    Instant issuedAt,
    Instant expiryDate,
    Instant usedAt,
    String invoiceNo
) implements Serializable {
    public static CustomerVoucherResponseDTO fromEntity(Voucher voucher, Instant now) {
        VoucherStatus effectiveStatus = computeEffectiveStatus(voucher, now);
        Instant usedAt = effectiveStatus == VoucherStatus.USED ? voucher.getUsedAt() : null;
        String invoiceNo =
            effectiveStatus == VoucherStatus.USED && voucher.getInvoice() != null ? voucher.getInvoice().getInvoiceNo() : null;

        return new CustomerVoucherResponseDTO(
            voucher.getId(),
            voucher.getCode().toString(),
            voucher.getReward().getName(),
            voucher.getDiscountType(),
            voucher.getDiscountValue(),
            voucher.getMinInvoiceAmount(),
            effectiveStatus,
            voucher.getIssuedAt(),
            voucher.getExpiryDate(),
            usedAt,
            invoiceNo
        );
    }

    public static VoucherStatus computeEffectiveStatus(Voucher voucher, Instant now) {
        VoucherStatus status = voucher.getStatus();
        if (status == VoucherStatus.USED || status == VoucherStatus.CANCELLED) {
            return status;
        }
        if (status == VoucherStatus.EXPIRED || !voucher.getExpiryDate().isAfter(now)) {
            return VoucherStatus.EXPIRED;
        }
        if (status == VoucherStatus.PENDING_USE) {
            Instant lockExpiresAt = voucher.getLockExpiresAt();
            if (lockExpiresAt != null && !lockExpiresAt.isAfter(now)) {
                return VoucherStatus.ACTIVE;
            }
            return VoucherStatus.PENDING_USE;
        }
        return VoucherStatus.ACTIVE;
    }
}
