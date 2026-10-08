package vn.edu.uit.loyalty.service.criteria;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;
import java.util.Optional;
import org.springdoc.core.annotations.ParameterObject;
import tech.jhipster.service.Criteria;
import tech.jhipster.service.filter.*;

/**
 * Criteria class for the {@link vn.edu.uit.loyalty.domain.Member} entity. This class is used
 * in {@link vn.edu.uit.loyalty.web.rest.MemberResource} to receive all the possible filtering options from
 * the Http GET request parameters.
 * For example the following could be a valid request:
 * {@code /members?id.greaterThan=5&attr1.contains=something&attr2.specified=false}
 * As Spring is unable to properly convert the types, unless specific {@link Filter} class are used, we need to use
 * fix type specific filters.
 */
@ParameterObject
@SuppressWarnings("common-java:DuplicatedBlocks")
public class MemberCriteria implements Serializable, Criteria {

    @Serial
    private static final long serialVersionUID = 1L;

    private LongFilter id;

    private StringFilter qrCode;

    private InstantFilter tierChangedAt;

    private InstantFilter createdAt;

    private LongFilter userId;

    private LongFilter tierId;

    private LongFilter walletId;

    private Boolean distinct;

    public MemberCriteria() {}

    public MemberCriteria(MemberCriteria other) {
        this.id = other.optionalId().map(LongFilter::copy).orElse(null);
        this.qrCode = other.optionalQrCode().map(StringFilter::copy).orElse(null);
        this.tierChangedAt = other.optionalTierChangedAt().map(InstantFilter::copy).orElse(null);
        this.createdAt = other.optionalCreatedAt().map(InstantFilter::copy).orElse(null);
        this.userId = other.optionalUserId().map(LongFilter::copy).orElse(null);
        this.tierId = other.optionalTierId().map(LongFilter::copy).orElse(null);
        this.walletId = other.optionalWalletId().map(LongFilter::copy).orElse(null);
        this.distinct = other.distinct;
    }

    @Override
    public MemberCriteria copy() {
        return new MemberCriteria(this);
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

    public StringFilter getQrCode() {
        return qrCode;
    }

    public Optional<StringFilter> optionalQrCode() {
        return Optional.ofNullable(qrCode);
    }

    public StringFilter qrCode() {
        if (qrCode == null) {
            setQrCode(new StringFilter());
        }
        return qrCode;
    }

    public void setQrCode(StringFilter qrCode) {
        this.qrCode = qrCode;
    }

    public InstantFilter getTierChangedAt() {
        return tierChangedAt;
    }

    public Optional<InstantFilter> optionalTierChangedAt() {
        return Optional.ofNullable(tierChangedAt);
    }

    public InstantFilter tierChangedAt() {
        if (tierChangedAt == null) {
            setTierChangedAt(new InstantFilter());
        }
        return tierChangedAt;
    }

    public void setTierChangedAt(InstantFilter tierChangedAt) {
        this.tierChangedAt = tierChangedAt;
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

    public LongFilter getUserId() {
        return userId;
    }

    public Optional<LongFilter> optionalUserId() {
        return Optional.ofNullable(userId);
    }

    public LongFilter userId() {
        if (userId == null) {
            setUserId(new LongFilter());
        }
        return userId;
    }

    public void setUserId(LongFilter userId) {
        this.userId = userId;
    }

    public LongFilter getTierId() {
        return tierId;
    }

    public Optional<LongFilter> optionalTierId() {
        return Optional.ofNullable(tierId);
    }

    public LongFilter tierId() {
        if (tierId == null) {
            setTierId(new LongFilter());
        }
        return tierId;
    }

    public void setTierId(LongFilter tierId) {
        this.tierId = tierId;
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
        final MemberCriteria that = (MemberCriteria) o;
        return (
            Objects.equals(id, that.id) &&
            Objects.equals(qrCode, that.qrCode) &&
            Objects.equals(tierChangedAt, that.tierChangedAt) &&
            Objects.equals(createdAt, that.createdAt) &&
            Objects.equals(userId, that.userId) &&
            Objects.equals(tierId, that.tierId) &&
            Objects.equals(walletId, that.walletId) &&
            Objects.equals(distinct, that.distinct)
        );
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, qrCode, tierChangedAt, createdAt, userId, tierId, walletId, distinct);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "MemberCriteria{" +
            optionalId().map(f -> "id=" + f + ", ").orElse("") +
            optionalQrCode().map(f -> "qrCode=" + f + ", ").orElse("") +
            optionalTierChangedAt().map(f -> "tierChangedAt=" + f + ", ").orElse("") +
            optionalCreatedAt().map(f -> "createdAt=" + f + ", ").orElse("") +
            optionalUserId().map(f -> "userId=" + f + ", ").orElse("") +
            optionalTierId().map(f -> "tierId=" + f + ", ").orElse("") +
            optionalWalletId().map(f -> "walletId=" + f + ", ").orElse("") +
            optionalDistinct().map(f -> "distinct=" + f + ", ").orElse("") +
        "}";
    }
}
