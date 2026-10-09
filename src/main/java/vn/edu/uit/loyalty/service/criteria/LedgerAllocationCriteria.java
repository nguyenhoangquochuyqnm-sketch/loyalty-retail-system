package vn.edu.uit.loyalty.service.criteria;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;
import java.util.Optional;
import org.springdoc.core.annotations.ParameterObject;
import tech.jhipster.service.Criteria;
import tech.jhipster.service.filter.*;

/**
 * Criteria class for the {@link vn.edu.uit.loyalty.domain.LedgerAllocation} entity. This class is used
 * in {@link vn.edu.uit.loyalty.web.rest.LedgerAllocationResource} to receive all the possible filtering options from
 * the Http GET request parameters.
 * For example the following could be a valid request:
 * {@code /ledger-allocations?id.greaterThan=5&attr1.contains=something&attr2.specified=false}
 * As Spring is unable to properly convert the types, unless specific {@link Filter} class are used, we need to use
 * fix type specific filters.
 */
@ParameterObject
@SuppressWarnings("common-java:DuplicatedBlocks")
public class LedgerAllocationCriteria implements Serializable, Criteria {

    @Serial
    private static final long serialVersionUID = 1L;

    private LongFilter id;

    private IntegerFilter points;

    private LongFilter spendLedgerId;

    private LongFilter earnLedgerId;

    private Boolean distinct;

    public LedgerAllocationCriteria() {}

    public LedgerAllocationCriteria(LedgerAllocationCriteria other) {
        this.id = other.optionalId().map(LongFilter::copy).orElse(null);
        this.points = other.optionalPoints().map(IntegerFilter::copy).orElse(null);
        this.spendLedgerId = other.optionalSpendLedgerId().map(LongFilter::copy).orElse(null);
        this.earnLedgerId = other.optionalEarnLedgerId().map(LongFilter::copy).orElse(null);
        this.distinct = other.distinct;
    }

    @Override
    public LedgerAllocationCriteria copy() {
        return new LedgerAllocationCriteria(this);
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

    public IntegerFilter getPoints() {
        return points;
    }

    public Optional<IntegerFilter> optionalPoints() {
        return Optional.ofNullable(points);
    }

    public IntegerFilter points() {
        if (points == null) {
            setPoints(new IntegerFilter());
        }
        return points;
    }

    public void setPoints(IntegerFilter points) {
        this.points = points;
    }

    public LongFilter getSpendLedgerId() {
        return spendLedgerId;
    }

    public Optional<LongFilter> optionalSpendLedgerId() {
        return Optional.ofNullable(spendLedgerId);
    }

    public LongFilter spendLedgerId() {
        if (spendLedgerId == null) {
            setSpendLedgerId(new LongFilter());
        }
        return spendLedgerId;
    }

    public void setSpendLedgerId(LongFilter spendLedgerId) {
        this.spendLedgerId = spendLedgerId;
    }

    public LongFilter getEarnLedgerId() {
        return earnLedgerId;
    }

    public Optional<LongFilter> optionalEarnLedgerId() {
        return Optional.ofNullable(earnLedgerId);
    }

    public LongFilter earnLedgerId() {
        if (earnLedgerId == null) {
            setEarnLedgerId(new LongFilter());
        }
        return earnLedgerId;
    }

    public void setEarnLedgerId(LongFilter earnLedgerId) {
        this.earnLedgerId = earnLedgerId;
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
        final LedgerAllocationCriteria that = (LedgerAllocationCriteria) o;
        return (
            Objects.equals(id, that.id) &&
            Objects.equals(points, that.points) &&
            Objects.equals(spendLedgerId, that.spendLedgerId) &&
            Objects.equals(earnLedgerId, that.earnLedgerId) &&
            Objects.equals(distinct, that.distinct)
        );
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, points, spendLedgerId, earnLedgerId, distinct);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "LedgerAllocationCriteria{" +
            optionalId().map(f -> "id=" + f + ", ").orElse("") +
            optionalPoints().map(f -> "points=" + f + ", ").orElse("") +
            optionalSpendLedgerId().map(f -> "spendLedgerId=" + f + ", ").orElse("") +
            optionalEarnLedgerId().map(f -> "earnLedgerId=" + f + ", ").orElse("") +
            optionalDistinct().map(f -> "distinct=" + f + ", ").orElse("") +
        "}";
    }
}
