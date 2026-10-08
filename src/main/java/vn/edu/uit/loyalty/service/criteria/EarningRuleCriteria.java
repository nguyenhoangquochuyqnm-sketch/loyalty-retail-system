package vn.edu.uit.loyalty.service.criteria;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalTime;
import java.util.Objects;
import java.util.Optional;
import org.springdoc.core.annotations.ParameterObject;
import tech.jhipster.service.Criteria;
import tech.jhipster.service.filter.*;
import vn.edu.uit.loyalty.domain.enumeration.RuleStatus;

/**
 * Criteria class for the {@link vn.edu.uit.loyalty.domain.EarningRule} entity. This class is used
 * in {@link vn.edu.uit.loyalty.web.rest.EarningRuleResource} to receive all the possible filtering options from
 * the Http GET request parameters.
 * For example the following could be a valid request:
 * {@code /earning-rules?id.greaterThan=5&attr1.contains=something&attr2.specified=false}
 * As Spring is unable to properly convert the types, unless specific {@link Filter} class are used, we need to use
 * fix type specific filters.
 */
@ParameterObject
@SuppressWarnings("common-java:DuplicatedBlocks")
public class EarningRuleCriteria implements Serializable, Criteria {

    /**
     * Class for filtering LocalTime
     */
    public static class LocalTimeFilter extends RangeFilter<LocalTime> {

        public LocalTimeFilter() {}

        public LocalTimeFilter(LocalTimeFilter filter) {
            super(filter);
        }

        @Override
        public LocalTimeFilter copy() {
            return new LocalTimeFilter(this);
        }
    }

    /**
     * Class for filtering RuleStatus
     */
    public static class RuleStatusFilter extends Filter<RuleStatus> {

        public RuleStatusFilter() {}

        public RuleStatusFilter(RuleStatusFilter filter) {
            super(filter);
        }

        @Override
        public RuleStatusFilter copy() {
            return new RuleStatusFilter(this);
        }
    }

    @Serial
    private static final long serialVersionUID = 1L;

    private LongFilter id;

    private StringFilter name;

    private BigDecimalFilter amountPerPoint;

    private LocalTimeFilter timeFrom;

    private LocalTimeFilter timeTo;

    private LocalDateFilter validFrom;

    private LocalDateFilter validTo;

    private RuleStatusFilter status;

    private LongFilter version;

    private LongFilter categoryId;

    private Boolean distinct;

    public EarningRuleCriteria() {}

    public EarningRuleCriteria(EarningRuleCriteria other) {
        this.id = other.optionalId().map(LongFilter::copy).orElse(null);
        this.name = other.optionalName().map(StringFilter::copy).orElse(null);
        this.amountPerPoint = other.optionalAmountPerPoint().map(BigDecimalFilter::copy).orElse(null);
        this.timeFrom = other.optionalTimeFrom().map(LocalTimeFilter::copy).orElse(null);
        this.timeTo = other.optionalTimeTo().map(LocalTimeFilter::copy).orElse(null);
        this.validFrom = other.optionalValidFrom().map(LocalDateFilter::copy).orElse(null);
        this.validTo = other.optionalValidTo().map(LocalDateFilter::copy).orElse(null);
        this.status = other.optionalStatus().map(RuleStatusFilter::copy).orElse(null);
        this.version = other.optionalVersion().map(LongFilter::copy).orElse(null);
        this.categoryId = other.optionalCategoryId().map(LongFilter::copy).orElse(null);
        this.distinct = other.distinct;
    }

    @Override
    public EarningRuleCriteria copy() {
        return new EarningRuleCriteria(this);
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

    public BigDecimalFilter getAmountPerPoint() {
        return amountPerPoint;
    }

    public Optional<BigDecimalFilter> optionalAmountPerPoint() {
        return Optional.ofNullable(amountPerPoint);
    }

    public BigDecimalFilter amountPerPoint() {
        if (amountPerPoint == null) {
            setAmountPerPoint(new BigDecimalFilter());
        }
        return amountPerPoint;
    }

    public void setAmountPerPoint(BigDecimalFilter amountPerPoint) {
        this.amountPerPoint = amountPerPoint;
    }

    public LocalTimeFilter getTimeFrom() {
        return timeFrom;
    }

    public Optional<LocalTimeFilter> optionalTimeFrom() {
        return Optional.ofNullable(timeFrom);
    }

    public LocalTimeFilter timeFrom() {
        if (timeFrom == null) {
            setTimeFrom(new LocalTimeFilter());
        }
        return timeFrom;
    }

    public void setTimeFrom(LocalTimeFilter timeFrom) {
        this.timeFrom = timeFrom;
    }

    public LocalTimeFilter getTimeTo() {
        return timeTo;
    }

    public Optional<LocalTimeFilter> optionalTimeTo() {
        return Optional.ofNullable(timeTo);
    }

    public LocalTimeFilter timeTo() {
        if (timeTo == null) {
            setTimeTo(new LocalTimeFilter());
        }
        return timeTo;
    }

    public void setTimeTo(LocalTimeFilter timeTo) {
        this.timeTo = timeTo;
    }

    public LocalDateFilter getValidFrom() {
        return validFrom;
    }

    public Optional<LocalDateFilter> optionalValidFrom() {
        return Optional.ofNullable(validFrom);
    }

    public LocalDateFilter validFrom() {
        if (validFrom == null) {
            setValidFrom(new LocalDateFilter());
        }
        return validFrom;
    }

    public void setValidFrom(LocalDateFilter validFrom) {
        this.validFrom = validFrom;
    }

    public LocalDateFilter getValidTo() {
        return validTo;
    }

    public Optional<LocalDateFilter> optionalValidTo() {
        return Optional.ofNullable(validTo);
    }

    public LocalDateFilter validTo() {
        if (validTo == null) {
            setValidTo(new LocalDateFilter());
        }
        return validTo;
    }

    public void setValidTo(LocalDateFilter validTo) {
        this.validTo = validTo;
    }

    public RuleStatusFilter getStatus() {
        return status;
    }

    public Optional<RuleStatusFilter> optionalStatus() {
        return Optional.ofNullable(status);
    }

    public RuleStatusFilter status() {
        if (status == null) {
            setStatus(new RuleStatusFilter());
        }
        return status;
    }

    public void setStatus(RuleStatusFilter status) {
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

    public LongFilter getCategoryId() {
        return categoryId;
    }

    public Optional<LongFilter> optionalCategoryId() {
        return Optional.ofNullable(categoryId);
    }

    public LongFilter categoryId() {
        if (categoryId == null) {
            setCategoryId(new LongFilter());
        }
        return categoryId;
    }

    public void setCategoryId(LongFilter categoryId) {
        this.categoryId = categoryId;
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
        final EarningRuleCriteria that = (EarningRuleCriteria) o;
        return (
            Objects.equals(id, that.id) &&
            Objects.equals(name, that.name) &&
            Objects.equals(amountPerPoint, that.amountPerPoint) &&
            Objects.equals(timeFrom, that.timeFrom) &&
            Objects.equals(timeTo, that.timeTo) &&
            Objects.equals(validFrom, that.validFrom) &&
            Objects.equals(validTo, that.validTo) &&
            Objects.equals(status, that.status) &&
            Objects.equals(version, that.version) &&
            Objects.equals(categoryId, that.categoryId) &&
            Objects.equals(distinct, that.distinct)
        );
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name, amountPerPoint, timeFrom, timeTo, validFrom, validTo, status, version, categoryId, distinct);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "EarningRuleCriteria{" +
            optionalId().map(f -> "id=" + f + ", ").orElse("") +
            optionalName().map(f -> "name=" + f + ", ").orElse("") +
            optionalAmountPerPoint().map(f -> "amountPerPoint=" + f + ", ").orElse("") +
            optionalTimeFrom().map(f -> "timeFrom=" + f + ", ").orElse("") +
            optionalTimeTo().map(f -> "timeTo=" + f + ", ").orElse("") +
            optionalValidFrom().map(f -> "validFrom=" + f + ", ").orElse("") +
            optionalValidTo().map(f -> "validTo=" + f + ", ").orElse("") +
            optionalStatus().map(f -> "status=" + f + ", ").orElse("") +
            optionalVersion().map(f -> "version=" + f + ", ").orElse("") +
            optionalCategoryId().map(f -> "categoryId=" + f + ", ").orElse("") +
            optionalDistinct().map(f -> "distinct=" + f + ", ").orElse("") +
        "}";
    }
}
