package vn.edu.uit.loyalty.service.dto;

import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Objects;
import lombok.Getter;
import lombok.Setter;

/**
 * A DTO for the {@link vn.edu.uit.loyalty.domain.MembershipTier} entity.
 */
@Getter
@Setter
@SuppressWarnings("common-java:DuplicatedBlocks")
public class MembershipTierDTO implements Serializable {

    private Long id;

    @NotNull
    private String name;

    @NotNull
    private Integer rankOrder;

    @NotNull
    private BigDecimal threshold;

    @NotNull
    private BigDecimal pointMultiplier;

    @NotNull
    private Integer evaluationMonths;

    private String benefits;

    @NotNull
    private Boolean isActive;

    private Long version;

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof MembershipTierDTO)) {
            return false;
        }

        MembershipTierDTO membershipTierDTO = (MembershipTierDTO) o;
        if (this.id == null) {
            return false;
        }
        return Objects.equals(this.id, membershipTierDTO.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "MembershipTierDTO{" +
            "id=" + getId() +
            ", name='" + getName() + "'" +
            ", rankOrder=" + getRankOrder() +
            ", threshold=" + getThreshold() +
            ", pointMultiplier=" + getPointMultiplier() +
            ", evaluationMonths=" + getEvaluationMonths() +
            ", benefits='" + getBenefits() + "'" +
            ", isActive='" + getIsActive() + "'" +
            ", version=" + getVersion() +
            "}";
    }
}
