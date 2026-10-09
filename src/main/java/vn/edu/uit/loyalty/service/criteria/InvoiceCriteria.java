package vn.edu.uit.loyalty.service.criteria;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;
import java.util.Optional;
import org.springdoc.core.annotations.ParameterObject;
import tech.jhipster.service.Criteria;
import tech.jhipster.service.filter.*;
import vn.edu.uit.loyalty.domain.enumeration.InvoiceStatus;

/**
 * Criteria class for the {@link vn.edu.uit.loyalty.domain.Invoice} entity. This class is used
 * in {@link vn.edu.uit.loyalty.web.rest.InvoiceResource} to receive all the possible filtering options from
 * the Http GET request parameters.
 * For example the following could be a valid request:
 * {@code /invoices?id.greaterThan=5&attr1.contains=something&attr2.specified=false}
 * As Spring is unable to properly convert the types, unless specific {@link Filter} class are used, we need to use
 * fix type specific filters.
 */
@ParameterObject
@SuppressWarnings("common-java:DuplicatedBlocks")
public class InvoiceCriteria implements Serializable, Criteria {

    /**
     * Class for filtering InvoiceStatus
     */
    public static class InvoiceStatusFilter extends Filter<InvoiceStatus> {

        public InvoiceStatusFilter() {}

        public InvoiceStatusFilter(InvoiceStatusFilter filter) {
            super(filter);
        }

        @Override
        public InvoiceStatusFilter copy() {
            return new InvoiceStatusFilter(this);
        }
    }

    @Serial
    private static final long serialVersionUID = 1L;

    private LongFilter id;

    private StringFilter invoiceNo;

    private InvoiceStatusFilter status;

    private BigDecimalFilter grossTotal;

    private BigDecimalFilter discountAmount;

    private BigDecimalFilter total;

    private BigDecimalFilter multiplierSnapshot;

    private InstantFilter createdAt;

    private InstantFilter paidAt;

    private LongFilter memberId;

    private LongFilter storeId;

    private LongFilter cashierId;

    private Boolean distinct;

    public InvoiceCriteria() {}

    public InvoiceCriteria(InvoiceCriteria other) {
        this.id = other.optionalId().map(LongFilter::copy).orElse(null);
        this.invoiceNo = other.optionalInvoiceNo().map(StringFilter::copy).orElse(null);
        this.status = other.optionalStatus().map(InvoiceStatusFilter::copy).orElse(null);
        this.grossTotal = other.optionalGrossTotal().map(BigDecimalFilter::copy).orElse(null);
        this.discountAmount = other.optionalDiscountAmount().map(BigDecimalFilter::copy).orElse(null);
        this.total = other.optionalTotal().map(BigDecimalFilter::copy).orElse(null);
        this.multiplierSnapshot = other.optionalMultiplierSnapshot().map(BigDecimalFilter::copy).orElse(null);
        this.createdAt = other.optionalCreatedAt().map(InstantFilter::copy).orElse(null);
        this.paidAt = other.optionalPaidAt().map(InstantFilter::copy).orElse(null);
        this.memberId = other.optionalMemberId().map(LongFilter::copy).orElse(null);
        this.storeId = other.optionalStoreId().map(LongFilter::copy).orElse(null);
        this.cashierId = other.optionalCashierId().map(LongFilter::copy).orElse(null);
        this.distinct = other.distinct;
    }

    @Override
    public InvoiceCriteria copy() {
        return new InvoiceCriteria(this);
    }

    public LongFilter getId() {
        return id;
    }

    public Optional<LongFilter> optionalId() {
        return Optional.ofNullable(id);
    }

    public LongFilter id() {
        if (id == null) {
            setId(new LongFilter());
        }
        return id;
    }

    public void setId(LongFilter id) {
        this.id = id;
    }

    public StringFilter getInvoiceNo() {
        return invoiceNo;
    }

    public Optional<StringFilter> optionalInvoiceNo() {
        return Optional.ofNullable(invoiceNo);
    }

    public StringFilter invoiceNo() {
        if (invoiceNo == null) {
            setInvoiceNo(new StringFilter());
        }
        return invoiceNo;
    }

    public void setInvoiceNo(StringFilter invoiceNo) {
        this.invoiceNo = invoiceNo;
    }

    public InvoiceStatusFilter getStatus() {
        return status;
    }

    public Optional<InvoiceStatusFilter> optionalStatus() {
        return Optional.ofNullable(status);
    }

    public InvoiceStatusFilter status() {
        if (status == null) {
            setStatus(new InvoiceStatusFilter());
        }
        return status;
    }

    public void setStatus(InvoiceStatusFilter status) {
        this.status = status;
    }

    public BigDecimalFilter getGrossTotal() {
        return grossTotal;
    }

    public Optional<BigDecimalFilter> optionalGrossTotal() {
        return Optional.ofNullable(grossTotal);
    }

    public BigDecimalFilter grossTotal() {
        if (grossTotal == null) {
            setGrossTotal(new BigDecimalFilter());
        }
        return grossTotal;
    }

    public void setGrossTotal(BigDecimalFilter grossTotal) {
        this.grossTotal = grossTotal;
    }

    public BigDecimalFilter getDiscountAmount() {
        return discountAmount;
    }

    public Optional<BigDecimalFilter> optionalDiscountAmount() {
        return Optional.ofNullable(discountAmount);
    }

    public BigDecimalFilter discountAmount() {
        if (discountAmount == null) {
            setDiscountAmount(new BigDecimalFilter());
        }
        return discountAmount;
    }

    public void setDiscountAmount(BigDecimalFilter discountAmount) {
        this.discountAmount = discountAmount;
    }

    public BigDecimalFilter getTotal() {
        return total;
    }

    public Optional<BigDecimalFilter> optionalTotal() {
        return Optional.ofNullable(total);
    }

    public BigDecimalFilter total() {
        if (total == null) {
            setTotal(new BigDecimalFilter());
        }
        return total;
    }

    public void setTotal(BigDecimalFilter total) {
        this.total = total;
    }

    public BigDecimalFilter getMultiplierSnapshot() {
        return multiplierSnapshot;
    }

    public Optional<BigDecimalFilter> optionalMultiplierSnapshot() {
        return Optional.ofNullable(multiplierSnapshot);
    }

    public BigDecimalFilter multiplierSnapshot() {
        if (multiplierSnapshot == null) {
            setMultiplierSnapshot(new BigDecimalFilter());
        }
        return multiplierSnapshot;
    }

    public void setMultiplierSnapshot(BigDecimalFilter multiplierSnapshot) {
        this.multiplierSnapshot = multiplierSnapshot;
    }

    public InstantFilter getCreatedAt() {
        return createdAt;
    }

    public Optional<InstantFilter> optionalCreatedAt() {
        return Optional.ofNullable(createdAt);
    }

    public InstantFilter createdAt() {
        if (createdAt == null) {
            setCreatedAt(new InstantFilter());
        }
        return createdAt;
    }

    public void setCreatedAt(InstantFilter createdAt) {
        this.createdAt = createdAt;
    }

    public InstantFilter getPaidAt() {
        return paidAt;
    }

    public Optional<InstantFilter> optionalPaidAt() {
        return Optional.ofNullable(paidAt);
    }

    public InstantFilter paidAt() {
        if (paidAt == null) {
            setPaidAt(new InstantFilter());
        }
        return paidAt;
    }

    public void setPaidAt(InstantFilter paidAt) {
        this.paidAt = paidAt;
    }

    public LongFilter getMemberId() {
        return memberId;
    }

    public Optional<LongFilter> optionalMemberId() {
        return Optional.ofNullable(memberId);
    }

    public LongFilter memberId() {
        if (memberId == null) {
            setMemberId(new LongFilter());
        }
        return memberId;
    }

    public void setMemberId(LongFilter memberId) {
        this.memberId = memberId;
    }

    public LongFilter getStoreId() {
        return storeId;
    }

    public Optional<LongFilter> optionalStoreId() {
        return Optional.ofNullable(storeId);
    }

    public LongFilter storeId() {
        if (storeId == null) {
            setStoreId(new LongFilter());
        }
        return storeId;
    }

    public void setStoreId(LongFilter storeId) {
        this.storeId = storeId;
    }

    public LongFilter getCashierId() {
        return cashierId;
    }

    public Optional<LongFilter> optionalCashierId() {
        return Optional.ofNullable(cashierId);
    }

    public LongFilter cashierId() {
        if (cashierId == null) {
            setCashierId(new LongFilter());
        }
        return cashierId;
    }

    public void setCashierId(LongFilter cashierId) {
        this.cashierId = cashierId;
    }

    public Boolean getDistinct() {
        return distinct;
    }

    public Optional<Boolean> optionalDistinct() {
        return Optional.ofNullable(distinct);
    }

    public Boolean distinct() {
        if (distinct == null) {
            setDistinct(true);
        }
        return distinct;
    }

    public void setDistinct(Boolean distinct) {
        this.distinct = distinct;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        final InvoiceCriteria that = (InvoiceCriteria) o;
        return (
            Objects.equals(id, that.id) &&
            Objects.equals(invoiceNo, that.invoiceNo) &&
            Objects.equals(status, that.status) &&
            Objects.equals(grossTotal, that.grossTotal) &&
            Objects.equals(discountAmount, that.discountAmount) &&
            Objects.equals(total, that.total) &&
            Objects.equals(multiplierSnapshot, that.multiplierSnapshot) &&
            Objects.equals(createdAt, that.createdAt) &&
            Objects.equals(paidAt, that.paidAt) &&
            Objects.equals(memberId, that.memberId) &&
            Objects.equals(storeId, that.storeId) &&
            Objects.equals(cashierId, that.cashierId) &&
            Objects.equals(distinct, that.distinct)
        );
    }

    @Override
    public int hashCode() {
        return Objects.hash(
            id,
            invoiceNo,
            status,
            grossTotal,
            discountAmount,
            total,
            multiplierSnapshot,
            createdAt,
            paidAt,
            memberId,
            storeId,
            cashierId,
            distinct
        );
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "InvoiceCriteria{" +
            optionalId().map(f -> "id=" + f + ", ").orElse("") +
            optionalInvoiceNo().map(f -> "invoiceNo=" + f + ", ").orElse("") +
            optionalStatus().map(f -> "status=" + f + ", ").orElse("") +
            optionalGrossTotal().map(f -> "grossTotal=" + f + ", ").orElse("") +
            optionalDiscountAmount().map(f -> "discountAmount=" + f + ", ").orElse("") +
            optionalTotal().map(f -> "total=" + f + ", ").orElse("") +
            optionalMultiplierSnapshot().map(f -> "multiplierSnapshot=" + f + ", ").orElse("") +
            optionalCreatedAt().map(f -> "createdAt=" + f + ", ").orElse("") +
            optionalPaidAt().map(f -> "paidAt=" + f + ", ").orElse("") +
            optionalMemberId().map(f -> "memberId=" + f + ", ").orElse("") +
            optionalStoreId().map(f -> "storeId=" + f + ", ").orElse("") +
            optionalCashierId().map(f -> "cashierId=" + f + ", ").orElse("") +
            optionalDistinct().map(f -> "distinct=" + f + ", ").orElse("") +
        "}";
    }
}
