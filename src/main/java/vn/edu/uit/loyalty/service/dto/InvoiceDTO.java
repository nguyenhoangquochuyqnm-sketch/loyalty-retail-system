package vn.edu.uit.loyalty.service.dto;

import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import vn.edu.uit.loyalty.domain.enumeration.InvoiceStatus;

/**
 * A DTO for the {@link vn.edu.uit.loyalty.domain.Invoice} entity.
 */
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

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getInvoiceNo() {
        return invoiceNo;
    }

    public void setInvoiceNo(String invoiceNo) {
        this.invoiceNo = invoiceNo;
    }

    public InvoiceStatus getStatus() {
        return status;
    }

    public void setStatus(InvoiceStatus status) {
        this.status = status;
    }

    public BigDecimal getGrossTotal() {
        return grossTotal;
    }

    public void setGrossTotal(BigDecimal grossTotal) {
        this.grossTotal = grossTotal;
    }

    public BigDecimal getDiscountAmount() {
        return discountAmount;
    }

    public void setDiscountAmount(BigDecimal discountAmount) {
        this.discountAmount = discountAmount;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public BigDecimal getMultiplierSnapshot() {
        return multiplierSnapshot;
    }

    public void setMultiplierSnapshot(BigDecimal multiplierSnapshot) {
        this.multiplierSnapshot = multiplierSnapshot;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getPaidAt() {
        return paidAt;
    }

    public void setPaidAt(Instant paidAt) {
        this.paidAt = paidAt;
    }

    public MemberDTO getMember() {
        return member;
    }

    public void setMember(MemberDTO member) {
        this.member = member;
    }

    public StoreDTO getStore() {
        return store;
    }

    public void setStore(StoreDTO store) {
        this.store = store;
    }

    public UserAccountDTO getCashier() {
        return cashier;
    }

    public void setCashier(UserAccountDTO cashier) {
        this.cashier = cashier;
    }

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
