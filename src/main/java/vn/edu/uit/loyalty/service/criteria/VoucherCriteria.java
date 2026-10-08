package vn.edu.uit.loyalty.service.criteria;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;
import java.util.Optional;
import org.springdoc.core.annotations.ParameterObject;
import tech.jhipster.service.Criteria;
import tech.jhipster.service.filter.*;
import vn.edu.uit.loyalty.domain.enumeration.DiscountType;
import vn.edu.uit.loyalty.domain.enumeration.VoucherStatus;

/**
 * Criteria class for the {@link vn.edu.uit.loyalty.domain.Voucher} entity. This class is used
 * in {@link vn.edu.uit.loyalty.web.rest.VoucherResource} to receive all the possible filtering options from
 * the Http GET request parameters.
 * For example the following could be a valid request:
 * {@code /vouchers?id.greaterThan=5&attr1.contains=something&attr2.specified=false}
 * As Spring is unable to properly convert the types, unless specific {@link Filter} class are used, we need to use
 * fix type specific filters.
 */
@ParameterObject
@SuppressWarnings("common-java:DuplicatedBlocks")
public class VoucherCriteria implements Serializable, Criteria {

    /**
     * Class for filtering DiscountType
     */
    public static class DiscountTypeFilter extends Filter<DiscountType> {

        public DiscountTypeFilter() {}

        public DiscountTypeFilter(DiscountTypeFilter filter) {
            super(filter);
        }

        @Override
        public DiscountTypeFilter copy() {
            return new DiscountTypeFilter(this);
        }
    }

    /**
     * Class for filtering VoucherStatus
     */
    public static class VoucherStatusFilter extends Filter<VoucherStatus> {

        public VoucherStatusFilter() {}

        public VoucherStatusFilter(VoucherStatusFilter filter) {
            super(filter);
        }

        @Override
        public VoucherStatusFilter copy() {
            return new VoucherStatusFilter(this);
        }
    }

    @Serial
    private static final long serialVersionUID = 1L;

    private LongFilter id;

    private UUIDFilter code;

    private DiscountTypeFilter discountType;

    private BigDecimalFilter discountValue;

    private BigDecimalFilter minInvoiceAmount;

    private VoucherStatusFilter status;

    private InstantFilter issuedAt;

    private InstantFilter expiryDate;

    private StringFilter idempotencyKey;

    private InstantFilter lockedAt;

    private InstantFilter lockExpiresAt;

    private InstantFilter usedAt;

    private LongFilter rewardId;

    private LongFilter memberId;

    private LongFilter invoiceId;

    private LongFilter cancelledById;

    private Boolean distinct;

    public VoucherCriteria() {}

    public VoucherCriteria(VoucherCriteria other) {
        this.id = other.optionalId().map(LongFilter::copy).orElse(null);
        this.code = other.optionalCode().map(UUIDFilter::copy).orElse(null);
        this.discountType = other.optionalDiscountType().map(DiscountTypeFilter::copy).orElse(null);
        this.discountValue = other.optionalDiscountValue().map(BigDecimalFilter::copy).orElse(null);
        this.minInvoiceAmount = other.optionalMinInvoiceAmount().map(BigDecimalFilter::copy).orElse(null);
        this.status = other.optionalStatus().map(VoucherStatusFilter::copy).orElse(null);
        this.issuedAt = other.optionalIssuedAt().map(InstantFilter::copy).orElse(null);
        this.expiryDate = other.optionalExpiryDate().map(InstantFilter::copy).orElse(null);
        this.idempotencyKey = other.optionalIdempotencyKey().map(StringFilter::copy).orElse(null);
        this.lockedAt = other.optionalLockedAt().map(InstantFilter::copy).orElse(null);
        this.lockExpiresAt = other.optionalLockExpiresAt().map(InstantFilter::copy).orElse(null);
        this.usedAt = other.optionalUsedAt().map(InstantFilter::copy).orElse(null);
        this.rewardId = other.optionalRewardId().map(LongFilter::copy).orElse(null);
        this.memberId = other.optionalMemberId().map(LongFilter::copy).orElse(null);
        this.invoiceId = other.optionalInvoiceId().map(LongFilter::copy).orElse(null);
        this.cancelledById = other.optionalCancelledById().map(LongFilter::copy).orElse(null);
        this.distinct = other.distinct;
    }

    @Override
    public VoucherCriteria copy() {
        return new VoucherCriteria(this);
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

    public UUIDFilter getCode() {
        return code;
    }

    public Optional<UUIDFilter> optionalCode() {
        return Optional.ofNullable(code);
    }

    public UUIDFilter code() {
        if (code == null) {
            setCode(new UUIDFilter());
        }
        return code;
    }

    public void setCode(UUIDFilter code) {
        this.code = code;
    }

    public DiscountTypeFilter getDiscountType() {
        return discountType;
    }

    public Optional<DiscountTypeFilter> optionalDiscountType() {
        return Optional.ofNullable(discountType);
    }

    public DiscountTypeFilter discountType() {
        if (discountType == null) {
            setDiscountType(new DiscountTypeFilter());
        }
        return discountType;
    }

    public void setDiscountType(DiscountTypeFilter discountType) {
        this.discountType = discountType;
    }

    public BigDecimalFilter getDiscountValue() {
        return discountValue;
    }

    public Optional<BigDecimalFilter> optionalDiscountValue() {
        return Optional.ofNullable(discountValue);
    }

    public BigDecimalFilter discountValue() {
        if (discountValue == null) {
            setDiscountValue(new BigDecimalFilter());
        }
        return discountValue;
    }

    public void setDiscountValue(BigDecimalFilter discountValue) {
        this.discountValue = discountValue;
    }

    public BigDecimalFilter getMinInvoiceAmount() {
        return minInvoiceAmount;
    }

    public Optional<BigDecimalFilter> optionalMinInvoiceAmount() {
        return Optional.ofNullable(minInvoiceAmount);
    }

    public BigDecimalFilter minInvoiceAmount() {
        if (minInvoiceAmount == null) {
            setMinInvoiceAmount(new BigDecimalFilter());
        }
        return minInvoiceAmount;
    }

    public void setMinInvoiceAmount(BigDecimalFilter minInvoiceAmount) {
        this.minInvoiceAmount = minInvoiceAmount;
    }

    public VoucherStatusFilter getStatus() {
        return status;
    }

    public Optional<VoucherStatusFilter> optionalStatus() {
        return Optional.ofNullable(status);
    }

    public VoucherStatusFilter status() {
        if (status == null) {
            setStatus(new VoucherStatusFilter());
        }
        return status;
    }

    public void setStatus(VoucherStatusFilter status) {
        this.status = status;
    }

    public InstantFilter getIssuedAt() {
        return issuedAt;
    }

    public Optional<InstantFilter> optionalIssuedAt() {
        return Optional.ofNullable(issuedAt);
    }

    public InstantFilter issuedAt() {
        if (issuedAt == null) {
            setIssuedAt(new InstantFilter());
        }
        return issuedAt;
    }

    public void setIssuedAt(InstantFilter issuedAt) {
        this.issuedAt = issuedAt;
    }

    public InstantFilter getExpiryDate() {
        return expiryDate;
    }

    public Optional<InstantFilter> optionalExpiryDate() {
        return Optional.ofNullable(expiryDate);
    }

    public InstantFilter expiryDate() {
        if (expiryDate == null) {
            setExpiryDate(new InstantFilter());
        }
        return expiryDate;
    }

    public void setExpiryDate(InstantFilter expiryDate) {
        this.expiryDate = expiryDate;
    }

    public StringFilter getIdempotencyKey() {
        return idempotencyKey;
    }

    public Optional<StringFilter> optionalIdempotencyKey() {
        return Optional.ofNullable(idempotencyKey);
    }

    public StringFilter idempotencyKey() {
        if (idempotencyKey == null) {
            setIdempotencyKey(new StringFilter());
        }
        return idempotencyKey;
    }

    public void setIdempotencyKey(StringFilter idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
    }

    public InstantFilter getLockedAt() {
        return lockedAt;
    }

    public Optional<InstantFilter> optionalLockedAt() {
        return Optional.ofNullable(lockedAt);
    }

    public InstantFilter lockedAt() {
        if (lockedAt == null) {
            setLockedAt(new InstantFilter());
        }
        return lockedAt;
    }

    public void setLockedAt(InstantFilter lockedAt) {
        this.lockedAt = lockedAt;
    }

    public InstantFilter getLockExpiresAt() {
        return lockExpiresAt;
    }

    public Optional<InstantFilter> optionalLockExpiresAt() {
        return Optional.ofNullable(lockExpiresAt);
    }

    public InstantFilter lockExpiresAt() {
        if (lockExpiresAt == null) {
            setLockExpiresAt(new InstantFilter());
        }
        return lockExpiresAt;
    }

    public void setLockExpiresAt(InstantFilter lockExpiresAt) {
        this.lockExpiresAt = lockExpiresAt;
    }

    public InstantFilter getUsedAt() {
        return usedAt;
    }

    public Optional<InstantFilter> optionalUsedAt() {
        return Optional.ofNullable(usedAt);
    }

    public InstantFilter usedAt() {
        if (usedAt == null) {
            setUsedAt(new InstantFilter());
        }
        return usedAt;
    }

    public void setUsedAt(InstantFilter usedAt) {
        this.usedAt = usedAt;
    }

    public LongFilter getRewardId() {
        return rewardId;
    }

    public Optional<LongFilter> optionalRewardId() {
        return Optional.ofNullable(rewardId);
    }

    public LongFilter rewardId() {
        if (rewardId == null) {
            setRewardId(new LongFilter());
        }
        return rewardId;
    }

    public void setRewardId(LongFilter rewardId) {
        this.rewardId = rewardId;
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

    public LongFilter getInvoiceId() {
        return invoiceId;
    }

    public Optional<LongFilter> optionalInvoiceId() {
        return Optional.ofNullable(invoiceId);
    }

    public LongFilter invoiceId() {
        if (invoiceId == null) {
            setInvoiceId(new LongFilter());
        }
        return invoiceId;
    }

    public void setInvoiceId(LongFilter invoiceId) {
        this.invoiceId = invoiceId;
    }

    public LongFilter getCancelledById() {
        return cancelledById;
    }

    public Optional<LongFilter> optionalCancelledById() {
        return Optional.ofNullable(cancelledById);
    }

    public LongFilter cancelledById() {
        if (cancelledById == null) {
            setCancelledById(new LongFilter());
        }
        return cancelledById;
    }

    public void setCancelledById(LongFilter cancelledById) {
        this.cancelledById = cancelledById;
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
        final VoucherCriteria that = (VoucherCriteria) o;
        return (
            Objects.equals(id, that.id) &&
            Objects.equals(code, that.code) &&
            Objects.equals(discountType, that.discountType) &&
            Objects.equals(discountValue, that.discountValue) &&
            Objects.equals(minInvoiceAmount, that.minInvoiceAmount) &&
            Objects.equals(status, that.status) &&
            Objects.equals(issuedAt, that.issuedAt) &&
            Objects.equals(expiryDate, that.expiryDate) &&
            Objects.equals(idempotencyKey, that.idempotencyKey) &&
            Objects.equals(lockedAt, that.lockedAt) &&
            Objects.equals(lockExpiresAt, that.lockExpiresAt) &&
            Objects.equals(usedAt, that.usedAt) &&
            Objects.equals(rewardId, that.rewardId) &&
            Objects.equals(memberId, that.memberId) &&
            Objects.equals(invoiceId, that.invoiceId) &&
            Objects.equals(cancelledById, that.cancelledById) &&
            Objects.equals(distinct, that.distinct)
        );
    }

    @Override
    public int hashCode() {
        return Objects.hash(
            id,
            code,
            discountType,
            discountValue,
            minInvoiceAmount,
            status,
            issuedAt,
            expiryDate,
            idempotencyKey,
            lockedAt,
            lockExpiresAt,
            usedAt,
            rewardId,
            memberId,
            invoiceId,
            cancelledById,
            distinct
        );
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "VoucherCriteria{" +
            optionalId().map(f -> "id=" + f + ", ").orElse("") +
            optionalCode().map(f -> "code=" + f + ", ").orElse("") +
            optionalDiscountType().map(f -> "discountType=" + f + ", ").orElse("") +
            optionalDiscountValue().map(f -> "discountValue=" + f + ", ").orElse("") +
            optionalMinInvoiceAmount().map(f -> "minInvoiceAmount=" + f + ", ").orElse("") +
            optionalStatus().map(f -> "status=" + f + ", ").orElse("") +
            optionalIssuedAt().map(f -> "issuedAt=" + f + ", ").orElse("") +
            optionalExpiryDate().map(f -> "expiryDate=" + f + ", ").orElse("") +
            optionalIdempotencyKey().map(f -> "idempotencyKey=" + f + ", ").orElse("") +
            optionalLockedAt().map(f -> "lockedAt=" + f + ", ").orElse("") +
            optionalLockExpiresAt().map(f -> "lockExpiresAt=" + f + ", ").orElse("") +
            optionalUsedAt().map(f -> "usedAt=" + f + ", ").orElse("") +
            optionalRewardId().map(f -> "rewardId=" + f + ", ").orElse("") +
            optionalMemberId().map(f -> "memberId=" + f + ", ").orElse("") +
            optionalInvoiceId().map(f -> "invoiceId=" + f + ", ").orElse("") +
            optionalCancelledById().map(f -> "cancelledById=" + f + ", ").orElse("") +
            optionalDistinct().map(f -> "distinct=" + f + ", ").orElse("") +
        "}";
    }
}
