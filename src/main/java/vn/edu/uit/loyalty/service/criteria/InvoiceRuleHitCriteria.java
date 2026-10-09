package vn.edu.uit.loyalty.service.criteria;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;
import java.util.Optional;
import org.springdoc.core.annotations.ParameterObject;
import tech.jhipster.service.Criteria;
import tech.jhipster.service.filter.*;

/**
 * Criteria class for the {@link vn.edu.uit.loyalty.domain.InvoiceRuleHit} entity. This class is used
 * in {@link vn.edu.uit.loyalty.web.rest.InvoiceRuleHitResource} to receive all the possible filtering options from
 * the Http GET request parameters.
 * For example the following could be a valid request:
 * {@code /invoice-rule-hits?id.greaterThan=5&attr1.contains=something&attr2.specified=false}
 * As Spring is unable to properly convert the types, unless specific {@link Filter} class are used, we need to use
 * fix type specific filters.
 */
@ParameterObject
@SuppressWarnings("common-java:DuplicatedBlocks")
public class InvoiceRuleHitCriteria implements Serializable, Criteria {

    @Serial
    private static final long serialVersionUID = 1L;

    private LongFilter id;

    private BigDecimalFilter matchedAmount;

    private BigDecimalFilter rawPoints;

    private LongFilter invoiceId;

    private LongFilter ruleId;

    private Boolean distinct;

    public InvoiceRuleHitCriteria() {}

    public InvoiceRuleHitCriteria(InvoiceRuleHitCriteria other) {
        this.id = other.optionalId().map(LongFilter::copy).orElse(null);
        this.matchedAmount = other.optionalMatchedAmount().map(BigDecimalFilter::copy).orElse(null);
        this.rawPoints = other.optionalRawPoints().map(BigDecimalFilter::copy).orElse(null);
        this.invoiceId = other.optionalInvoiceId().map(LongFilter::copy).orElse(null);
        this.ruleId = other.optionalRuleId().map(LongFilter::copy).orElse(null);
        this.distinct = other.distinct;
    }

    @Override
    public InvoiceRuleHitCriteria copy() {
        return new InvoiceRuleHitCriteria(this);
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

    public BigDecimalFilter getMatchedAmount() {
        return matchedAmount;
    }

    public Optional<BigDecimalFilter> optionalMatchedAmount() {
        return Optional.ofNullable(matchedAmount);
    }

    public BigDecimalFilter matchedAmount() {
        if (matchedAmount == null) {
            setMatchedAmount(new BigDecimalFilter());
        }
        return matchedAmount;
    }

    public void setMatchedAmount(BigDecimalFilter matchedAmount) {
        this.matchedAmount = matchedAmount;
    }

    public BigDecimalFilter getRawPoints() {
        return rawPoints;
    }

    public Optional<BigDecimalFilter> optionalRawPoints() {
        return Optional.ofNullable(rawPoints);
    }

    public BigDecimalFilter rawPoints() {
        if (rawPoints == null) {
            setRawPoints(new BigDecimalFilter());
        }
        return rawPoints;
    }

    public void setRawPoints(BigDecimalFilter rawPoints) {
        this.rawPoints = rawPoints;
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

    public LongFilter getRuleId() {
        return ruleId;
    }

    public Optional<LongFilter> optionalRuleId() {
        return Optional.ofNullable(ruleId);
    }

    public LongFilter ruleId() {
        if (ruleId == null) {
            setRuleId(new LongFilter());
        }
        return ruleId;
    }

    public void setRuleId(LongFilter ruleId) {
        this.ruleId = ruleId;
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
        final InvoiceRuleHitCriteria that = (InvoiceRuleHitCriteria) o;
        return (
            Objects.equals(id, that.id) &&
            Objects.equals(matchedAmount, that.matchedAmount) &&
            Objects.equals(rawPoints, that.rawPoints) &&
            Objects.equals(invoiceId, that.invoiceId) &&
            Objects.equals(ruleId, that.ruleId) &&
            Objects.equals(distinct, that.distinct)
        );
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, matchedAmount, rawPoints, invoiceId, ruleId, distinct);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "InvoiceRuleHitCriteria{" +
            optionalId().map(f -> "id=" + f + ", ").orElse("") +
            optionalMatchedAmount().map(f -> "matchedAmount=" + f + ", ").orElse("") +
            optionalRawPoints().map(f -> "rawPoints=" + f + ", ").orElse("") +
            optionalInvoiceId().map(f -> "invoiceId=" + f + ", ").orElse("") +
            optionalRuleId().map(f -> "ruleId=" + f + ", ").orElse("") +
            optionalDistinct().map(f -> "distinct=" + f + ", ").orElse("") +
        "}";
    }
}
