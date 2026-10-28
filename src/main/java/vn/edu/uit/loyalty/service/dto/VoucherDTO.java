package vn.edu.uit.loyalty.service.dto;

import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import vn.edu.uit.loyalty.domain.enumeration.DiscountType;
import vn.edu.uit.loyalty.domain.enumeration.VoucherStatus;
import vn.edu.uit.loyalty.service.dto.response.InvoiceResponseDTO;

/**
 * A DTO for the {@link vn.edu.uit.loyalty.domain.Voucher} entity.
 */
@Getter
@Setter
@SuppressWarnings("common-java:DuplicatedBlocks")
public class VoucherDTO implements Serializable {

    private Long id;

    @NotNull
    private UUID code;

    @NotNull
    private DiscountType discountType;

    @NotNull
    private BigDecimal discountValue;

    private BigDecimal minInvoiceAmount;

    @NotNull
    private VoucherStatus status;

    @NotNull
    private Instant issuedAt;

    @NotNull
    private Instant expiryDate;

    private String idempotencyKey;

    private Instant lockedAt;

    private Instant lockExpiresAt;

    private Instant usedAt;

    @NotNull
    private RewardDTO reward;

    @NotNull
    private MemberDTO member;

    private InvoiceResponseDTO invoice;

    private UserAccountDTO cancelledBy;

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof VoucherDTO)) {
            return false;
        }

        VoucherDTO voucherDTO = (VoucherDTO) o;
        if (this.id == null) {
            return false;
        }
        return Objects.equals(this.id, voucherDTO.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "VoucherDTO{" +
                "id=" + getId() +
                ", code='" + getCode() + "'" +
                ", discountType='" + getDiscountType() + "'" +
                ", discountValue=" + getDiscountValue() +
                ", minInvoiceAmount=" + getMinInvoiceAmount() +
                ", status='" + getStatus() + "'" +
                ", issuedAt='" + getIssuedAt() + "'" +
                ", expiryDate='" + getExpiryDate() + "'" +
                ", idempotencyKey='" + getIdempotencyKey() + "'" +
                ", lockedAt='" + getLockedAt() + "'" +
                ", lockExpiresAt='" + getLockExpiresAt() + "'" +
                ", usedAt='" + getUsedAt() + "'" +
                ", reward=" + getReward() +
                ", member=" + getMember() +
                ", invoice=" + getInvoice() +
                ", cancelledBy=" + getCancelledBy() +
                "}";
    }
}
