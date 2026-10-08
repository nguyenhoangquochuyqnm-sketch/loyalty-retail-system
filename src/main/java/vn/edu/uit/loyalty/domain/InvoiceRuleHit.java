package vn.edu.uit.loyalty.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;

/**
 * A InvoiceRuleHit.
 */
@Entity
@Table(name = "invoice_rule_hit")
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
@SuppressWarnings("common-java:DuplicatedBlocks")
public class InvoiceRuleHit implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "sequenceGenerator")
    @SequenceGenerator(name = "sequenceGenerator")
    @Column(name = "id")
    private Long id;

    @NotNull
    @Column(name = "matched_amount", precision = 21, scale = 2, nullable = false)
    private BigDecimal matchedAmount;

    @NotNull
    @Column(name = "raw_points", precision = 21, scale = 2, nullable = false)
    private BigDecimal rawPoints;

    @ManyToOne(optional = false)
    @NotNull
    @JsonIgnoreProperties(value = { "member", "store", "cashier" }, allowSetters = true)
    private Invoice invoice;

    @ManyToOne(optional = false)
    @NotNull
    @JsonIgnoreProperties(value = { "category" }, allowSetters = true)
    private EarningRule rule;

    // jhipster-needle-entity-add-field - JHipster will add fields here

    public Long getId() {
        return this.id;
    }

    public InvoiceRuleHit id(Long id) {
        this.setId(id);
        return this;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public BigDecimal getMatchedAmount() {
        return this.matchedAmount;
    }

    public InvoiceRuleHit matchedAmount(BigDecimal matchedAmount) {
        this.setMatchedAmount(matchedAmount);
        return this;
    }

    public void setMatchedAmount(BigDecimal matchedAmount) {
        this.matchedAmount = matchedAmount;
    }

    public BigDecimal getRawPoints() {
        return this.rawPoints;
    }

    public InvoiceRuleHit rawPoints(BigDecimal rawPoints) {
        this.setRawPoints(rawPoints);
        return this;
    }

    public void setRawPoints(BigDecimal rawPoints) {
        this.rawPoints = rawPoints;
    }

    public Invoice getInvoice() {
        return this.invoice;
    }

    public void setInvoice(Invoice invoice) {
        this.invoice = invoice;
    }

    public InvoiceRuleHit invoice(Invoice invoice) {
        this.setInvoice(invoice);
        return this;
    }

    public EarningRule getRule() {
        return this.rule;
    }

    public void setRule(EarningRule earningRule) {
        this.rule = earningRule;
    }

    public InvoiceRuleHit rule(EarningRule earningRule) {
        this.setRule(earningRule);
        return this;
    }

    // jhipster-needle-entity-add-getters-setters - JHipster will add getters and setters here

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof InvoiceRuleHit)) {
            return false;
        }
        return getId() != null && getId().equals(((InvoiceRuleHit) o).getId());
    }

    @Override
    public int hashCode() {
        // see https://vladmihalcea.com/how-to-implement-equals-and-hashcode-using-the-jpa-entity-identifier/
        return getClass().hashCode();
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "InvoiceRuleHit{" +
            "id=" + getId() +
            ", matchedAmount=" + getMatchedAmount() +
            ", rawPoints=" + getRawPoints() +
            "}";
    }
}
