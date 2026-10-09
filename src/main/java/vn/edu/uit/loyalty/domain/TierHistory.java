package vn.edu.uit.loyalty.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;
import vn.edu.uit.loyalty.domain.enumeration.TierChangeReason;

/**
 * A TierHistory.
 */
@Entity
@Table(name = "tier_history")
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
@Getter
@Setter
@SuppressWarnings("common-java:DuplicatedBlocks")
public class TierHistory implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "sequenceGenerator")
    @SequenceGenerator(name = "sequenceGenerator")
    @Column(name = "id")
    private Long id;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "reason", nullable = false)
    private TierChangeReason reason;

    @NotNull
    @Column(name = "period_spending", precision = 21, scale = 2, nullable = false)
    private BigDecimal periodSpending;

    @NotNull
    @Column(name = "changed_at", nullable = false)
    private Instant changedAt;

    @ManyToOne(optional = false)
    @NotNull
    @JsonIgnoreProperties(value = { "user", "tier", "wallet" }, allowSetters = true)
    private Member member;

    @ManyToOne(fetch = FetchType.LAZY)
    private MembershipTier fromTier;

    @ManyToOne(optional = false)
    @NotNull
    private MembershipTier toTier;

    // jhipster-needle-entity-add-field - JHipster will add fields here

    public TierHistory id(Long id) {
        this.setId(id);
        return this;
    }

    public TierHistory reason(TierChangeReason reason) {
        this.setReason(reason);
        return this;
    }

    public TierHistory periodSpending(BigDecimal periodSpending) {
        this.setPeriodSpending(periodSpending);
        return this;
    }

    public TierHistory changedAt(Instant changedAt) {
        this.setChangedAt(changedAt);
        return this;
    }

    public TierHistory member(Member member) {
        this.setMember(member);
        return this;
    }

    public TierHistory fromTier(MembershipTier membershipTier) {
        this.setFromTier(membershipTier);
        return this;
    }

    public TierHistory toTier(MembershipTier membershipTier) {
        this.setToTier(membershipTier);
        return this;
    }

    // jhipster-needle-entity-add-getters-setters - JHipster will add getters and setters here

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof TierHistory)) {
            return false;
        }
        return getId() != null && getId().equals(((TierHistory) o).getId());
    }

    @Override
    public int hashCode() {
        // see https://vladmihalcea.com/how-to-implement-equals-and-hashcode-using-the-jpa-entity-identifier/
        return getClass().hashCode();
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "TierHistory{" +
            "id=" + getId() +
            ", reason='" + getReason() + "'" +
            ", periodSpending=" + getPeriodSpending() +
            ", changedAt='" + getChangedAt() + "'" +
            "}";
    }
}
