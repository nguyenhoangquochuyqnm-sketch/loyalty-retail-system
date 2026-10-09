package vn.edu.uit.loyalty.service.criteria;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;
import java.util.Optional;
import org.springdoc.core.annotations.ParameterObject;
import tech.jhipster.service.Criteria;
import tech.jhipster.service.filter.*;
import vn.edu.uit.loyalty.domain.enumeration.TierChangeReason;

/**
 * Criteria class for the {@link vn.edu.uit.loyalty.domain.TierHistory} entity. This class is used
 * in {@link vn.edu.uit.loyalty.web.rest.TierHistoryResource} to receive all the possible filtering options from
 * the Http GET request parameters.
 * For example the following could be a valid request:
 * {@code /tier-histories?id.greaterThan=5&attr1.contains=something&attr2.specified=false}
 * As Spring is unable to properly convert the types, unless specific {@link Filter} class are used, we need to use
 * fix type specific filters.
 */
@ParameterObject
@SuppressWarnings("common-java:DuplicatedBlocks")
public class TierHistoryCriteria implements Serializable, Criteria {

    /**
     * Class for filtering TierChangeReason
     */
    public static class TierChangeReasonFilter extends Filter<TierChangeReason> {

        public TierChangeReasonFilter() {}

        public TierChangeReasonFilter(TierChangeReasonFilter filter) {
            super(filter);
        }

        @Override
        public TierChangeReasonFilter copy() {
            return new TierChangeReasonFilter(this);
        }
    }

    @Serial
    private static final long serialVersionUID = 1L;

    private LongFilter id;

    private TierChangeReasonFilter reason;

    private BigDecimalFilter periodSpending;

    private InstantFilter changedAt;

    private LongFilter memberId;

    private LongFilter fromTierId;

    private LongFilter toTierId;

    private Boolean distinct;

    public TierHistoryCriteria() {}

    public TierHistoryCriteria(TierHistoryCriteria other) {
        this.id = other.optionalId().map(LongFilter::copy).orElse(null);
        this.reason = other.optionalReason().map(TierChangeReasonFilter::copy).orElse(null);
        this.periodSpending = other.optionalPeriodSpending().map(BigDecimalFilter::copy).orElse(null);
        this.changedAt = other.optionalChangedAt().map(InstantFilter::copy).orElse(null);
        this.memberId = other.optionalMemberId().map(LongFilter::copy).orElse(null);
        this.fromTierId = other.optionalFromTierId().map(LongFilter::copy).orElse(null);
        this.toTierId = other.optionalToTierId().map(LongFilter::copy).orElse(null);
        this.distinct = other.distinct;
    }

    @Override
    public TierHistoryCriteria copy() {
        return new TierHistoryCriteria(this);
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

    public TierChangeReasonFilter getReason() {
        return reason;
    }

    public Optional<TierChangeReasonFilter> optionalReason() {
        return Optional.ofNullable(reason);
    }

    public TierChangeReasonFilter reason() {
        if (reason == null) {
            setReason(new TierChangeReasonFilter());
        }
        return reason;
    }

    public void setReason(TierChangeReasonFilter reason) {
        this.reason = reason;
    }

    public BigDecimalFilter getPeriodSpending() {
        return periodSpending;
    }

    public Optional<BigDecimalFilter> optionalPeriodSpending() {
        return Optional.ofNullable(periodSpending);
    }

    public BigDecimalFilter periodSpending() {
        if (periodSpending == null) {
            setPeriodSpending(new BigDecimalFilter());
        }
        return periodSpending;
    }

    public void setPeriodSpending(BigDecimalFilter periodSpending) {
        this.periodSpending = periodSpending;
    }

    public InstantFilter getChangedAt() {
        return changedAt;
    }

    public Optional<InstantFilter> optionalChangedAt() {
        return Optional.ofNullable(changedAt);
    }

    public InstantFilter changedAt() {
        if (changedAt == null) {
            setChangedAt(new InstantFilter());
        }
        return changedAt;
    }

    public void setChangedAt(InstantFilter changedAt) {
        this.changedAt = changedAt;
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

    public LongFilter getFromTierId() {
        return fromTierId;
    }

    public Optional<LongFilter> optionalFromTierId() {
        return Optional.ofNullable(fromTierId);
    }

    public LongFilter fromTierId() {
        if (fromTierId == null) {
            setFromTierId(new LongFilter());
        }
        return fromTierId;
    }

    public void setFromTierId(LongFilter fromTierId) {
        this.fromTierId = fromTierId;
    }

    public LongFilter getToTierId() {
        return toTierId;
    }

    public Optional<LongFilter> optionalToTierId() {
        return Optional.ofNullable(toTierId);
    }

    public LongFilter toTierId() {
        if (toTierId == null) {
            setToTierId(new LongFilter());
        }
        return toTierId;
    }

    public void setToTierId(LongFilter toTierId) {
        this.toTierId = toTierId;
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
        final TierHistoryCriteria that = (TierHistoryCriteria) o;
        return (
            Objects.equals(id, that.id) &&
            Objects.equals(reason, that.reason) &&
            Objects.equals(periodSpending, that.periodSpending) &&
            Objects.equals(changedAt, that.changedAt) &&
            Objects.equals(memberId, that.memberId) &&
            Objects.equals(fromTierId, that.fromTierId) &&
            Objects.equals(toTierId, that.toTierId) &&
            Objects.equals(distinct, that.distinct)
        );
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, reason, periodSpending, changedAt, memberId, fromTierId, toTierId, distinct);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "TierHistoryCriteria{" +
            optionalId().map(f -> "id=" + f + ", ").orElse("") +
            optionalReason().map(f -> "reason=" + f + ", ").orElse("") +
            optionalPeriodSpending().map(f -> "periodSpending=" + f + ", ").orElse("") +
            optionalChangedAt().map(f -> "changedAt=" + f + ", ").orElse("") +
            optionalMemberId().map(f -> "memberId=" + f + ", ").orElse("") +
            optionalFromTierId().map(f -> "fromTierId=" + f + ", ").orElse("") +
            optionalToTierId().map(f -> "toTierId=" + f + ", ").orElse("") +
            optionalDistinct().map(f -> "distinct=" + f + ", ").orElse("") +
        "}";
    }
}
