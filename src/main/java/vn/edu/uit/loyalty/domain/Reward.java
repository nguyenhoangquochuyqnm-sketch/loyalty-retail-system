package vn.edu.uit.loyalty.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;
import vn.edu.uit.loyalty.domain.enumeration.DiscountType;
import vn.edu.uit.loyalty.domain.enumeration.RewardStatus;

/**
 * A Reward.
 */
@Entity
@Table(name = "reward")
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
@Getter
@Setter
@SuppressWarnings("common-java:DuplicatedBlocks")
public class Reward implements Serializable {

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

    @Column(name = "description")
    private String description;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "discount_type", nullable = false)
    private DiscountType discountType;

    @NotNull
    @Column(name = "discount_value", precision = 21, scale = 2, nullable = false)
    private BigDecimal discountValue;

    @Column(name = "min_invoice_amount", precision = 21, scale = 2)
    private BigDecimal minInvoiceAmount;

    @NotNull
    @Column(name = "points_required", nullable = false)
    private Integer pointsRequired;

    @NotNull
    @Column(name = "stock_quantity", nullable = false)
    private Integer stockQuantity;

    @NotNull
    @Column(name = "validity_days", nullable = false)
    private Integer validityDays;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private RewardStatus status;

    @Column(name = "version")
    private Long version;

    // jhipster-needle-entity-add-field - JHipster will add fields here

    public Reward id(Long id) {
        this.setId(id);
        return this;
    }

    public Reward name(String name) {
        this.setName(name);
        return this;
    }

    public Reward description(String description) {
        this.setDescription(description);
        return this;
    }

    public Reward discountType(DiscountType discountType) {
        this.setDiscountType(discountType);
        return this;
    }

    public Reward discountValue(BigDecimal discountValue) {
        this.setDiscountValue(discountValue);
        return this;
    }

    public Reward minInvoiceAmount(BigDecimal minInvoiceAmount) {
        this.setMinInvoiceAmount(minInvoiceAmount);
        return this;
    }

    public Reward pointsRequired(Integer pointsRequired) {
        this.setPointsRequired(pointsRequired);
        return this;
    }

    public Reward stockQuantity(Integer stockQuantity) {
        this.setStockQuantity(stockQuantity);
        return this;
    }

    public Reward validityDays(Integer validityDays) {
        this.setValidityDays(validityDays);
        return this;
    }

    public Reward status(RewardStatus status) {
        this.setStatus(status);
        return this;
    }

    public Reward version(Long version) {
        this.setVersion(version);
        return this;
    }

    // jhipster-needle-entity-add-getters-setters - JHipster will add getters and setters here

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Reward)) {
            return false;
        }
        return getId() != null && getId().equals(((Reward) o).getId());
    }

    @Override
    public int hashCode() {
        // see https://vladmihalcea.com/how-to-implement-equals-and-hashcode-using-the-jpa-entity-identifier/
        return getClass().hashCode();
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "Reward{" +
            "id=" + getId() +
            ", name='" + getName() + "'" +
            ", description='" + getDescription() + "'" +
            ", discountType='" + getDiscountType() + "'" +
            ", discountValue=" + getDiscountValue() +
            ", minInvoiceAmount=" + getMinInvoiceAmount() +
            ", pointsRequired=" + getPointsRequired() +
            ", stockQuantity=" + getStockQuantity() +
            ", validityDays=" + getValidityDays() +
            ", status='" + getStatus() + "'" +
            ", version=" + getVersion() +
            "}";
    }
}
