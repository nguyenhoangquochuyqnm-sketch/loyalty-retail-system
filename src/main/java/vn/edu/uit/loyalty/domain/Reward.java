package vn.edu.uit.loyalty.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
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

    public Long getId() {
        return this.id;
    }

    public Reward id(Long id) {
        this.setId(id);
        return this;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return this.name;
    }

    public Reward name(String name) {
        this.setName(name);
        return this;
    }

    public void setName(String name) {
        this.name = name;
    }

    public DiscountType getDiscountType() {
        return this.discountType;
    }

    public Reward discountType(DiscountType discountType) {
        this.setDiscountType(discountType);
        return this;
    }

    public void setDiscountType(DiscountType discountType) {
        this.discountType = discountType;
    }

    public BigDecimal getDiscountValue() {
        return this.discountValue;
    }

    public Reward discountValue(BigDecimal discountValue) {
        this.setDiscountValue(discountValue);
        return this;
    }

    public void setDiscountValue(BigDecimal discountValue) {
        this.discountValue = discountValue;
    }

    public BigDecimal getMinInvoiceAmount() {
        return this.minInvoiceAmount;
    }

    public Reward minInvoiceAmount(BigDecimal minInvoiceAmount) {
        this.setMinInvoiceAmount(minInvoiceAmount);
        return this;
    }

    public void setMinInvoiceAmount(BigDecimal minInvoiceAmount) {
        this.minInvoiceAmount = minInvoiceAmount;
    }

    public Integer getPointsRequired() {
        return this.pointsRequired;
    }

    public Reward pointsRequired(Integer pointsRequired) {
        this.setPointsRequired(pointsRequired);
        return this;
    }

    public void setPointsRequired(Integer pointsRequired) {
        this.pointsRequired = pointsRequired;
    }

    public Integer getStockQuantity() {
        return this.stockQuantity;
    }

    public Reward stockQuantity(Integer stockQuantity) {
        this.setStockQuantity(stockQuantity);
        return this;
    }

    public void setStockQuantity(Integer stockQuantity) {
        this.stockQuantity = stockQuantity;
    }

    public Integer getValidityDays() {
        return this.validityDays;
    }

    public Reward validityDays(Integer validityDays) {
        this.setValidityDays(validityDays);
        return this;
    }

    public void setValidityDays(Integer validityDays) {
        this.validityDays = validityDays;
    }

    public RewardStatus getStatus() {
        return this.status;
    }

    public Reward status(RewardStatus status) {
        this.setStatus(status);
        return this;
    }

    public void setStatus(RewardStatus status) {
        this.status = status;
    }

    public Long getVersion() {
        return this.version;
    }

    public Reward version(Long version) {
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
