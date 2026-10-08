package vn.edu.uit.loyalty.service.dto;

import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Objects;

/**
 * A DTO for the {@link vn.edu.uit.loyalty.domain.MembershipTier} entity.
 */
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

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getRankOrder() {
        return rankOrder;
    }

    public void setRankOrder(Integer rankOrder) {
        this.rankOrder = rankOrder;
    }

    public BigDecimal getThreshold() {
        return threshold;
    }

    public void setThreshold(BigDecimal threshold) {
        this.threshold = threshold;
    }

    public BigDecimal getPointMultiplier() {
        return pointMultiplier;
    }

    public void setPointMultiplier(BigDecimal pointMultiplier) {
        this.pointMultiplier = pointMultiplier;
    }

    public Integer getEvaluationMonths() {
        return evaluationMonths;
    }

    public void setEvaluationMonths(Integer evaluationMonths) {
        this.evaluationMonths = evaluationMonths;
    }

    public String getBenefits() {
        return benefits;
    }

    public void setBenefits(String benefits) {
        this.benefits = benefits;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }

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
