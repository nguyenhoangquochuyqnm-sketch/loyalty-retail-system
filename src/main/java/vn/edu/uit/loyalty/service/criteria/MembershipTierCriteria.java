package vn.edu.uit.loyalty.service.criteria;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;
import java.util.Optional;
import org.springdoc.core.annotations.ParameterObject;
import tech.jhipster.service.Criteria;
import tech.jhipster.service.filter.*;

/**
 * Criteria class for the {@link vn.edu.uit.loyalty.domain.MembershipTier} entity. This class is used
 * in {@link vn.edu.uit.loyalty.web.rest.MembershipTierResource} to receive all the possible filtering options from
 * the Http GET request parameters.
 * For example the following could be a valid request:
 * {@code /membership-tiers?id.greaterThan=5&attr1.contains=something&attr2.specified=false}
 * As Spring is unable to properly convert the types, unless specific {@link Filter} class are used, we need to use
 * fix type specific filters.
 */
@ParameterObject
@SuppressWarnings("common-java:DuplicatedBlocks")
public class MembershipTierCriteria implements Serializable, Criteria {

    @Serial
    private static final long serialVersionUID = 1L;

    private LongFilter id;

    private StringFilter name;

    private IntegerFilter rankOrder;

    private BigDecimalFilter threshold;

    private BigDecimalFilter pointMultiplier;

    private IntegerFilter evaluationMonths;

    private StringFilter benefits;

    private BooleanFilter isActive;

    private LongFilter version;

    private Boolean distinct;

    public MembershipTierCriteria() {}

    public MembershipTierCriteria(MembershipTierCriteria other) {
        this.id = other.optionalId().map(LongFilter::copy).orElse(null);
        this.name = other.optionalName().map(StringFilter::copy).orElse(null);
        this.rankOrder = other.optionalRankOrder().map(IntegerFilter::copy).orElse(null);
        this.threshold = other.optionalThreshold().map(BigDecimalFilter::copy).orElse(null);
        this.pointMultiplier = other.optionalPointMultiplier().map(BigDecimalFilter::copy).orElse(null);
        this.evaluationMonths = other.optionalEvaluationMonths().map(IntegerFilter::copy).orElse(null);
        this.benefits = other.optionalBenefits().map(StringFilter::copy).orElse(null);
        this.isActive = other.optionalIsActive().map(BooleanFilter::copy).orElse(null);
        this.version = other.optionalVersion().map(LongFilter::copy).orElse(null);
        this.distinct = other.distinct;
    }

    @Override
    public MembershipTierCriteria copy() {
        return new MembershipTierCriteria(this);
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

    public IntegerFilter getRankOrder() {
        return rankOrder;
    }

    public Optional<IntegerFilter> optionalRankOrder() {
        return Optional.ofNullable(rankOrder);
    }

    public IntegerFilter rankOrder() {
        if (rankOrder == null) {
            setRankOrder(new IntegerFilter());
        }
        return rankOrder;
    }

    public void setRankOrder(IntegerFilter rankOrder) {
        this.rankOrder = rankOrder;
    }

    public BigDecimalFilter getThreshold() {
        return threshold;
    }

    public Optional<BigDecimalFilter> optionalThreshold() {
        return Optional.ofNullable(threshold);
    }

    public BigDecimalFilter threshold() {
        if (threshold == null) {
            setThreshold(new BigDecimalFilter());
        }
        return threshold;
    }

    public void setThreshold(BigDecimalFilter threshold) {
        this.threshold = threshold;
    }

    public BigDecimalFilter getPointMultiplier() {
        return pointMultiplier;
    }

    public Optional<BigDecimalFilter> optionalPointMultiplier() {
        return Optional.ofNullable(pointMultiplier);
    }

    public BigDecimalFilter pointMultiplier() {
        if (pointMultiplier == null) {
            setPointMultiplier(new BigDecimalFilter());
        }
        return pointMultiplier;
    }

    public void setPointMultiplier(BigDecimalFilter pointMultiplier) {
        this.pointMultiplier = pointMultiplier;
    }

    public IntegerFilter getEvaluationMonths() {
        return evaluationMonths;
    }

    public Optional<IntegerFilter> optionalEvaluationMonths() {
        return Optional.ofNullable(evaluationMonths);
    }

    public IntegerFilter evaluationMonths() {
        if (evaluationMonths == null) {
            setEvaluationMonths(new IntegerFilter());
        }
        return evaluationMonths;
    }

    public void setEvaluationMonths(IntegerFilter evaluationMonths) {
        this.evaluationMonths = evaluationMonths;
    }

    public StringFilter getBenefits() {
        return benefits;
    }

    public Optional<StringFilter> optionalBenefits() {
        return Optional.ofNullable(benefits);
    }

    public StringFilter benefits() {
        if (benefits == null) {
            setBenefits(new StringFilter());
        }
        return benefits;
    }

    public void setBenefits(StringFilter benefits) {
        this.benefits = benefits;
    }

    public BooleanFilter getIsActive() {
        return isActive;
    }

    public Optional<BooleanFilter> optionalIsActive() {
        return Optional.ofNullable(isActive);
    }

    public BooleanFilter isActive() {
        if (isActive == null) {
            setIsActive(new BooleanFilter());
        }
        return isActive;
    }

    public void setIsActive(BooleanFilter isActive) {
        this.isActive = isActive;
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
        final MembershipTierCriteria that = (MembershipTierCriteria) o;
        return (
            Objects.equals(id, that.id) &&
            Objects.equals(name, that.name) &&
            Objects.equals(rankOrder, that.rankOrder) &&
            Objects.equals(threshold, that.threshold) &&
            Objects.equals(pointMultiplier, that.pointMultiplier) &&
            Objects.equals(evaluationMonths, that.evaluationMonths) &&
            Objects.equals(benefits, that.benefits) &&
            Objects.equals(isActive, that.isActive) &&
            Objects.equals(version, that.version) &&
            Objects.equals(distinct, that.distinct)
        );
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name, rankOrder, threshold, pointMultiplier, evaluationMonths, benefits, isActive, version, distinct);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "MembershipTierCriteria{" +
            optionalId().map(f -> "id=" + f + ", ").orElse("") +
            optionalName().map(f -> "name=" + f + ", ").orElse("") +
            optionalRankOrder().map(f -> "rankOrder=" + f + ", ").orElse("") +
            optionalThreshold().map(f -> "threshold=" + f + ", ").orElse("") +
            optionalPointMultiplier().map(f -> "pointMultiplier=" + f + ", ").orElse("") +
            optionalEvaluationMonths().map(f -> "evaluationMonths=" + f + ", ").orElse("") +
            optionalBenefits().map(f -> "benefits=" + f + ", ").orElse("") +
            optionalIsActive().map(f -> "isActive=" + f + ", ").orElse("") +
            optionalVersion().map(f -> "version=" + f + ", ").orElse("") +
            optionalDistinct().map(f -> "distinct=" + f + ", ").orElse("") +
        "}";
    }
}
