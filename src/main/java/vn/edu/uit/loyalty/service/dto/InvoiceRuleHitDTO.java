package vn.edu.uit.loyalty.service.dto;

import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Objects;
import lombok.Getter;
import lombok.Setter;
import vn.edu.uit.loyalty.service.dto.response.InvoiceResponseDTO;

/**
 * A DTO for the {@link vn.edu.uit.loyalty.domain.InvoiceRuleHit} entity.
 */
@Getter
@Setter
@SuppressWarnings("common-java:DuplicatedBlocks")
public class InvoiceRuleHitDTO implements Serializable {

    private Long id;

    @NotNull
    private BigDecimal matchedAmount;

    @NotNull
    private BigDecimal rawPoints;

    @NotNull
    private InvoiceResponseDTO invoice;

    @NotNull
    private EarningRuleDTO rule;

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
