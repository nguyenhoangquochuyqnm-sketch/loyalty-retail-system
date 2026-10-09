package vn.edu.uit.loyalty.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;
import vn.edu.uit.loyalty.domain.enumeration.RuleStatus;

/**
 * A EarningRule.
 */
@Entity
@Table(name = "earning_rule")
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
@Getter
@Setter
@SuppressWarnings("common-java:DuplicatedBlocks")
public class EarningRule implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "sequenceGenerator")
    @SequenceGenerator(name = "sequenceGenerator")
    @Column(name = "id")
    private Long id;

    @NotNull
    @Column(name = "name", nullable = false)
    private String name;

    @NotNull
    @Column(name = "amount_per_point", precision = 21, scale = 2, nullable = false)
    private BigDecimal amountPerPoint;

    @Column(name = "time_from")
    private LocalTime timeFrom;

    @Column(name = "time_to")
    private LocalTime timeTo;

    @Column(name = "valid_from")
    private LocalDate validFrom;

    @Column(name = "valid_to")
    private LocalDate validTo;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private RuleStatus status;

    @Column(name = "version")
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY)
    private ProductCategory category;

    // jhipster-needle-entity-add-field - JHipster will add fields here

    public EarningRule id(Long id) {
        this.setId(id);
        return this;
    }

    public EarningRule name(String name) {
        this.setName(name);
        return this;
    }

    public EarningRule amountPerPoint(BigDecimal amountPerPoint) {
        this.setAmountPerPoint(amountPerPoint);
        return this;
    }

    public EarningRule timeFrom(LocalTime timeFrom) {
        this.setTimeFrom(timeFrom);
        return this;
    }

    public EarningRule timeTo(LocalTime timeTo) {
        this.setTimeTo(timeTo);
        return this;
    }

    public EarningRule validFrom(LocalDate validFrom) {
        this.setValidFrom(validFrom);
        return this;
    }

    public EarningRule validTo(LocalDate validTo) {
        this.setValidTo(validTo);
        return this;
    }

    public EarningRule status(RuleStatus status) {
        this.setStatus(status);
        return this;
    }

    public EarningRule version(Long version) {
        this.setVersion(version);
        return this;
    }

    public EarningRule category(ProductCategory productCategory) {
        this.setCategory(productCategory);
        return this;
    }

    // jhipster-needle-entity-add-getters-setters - JHipster will add getters and setters here

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof EarningRule)) {
            return false;
        }
        return getId() != null && getId().equals(((EarningRule) o).getId());
    }

    @Override
    public int hashCode() {
        // see https://vladmihalcea.com/how-to-implement-equals-and-hashcode-using-the-jpa-entity-identifier/
        return getClass().hashCode();
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "EarningRule{" +
            "id=" + getId() +
            ", name='" + getName() + "'" +
            ", amountPerPoint=" + getAmountPerPoint() +
            ", timeFrom='" + getTimeFrom() + "'" +
            ", timeTo='" + getTimeTo() + "'" +
            ", validFrom='" + getValidFrom() + "'" +
            ", validTo='" + getValidTo() + "'" +
            ", status='" + getStatus() + "'" +
            ", version=" + getVersion() +
            "}";
    }
}
