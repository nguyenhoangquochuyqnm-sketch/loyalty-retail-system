package vn.edu.uit.loyalty.service.dto;

import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import lombok.Getter;
import lombok.Setter;
import vn.edu.uit.loyalty.domain.enumeration.TierChangeReason;

/**
 * A DTO for the {@link vn.edu.uit.loyalty.domain.TierHistory} entity.
 */
@Getter
@Setter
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
