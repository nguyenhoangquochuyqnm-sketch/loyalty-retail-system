package vn.edu.uit.loyalty.service.criteria;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;
import java.util.Optional;
import org.springdoc.core.annotations.ParameterObject;
import tech.jhipster.service.Criteria;
import tech.jhipster.service.filter.*;
import vn.edu.uit.loyalty.domain.enumeration.DiscountType;
import vn.edu.uit.loyalty.domain.enumeration.RewardStatus;

/**
 * Criteria class for the {@link vn.edu.uit.loyalty.domain.Reward} entity. This class is used
 * in {@link vn.edu.uit.loyalty.web.rest.RewardResource} to receive all the possible filtering options from
 * the Http GET request parameters.
 * For example the following could be a valid request:
 * {@code /rewards?id.greaterThan=5&attr1.contains=something&attr2.specified=false}
 * As Spring is unable to properly convert the types, unless specific {@link Filter} class are used, we need to use
 * fix type specific filters.
 */
@ParameterObject
@SuppressWarnings("common-java:DuplicatedBlocks")
public class RewardCriteria implements Serializable, Criteria {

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
     * Class for filtering RewardStatus
     */
    public static class RewardStatusFilter extends Filter<RewardStatus> {

        public RewardStatusFilter() {}

        public RewardStatusFilter(RewardStatusFilter filter) {
            super(filter);
        }

        @Override
        public RewardStatusFilter copy() {
            return new RewardStatusFilter(this);
        }
    }

    @Serial
    private static final long serialVersionUID = 1L;

    private LongFilter id;

    private StringFilter name;

    private StringFilter description;

    private DiscountTypeFilter discountType;

    private BigDecimalFilter discountValue;

    private BigDecimalFilter minInvoiceAmount;

    private IntegerFilter pointsRequired;

    private IntegerFilter stockQuantity;

    private IntegerFilter validityDays;

    private RewardStatusFilter status;

    private LongFilter version;

    private Boolean distinct;

    public RewardCriteria() {}

    public RewardCriteria(RewardCriteria other) {
        this.id = other.optionalId().map(LongFilter::copy).orElse(null);
        this.name = other.optionalName().map(StringFilter::copy).orElse(null);
        this.description = other.optionalDescription().map(StringFilter::copy).orElse(null);
        this.discountType = other.optionalDiscountType().map(DiscountTypeFilter::copy).orElse(null);
        this.discountValue = other.optionalDiscountValue().map(BigDecimalFilter::copy).orElse(null);
        this.minInvoiceAmount = other.optionalMinInvoiceAmount().map(BigDecimalFilter::copy).orElse(null);
        this.pointsRequired = other.optionalPointsRequired().map(IntegerFilter::copy).orElse(null);
        this.stockQuantity = other.optionalStockQuantity().map(IntegerFilter::copy).orElse(null);
        this.validityDays = other.optionalValidityDays().map(IntegerFilter::copy).orElse(null);
        this.status = other.optionalStatus().map(RewardStatusFilter::copy).orElse(null);
        this.version = other.optionalVersion().map(LongFilter::copy).orElse(null);
        this.distinct = other.distinct;
    }

    @Override
    public RewardCriteria copy() {
        return new RewardCriteria(this);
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

    public StringFilter getName() {
        return name;
    }

    public Optional<StringFilter> optionalName() {
        return Optional.ofNullable(name);
    }

    public StringFilter name() {
        if (name == null) {
            setName(new StringFilter());
        }
        return name;
    }

    public void setName(StringFilter name) {
        this.name = name;
    }

    public StringFilter getDescription() {
        return description;
    }

    public Optional<StringFilter> optionalDescription() {
        return Optional.ofNullable(description);
    }

    public StringFilter description() {
        if (description == null) {
            setDescription(new StringFilter());
        }
        return description;
    }

    public void setDescription(StringFilter description) {
        this.description = description;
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

    public IntegerFilter getPointsRequired() {
        return pointsRequired;
    }

    public Optional<IntegerFilter> optionalPointsRequired() {
        return Optional.ofNullable(pointsRequired);
    }

    public IntegerFilter pointsRequired() {
        if (pointsRequired == null) {
            setPointsRequired(new IntegerFilter());
        }
        return pointsRequired;
    }

    public void setPointsRequired(IntegerFilter pointsRequired) {
        this.pointsRequired = pointsRequired;
    }

    public IntegerFilter getStockQuantity() {
        return stockQuantity;
    }

    public Optional<IntegerFilter> optionalStockQuantity() {
        return Optional.ofNullable(stockQuantity);
    }

    public IntegerFilter stockQuantity() {
        if (stockQuantity == null) {
            setStockQuantity(new IntegerFilter());
        }
        return stockQuantity;
    }

    public void setStockQuantity(IntegerFilter stockQuantity) {
        this.stockQuantity = stockQuantity;
    }

    public IntegerFilter getValidityDays() {
        return validityDays;
    }

    public Optional<IntegerFilter> optionalValidityDays() {
        return Optional.ofNullable(validityDays);
    }

    public IntegerFilter validityDays() {
        if (validityDays == null) {
            setValidityDays(new IntegerFilter());
        }
        return validityDays;
    }

    public void setValidityDays(IntegerFilter validityDays) {
        this.validityDays = validityDays;
    }

    public RewardStatusFilter getStatus() {
        return status;
    }

    public Optional<RewardStatusFilter> optionalStatus() {
        return Optional.ofNullable(status);
    }

    public RewardStatusFilter status() {
        if (status == null) {
            setStatus(new RewardStatusFilter());
        }
        return status;
    }

    public void setStatus(RewardStatusFilter status) {
        this.status = status;
    }

    public LongFilter getVersion() {
        return version;
    }

    public Optional<LongFilter> optionalVersion() {
        return Optional.ofNullable(version);
    }

    public LongFilter version() {
        if (version == null) {
            setVersion(new LongFilter());
        }
        return version;
    }

    public void setVersion(LongFilter version) {
        this.version = version;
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
        final RewardCriteria that = (RewardCriteria) o;
        return (
            Objects.equals(id, that.id) &&
            Objects.equals(name, that.name) &&
            Objects.equals(description, that.description) &&
            Objects.equals(discountType, that.discountType) &&
            Objects.equals(discountValue, that.discountValue) &&
            Objects.equals(minInvoiceAmount, that.minInvoiceAmount) &&
            Objects.equals(pointsRequired, that.pointsRequired) &&
            Objects.equals(stockQuantity, that.stockQuantity) &&
            Objects.equals(validityDays, that.validityDays) &&
            Objects.equals(status, that.status) &&
            Objects.equals(version, that.version) &&
            Objects.equals(distinct, that.distinct)
        );
    }

    @Override
    public int hashCode() {
        return Objects.hash(
            id,
            name,
            description,
            discountType,
            discountValue,
            minInvoiceAmount,
            pointsRequired,
            stockQuantity,
            validityDays,
            status,
            version,
            distinct
        );
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "RewardCriteria{" +
            optionalId().map(f -> "id=" + f + ", ").orElse("") +
            optionalName().map(f -> "name=" + f + ", ").orElse("") +
            optionalDescription().map(f -> "description=" + f + ", ").orElse("") +
            optionalDiscountType().map(f -> "discountType=" + f + ", ").orElse("") +
            optionalDiscountValue().map(f -> "discountValue=" + f + ", ").orElse("") +
            optionalMinInvoiceAmount().map(f -> "minInvoiceAmount=" + f + ", ").orElse("") +
            optionalPointsRequired().map(f -> "pointsRequired=" + f + ", ").orElse("") +
            optionalStockQuantity().map(f -> "stockQuantity=" + f + ", ").orElse("") +
            optionalValidityDays().map(f -> "validityDays=" + f + ", ").orElse("") +
            optionalStatus().map(f -> "status=" + f + ", ").orElse("") +
            optionalVersion().map(f -> "version=" + f + ", ").orElse("") +
            optionalDistinct().map(f -> "distinct=" + f + ", ").orElse("") +
        "}";
    }
}
