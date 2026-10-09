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
import vn.edu.uit.loyalty.domain.enumeration.InvoiceStatus;

/**
 * A Invoice.
 */
@Entity
@Table(name = "invoice")
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
@Getter
@Setter
@SuppressWarnings("common-java:DuplicatedBlocks")
public class Invoice implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "sequenceGenerator")
    @SequenceGenerator(name = "sequenceGenerator")
    @Column(name = "id")
    private Long id;

    @NotNull
    @Column(name = "invoice_no", nullable = false, unique = true)
    private String invoiceNo;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private InvoiceStatus status;

    @NotNull
    @Column(name = "gross_total", precision = 21, scale = 2, nullable = false)
    private BigDecimal grossTotal;

    @Column(name = "discount_amount", precision = 21, scale = 2)
    private BigDecimal discountAmount;

    @NotNull
    @Column(name = "total", precision = 21, scale = 2, nullable = false)
    private BigDecimal total;

    @Column(name = "multiplier_snapshot", precision = 21, scale = 2)
    private BigDecimal multiplierSnapshot;

    @NotNull
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "paid_at")
    private Instant paidAt;

    @ManyToOne(optional = false)
    @NotNull
    @JsonIgnoreProperties(value = { "user", "tier", "wallet" }, allowSetters = true)
    private Member member;

    @ManyToOne(optional = false)
    @NotNull
    private Store store;

    @ManyToOne(optional = false)
    @NotNull
    @JsonIgnoreProperties(value = { "store", "member" }, allowSetters = true)
    private UserAccount cashier;

    // jhipster-needle-entity-add-field - JHipster will add fields here

    public Invoice id(Long id) {
        this.setId(id);
        return this;
    }

    public Invoice invoiceNo(String invoiceNo) {
        this.setInvoiceNo(invoiceNo);
        return this;
    }

    public Invoice status(InvoiceStatus status) {
        this.setStatus(status);
        return this;
    }

    public Invoice grossTotal(BigDecimal grossTotal) {
        this.setGrossTotal(grossTotal);
        return this;
    }

    public Invoice discountAmount(BigDecimal discountAmount) {
        this.setDiscountAmount(discountAmount);
        return this;
    }

    public Invoice total(BigDecimal total) {
        this.setTotal(total);
        return this;
    }

    public Invoice multiplierSnapshot(BigDecimal multiplierSnapshot) {
        this.setMultiplierSnapshot(multiplierSnapshot);
        return this;
    }

    public Invoice createdAt(Instant createdAt) {
        this.setCreatedAt(createdAt);
        return this;
    }

    public Invoice paidAt(Instant paidAt) {
        this.setPaidAt(paidAt);
        return this;
    }

    public Invoice member(Member member) {
        this.setMember(member);
        return this;
    }

    public Invoice store(Store store) {
        this.setStore(store);
        return this;
    }

    public Invoice cashier(UserAccount userAccount) {
        this.setCashier(userAccount);
        return this;
    }

    // jhipster-needle-entity-add-getters-setters - JHipster will add getters and setters here

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Invoice)) {
            return false;
        }
        return getId() != null && getId().equals(((Invoice) o).getId());
    }

    @Override
    public int hashCode() {
        // see https://vladmihalcea.com/how-to-implement-equals-and-hashcode-using-the-jpa-entity-identifier/
        return getClass().hashCode();
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "Invoice{" +
            "id=" + getId() +
            ", invoiceNo='" + getInvoiceNo() + "'" +
            ", status='" + getStatus() + "'" +
            ", grossTotal=" + getGrossTotal() +
            ", discountAmount=" + getDiscountAmount() +
            ", total=" + getTotal() +
            ", multiplierSnapshot=" + getMultiplierSnapshot() +
            ", createdAt='" + getCreatedAt() + "'" +
            ", paidAt='" + getPaidAt() + "'" +
            "}";
    }
}
