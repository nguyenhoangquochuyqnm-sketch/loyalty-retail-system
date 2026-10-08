package vn.edu.uit.loyalty.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.io.Serial;
import java.io.Serializable;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;

/**
 * A LedgerAllocation.
 */
@Entity
@Table(name = "ledger_allocation")
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
@SuppressWarnings("common-java:DuplicatedBlocks")
public class LedgerAllocation implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "sequenceGenerator")
    @SequenceGenerator(name = "sequenceGenerator")
    @Column(name = "id")
    private Long id;

    @NotNull
    @Column(name = "points", nullable = false)
    private Integer points;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonIgnoreProperties(value = { "wallet", "invoice", "voucher", "referenceLedger" }, allowSetters = true)
    private Ledger spendLedger;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonIgnoreProperties(value = { "wallet", "invoice", "voucher", "referenceLedger" }, allowSetters = true)
    private Ledger earnLedger;

    // jhipster-needle-entity-add-field - JHipster will add fields here

    public Long getId() {
        return this.id;
    }

    public LedgerAllocation id(Long id) {
        this.setId(id);
        return this;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Integer getPoints() {
        return this.points;
    }

    public LedgerAllocation points(Integer points) {
        this.setPoints(points);
        return this;
    }

    public void setPoints(Integer points) {
        this.points = points;
    }

    public Ledger getSpendLedger() {
        return this.spendLedger;
    }

    public void setSpendLedger(Ledger ledger) {
        this.spendLedger = ledger;
    }

    public LedgerAllocation spendLedger(Ledger ledger) {
        this.setSpendLedger(ledger);
        return this;
    }

    public Ledger getEarnLedger() {
        return this.earnLedger;
    }

    public void setEarnLedger(Ledger ledger) {
        this.earnLedger = ledger;
    }

    public LedgerAllocation earnLedger(Ledger ledger) {
        this.setEarnLedger(ledger);
        return this;
    }

    // jhipster-needle-entity-add-getters-setters - JHipster will add getters and setters here

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof LedgerAllocation)) {
            return false;
        }
        return getId() != null && getId().equals(((LedgerAllocation) o).getId());
    }

    @Override
    public int hashCode() {
        // see https://vladmihalcea.com/how-to-implement-equals-and-hashcode-using-the-jpa-entity-identifier/
        return getClass().hashCode();
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "LedgerAllocation{" +
            "id=" + getId() +
            ", points=" + getPoints() +
            "}";
    }
}
