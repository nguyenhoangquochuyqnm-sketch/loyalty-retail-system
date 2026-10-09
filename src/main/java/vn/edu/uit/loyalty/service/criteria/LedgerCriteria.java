package vn.edu.uit.loyalty.service.criteria;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;
import java.util.Optional;
import org.springdoc.core.annotations.ParameterObject;
import tech.jhipster.service.Criteria;
import tech.jhipster.service.filter.*;
import vn.edu.uit.loyalty.domain.enumeration.LedgerEntryType;

/**
 * Criteria class for the {@link vn.edu.uit.loyalty.domain.Ledger} entity. This class is used
 * in {@link vn.edu.uit.loyalty.web.rest.LedgerResource} to receive all the possible filtering options from
 * the Http GET request parameters.
 * For example the following could be a valid request:
 * {@code /ledgers?id.greaterThan=5&attr1.contains=something&attr2.specified=false}
 * As Spring is unable to properly convert the types, unless specific {@link Filter} class are used, we need to use
 * fix type specific filters.
 */
@ParameterObject
@SuppressWarnings("common-java:DuplicatedBlocks")
public class LedgerCriteria implements Serializable, Criteria {

    /**
     * Class for filtering LedgerEntryType
     */
    public static class LedgerEntryTypeFilter extends Filter<LedgerEntryType> {

        public LedgerEntryTypeFilter() {}

        public LedgerEntryTypeFilter(LedgerEntryTypeFilter filter) {
            super(filter);
        }

        @Override
        public LedgerEntryTypeFilter copy() {
            return new LedgerEntryTypeFilter(this);
        }
    }

    @Serial
    private static final long serialVersionUID = 1L;

    private LongFilter id;

    private LedgerEntryTypeFilter entryType;

    private IntegerFilter pointsDelta;

    private InstantFilter expiresAt;

    private InstantFilter createdAt;

    private LongFilter walletId;

    private LongFilter invoiceId;

    private LongFilter voucherId;

    private LongFilter referenceLedgerId;

    private Boolean distinct;

    public LedgerCriteria() {}

    public LedgerCriteria(LedgerCriteria other) {
        this.id = other.optionalId().map(LongFilter::copy).orElse(null);
        this.entryType = other.optionalEntryType().map(LedgerEntryTypeFilter::copy).orElse(null);
        this.pointsDelta = other.optionalPointsDelta().map(IntegerFilter::copy).orElse(null);
        this.expiresAt = other.optionalExpiresAt().map(InstantFilter::copy).orElse(null);
        this.createdAt = other.optionalCreatedAt().map(InstantFilter::copy).orElse(null);
        this.walletId = other.optionalWalletId().map(LongFilter::copy).orElse(null);
        this.invoiceId = other.optionalInvoiceId().map(LongFilter::copy).orElse(null);
        this.voucherId = other.optionalVoucherId().map(LongFilter::copy).orElse(null);
        this.referenceLedgerId = other.optionalReferenceLedgerId().map(LongFilter::copy).orElse(null);
        this.distinct = other.distinct;
    }

    @Override
    public LedgerCriteria copy() {
        return new LedgerCriteria(this);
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

    public LedgerEntryTypeFilter getEntryType() {
        return entryType;
    }

    public Optional<LedgerEntryTypeFilter> optionalEntryType() {
        return Optional.ofNullable(entryType);
    }

    public LedgerEntryTypeFilter entryType() {
        if (entryType == null) {
            setEntryType(new LedgerEntryTypeFilter());
        }
        return entryType;
    }

    public void setEntryType(LedgerEntryTypeFilter entryType) {
        this.entryType = entryType;
    }

    public IntegerFilter getPointsDelta() {
        return pointsDelta;
    }

    public Optional<IntegerFilter> optionalPointsDelta() {
        return Optional.ofNullable(pointsDelta);
    }

    public IntegerFilter pointsDelta() {
        if (pointsDelta == null) {
            setPointsDelta(new IntegerFilter());
        }
        return pointsDelta;
    }

    public void setPointsDelta(IntegerFilter pointsDelta) {
        this.pointsDelta = pointsDelta;
    }

    public InstantFilter getExpiresAt() {
        return expiresAt;
    }

    public Optional<InstantFilter> optionalExpiresAt() {
        return Optional.ofNullable(expiresAt);
    }

    public InstantFilter expiresAt() {
        if (expiresAt == null) {
            setExpiresAt(new InstantFilter());
        }
        return expiresAt;
    }

    public void setExpiresAt(InstantFilter expiresAt) {
        this.expiresAt = expiresAt;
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

    public LongFilter getWalletId() {
        return walletId;
    }

    public Optional<LongFilter> optionalWalletId() {
        return Optional.ofNullable(walletId);
    }

    public LongFilter walletId() {
        if (walletId == null) {
            setWalletId(new LongFilter());
        }
        return walletId;
    }

    public void setWalletId(LongFilter walletId) {
        this.walletId = walletId;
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

    public LongFilter getVoucherId() {
        return voucherId;
    }

    public Optional<LongFilter> optionalVoucherId() {
        return Optional.ofNullable(voucherId);
    }

    public LongFilter voucherId() {
        if (voucherId == null) {
            setVoucherId(new LongFilter());
        }
        return voucherId;
    }

    public void setVoucherId(LongFilter voucherId) {
        this.voucherId = voucherId;
    }

    public LongFilter getReferenceLedgerId() {
        return referenceLedgerId;
    }

    public Optional<LongFilter> optionalReferenceLedgerId() {
        return Optional.ofNullable(referenceLedgerId);
    }

    public LongFilter referenceLedgerId() {
        if (referenceLedgerId == null) {
            setReferenceLedgerId(new LongFilter());
        }
        return referenceLedgerId;
    }

    public void setReferenceLedgerId(LongFilter referenceLedgerId) {
        this.referenceLedgerId = referenceLedgerId;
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
        final LedgerCriteria that = (LedgerCriteria) o;
        return (
            Objects.equals(id, that.id) &&
            Objects.equals(entryType, that.entryType) &&
            Objects.equals(pointsDelta, that.pointsDelta) &&
            Objects.equals(expiresAt, that.expiresAt) &&
            Objects.equals(createdAt, that.createdAt) &&
            Objects.equals(walletId, that.walletId) &&
            Objects.equals(invoiceId, that.invoiceId) &&
            Objects.equals(voucherId, that.voucherId) &&
            Objects.equals(referenceLedgerId, that.referenceLedgerId) &&
            Objects.equals(distinct, that.distinct)
        );
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, entryType, pointsDelta, expiresAt, createdAt, walletId, invoiceId, voucherId, referenceLedgerId, distinct);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "LedgerCriteria{" +
            optionalId().map(f -> "id=" + f + ", ").orElse("") +
            optionalEntryType().map(f -> "entryType=" + f + ", ").orElse("") +
            optionalPointsDelta().map(f -> "pointsDelta=" + f + ", ").orElse("") +
            optionalExpiresAt().map(f -> "expiresAt=" + f + ", ").orElse("") +
            optionalCreatedAt().map(f -> "createdAt=" + f + ", ").orElse("") +
            optionalWalletId().map(f -> "walletId=" + f + ", ").orElse("") +
            optionalInvoiceId().map(f -> "invoiceId=" + f + ", ").orElse("") +
            optionalVoucherId().map(f -> "voucherId=" + f + ", ").orElse("") +
            optionalReferenceLedgerId().map(f -> "referenceLedgerId=" + f + ", ").orElse("") +
            optionalDistinct().map(f -> "distinct=" + f + ", ").orElse("") +
        "}";
    }
}
