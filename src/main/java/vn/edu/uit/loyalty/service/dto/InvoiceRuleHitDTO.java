package vn.edu.uit.loyalty.service.dto;

import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Objects;

/**
 * A DTO for the {@link vn.edu.uit.loyalty.domain.InvoiceRuleHit} entity.
 */
@SuppressWarnings("common-java:DuplicatedBlocks")
public class InvoiceRuleHitDTO implements Serializable {

    private Long id;

    @NotNull
    private BigDecimal matchedAmount;

    @NotNull
    private BigDecimal rawPoints;

    @NotNull
    private InvoiceDTO invoice;

    @NotNull
    private EarningRuleDTO rule;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public BigDecimal getMatchedAmount() {
        return matchedAmount;
    }

    public void setMatchedAmount(BigDecimal matchedAmount) {
        this.matchedAmount = matchedAmount;
    }

    public BigDecimal getRawPoints() {
        return rawPoints;
    }

    public void setRawPoints(BigDecimal rawPoints) {
        this.rawPoints = rawPoints;
    }

    public InvoiceDTO getInvoice() {
        return invoice;
    }

    public void setInvoice(InvoiceDTO invoice) {
        this.invoice = invoice;
    }

    public EarningRuleDTO getRule() {
        return rule;
    }

    public void setRule(EarningRuleDTO rule) {
        this.rule = rule;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof InvoiceRuleHitDTO)) {
            return false;
        }

        InvoiceRuleHitDTO invoiceRuleHitDTO = (InvoiceRuleHitDTO) o;
        if (this.id == null) {
            return false;
        }
        return Objects.equals(this.id, invoiceRuleHitDTO.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "InvoiceRuleHitDTO{" +
            "id=" + getId() +
            ", matchedAmount=" + getMatchedAmount() +
            ", rawPoints=" + getRawPoints() +
            ", invoice=" + getInvoice() +
            ", rule=" + getRule() +
            "}";
    }
}
