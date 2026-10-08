package vn.edu.uit.loyalty.service.dto;

import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import vn.edu.uit.loyalty.domain.enumeration.TierChangeReason;

/**
 * A DTO for the {@link vn.edu.uit.loyalty.domain.TierHistory} entity.
 */
@SuppressWarnings("common-java:DuplicatedBlocks")
public class TierHistoryDTO implements Serializable {

    private Long id;

    @NotNull
    private TierChangeReason reason;

    @NotNull
    private BigDecimal periodSpending;

    @NotNull
    private Instant changedAt;

    @NotNull
    private MemberDTO member;

    private MembershipTierDTO fromTier;

    @NotNull
    private MembershipTierDTO toTier;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public TierChangeReason getReason() {
        return reason;
    }

    public void setReason(TierChangeReason reason) {
        this.reason = reason;
    }

    public BigDecimal getPeriodSpending() {
        return periodSpending;
    }

    public void setPeriodSpending(BigDecimal periodSpending) {
        this.periodSpending = periodSpending;
    }

    public Instant getChangedAt() {
        return changedAt;
    }

    public void setChangedAt(Instant changedAt) {
        this.changedAt = changedAt;
    }

    public MemberDTO getMember() {
        return member;
    }

    public void setMember(MemberDTO member) {
        this.member = member;
    }

    public MembershipTierDTO getFromTier() {
        return fromTier;
    }

    public void setFromTier(MembershipTierDTO fromTier) {
        this.fromTier = fromTier;
    }

    public MembershipTierDTO getToTier() {
        return toTier;
    }

    public void setToTier(MembershipTierDTO toTier) {
        this.toTier = toTier;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof TierHistoryDTO)) {
            return false;
        }

        TierHistoryDTO tierHistoryDTO = (TierHistoryDTO) o;
        if (this.id == null) {
            return false;
        }
        return Objects.equals(this.id, tierHistoryDTO.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "TierHistoryDTO{" +
            "id=" + getId() +
            ", reason='" + getReason() + "'" +
            ", periodSpending=" + getPeriodSpending() +
            ", changedAt='" + getChangedAt() + "'" +
            ", member=" + getMember() +
            ", fromTier=" + getFromTier() +
            ", toTier=" + getToTier() +
            "}";
    }
}
