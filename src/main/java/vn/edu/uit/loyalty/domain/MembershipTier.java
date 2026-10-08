package vn.edu.uit.loyalty.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;

/**
 * A MembershipTier.
 */
@Entity
@Table(name = "membership_tier")
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
@SuppressWarnings("common-java:DuplicatedBlocks")
public class MembershipTier implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "sequenceGenerator")
    @SequenceGenerator(name = "sequenceGenerator")
    @Column(name = "id")
    private Long id;

    @NotNull
    @Column(name = "name", nullable = false, unique = true)
    private String name;

    @NotNull
    @Column(name = "rank_order", nullable = false, unique = true)
    private Integer rankOrder;

    @NotNull
    @Column(name = "threshold", precision = 21, scale = 2, nullable = false)
    private BigDecimal threshold;

    @NotNull
    @Column(name = "point_multiplier", precision = 21, scale = 2, nullable = false)
    private BigDecimal pointMultiplier;

    @NotNull
    @Column(name = "evaluation_months", nullable = false)
    private Integer evaluationMonths;

    @Column(name = "benefits")
    private String benefits;

    @NotNull
    @Column(name = "is_active", nullable = false)
    private Boolean isActive;

    @Column(name = "version")
    private Long version;

    // jhipster-needle-entity-add-field - JHipster will add fields here

    public Long getId() {
        return this.id;
    }

    public MembershipTier id(Long id) {
        this.setId(id);
        return this;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return this.name;
    }

    public MembershipTier name(String name) {
        this.setName(name);
        return this;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getRankOrder() {
        return this.rankOrder;
    }

    public MembershipTier rankOrder(Integer rankOrder) {
        this.setRankOrder(rankOrder);
        return this;
    }

    public void setRankOrder(Integer rankOrder) {
        this.rankOrder = rankOrder;
    }

    public BigDecimal getThreshold() {
        return this.threshold;
    }

    public MembershipTier threshold(BigDecimal threshold) {
        this.setThreshold(threshold);
        return this;
    }

    public void setThreshold(BigDecimal threshold) {
        this.threshold = threshold;
    }

    public BigDecimal getPointMultiplier() {
        return this.pointMultiplier;
    }

    public MembershipTier pointMultiplier(BigDecimal pointMultiplier) {
        this.setPointMultiplier(pointMultiplier);
        return this;
    }

    public void setPointMultiplier(BigDecimal pointMultiplier) {
        this.pointMultiplier = pointMultiplier;
    }

    public Integer getEvaluationMonths() {
        return this.evaluationMonths;
    }

    public MembershipTier evaluationMonths(Integer evaluationMonths) {
        this.setEvaluationMonths(evaluationMonths);
        return this;
    }

    public void setEvaluationMonths(Integer evaluationMonths) {
        this.evaluationMonths = evaluationMonths;
    }

    public String getBenefits() {
        return this.benefits;
    }

    public MembershipTier benefits(String benefits) {
        this.setBenefits(benefits);
        return this;
    }

    public void setBenefits(String benefits) {
        this.benefits = benefits;
    }

    public Boolean getIsActive() {
        return this.isActive;
    }

    public MembershipTier isActive(Boolean isActive) {
        this.setIsActive(isActive);
        return this;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }

    public Long getVersion() {
        return this.version;
    }

    public MembershipTier version(Long version) {
        this.setVersion(version);
        return this;
    }

    public void setVersion(Long version) {
        this.version = version;
    }

    // jhipster-needle-entity-add-getters-setters - JHipster will add getters and setters here

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof MembershipTier)) {
            return false;
        }
        return getId() != null && getId().equals(((MembershipTier) o).getId());
    }

    @Override
    public int hashCode() {
        // see https://vladmihalcea.com/how-to-implement-equals-and-hashcode-using-the-jpa-entity-identifier/
        return getClass().hashCode();
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "MembershipTier{" +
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
