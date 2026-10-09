package vn.edu.uit.loyalty.service.dto;

import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import lombok.Getter;
import lombok.Setter;
import vn.edu.uit.loyalty.domain.enumeration.InvoiceStatus;

/**
 * A DTO for the {@link vn.edu.uit.loyalty.domain.Invoice} entity.
 */
@Getter
@Setter
@SuppressWarnings("common-java:DuplicatedBlocks")
public class InvoiceDTO implements Serializable {

    private Long id;

    @NotNull
    private String invoiceNo;

    @NotNull
    private InvoiceStatus status;

    @NotNull
    private BigDecimal grossTotal;

    private BigDecimal discountAmount;

    @NotNull
    private BigDecimal total;

    private BigDecimal multiplierSnapshot;

    @NotNull
    private Instant createdAt;

    private Instant paidAt;

    @NotNull
    private MemberDTO member;

    @NotNull
    private StoreDTO store;

    @NotNull
    private UserAccountDTO cashier;

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof InvoiceDTO)) {
            return false;
        }

        InvoiceDTO invoiceDTO = (InvoiceDTO) o;
        if (this.id == null) {
            return false;
        }
        return Objects.equals(this.id, invoiceDTO.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "InvoiceDTO{" +
            "id=" + getId() +
            ", invoiceNo='" + getInvoiceNo() + "'" +
            ", status='" + getStatus() + "'" +
            ", grossTotal=" + getGrossTotal() +
            ", discountAmount=" + getDiscountAmount() +
            ", total=" + getTotal() +
            ", multiplierSnapshot=" + getMultiplierSnapshot() +
            ", createdAt='" + getCreatedAt() + "'" +
            ", paidAt='" + getPaidAt() + "'" +
            ", member=" + getMember() +
            ", store=" + getStore() +
            ", cashier=" + getCashier() +
            "}";
    }
}
