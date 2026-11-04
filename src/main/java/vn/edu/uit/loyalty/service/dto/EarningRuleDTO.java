package vn.edu.uit.loyalty.service.dto;

import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;
import lombok.Getter;
import lombok.Setter;
import vn.edu.uit.loyalty.domain.enumeration.RuleStatus;

/**
 * A DTO for the {@link vn.edu.uit.loyalty.domain.EarningRule} entity.
 */
@Getter
@Setter
@SuppressWarnings("common-java:DuplicatedBlocks")
public class EarningRuleDTO implements Serializable {

    private Long id;

    @NotNull
    private String name;

    @NotNull
    @Positive
    private BigDecimal amountPerPoint;

    private LocalTime timeFrom;

    private LocalTime timeTo;

    @NotNull
    private LocalDate validFrom;

    @NotNull
    private LocalDate validTo;

    @NotNull
    private RuleStatus status;

    private Long version;

    private ProductCategoryDTO category;

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof EarningRuleDTO)) {
            return false;
        }

        EarningRuleDTO earningRuleDTO = (EarningRuleDTO) o;
        if (this.id == null) {
            return false;
        }
        return Objects.equals(this.id, earningRuleDTO.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "EarningRuleDTO{" +
            "id=" + getId() +
            ", name='" + getName() + "'" +
            ", amountPerPoint=" + getAmountPerPoint() +
            ", timeFrom='" + getTimeFrom() + "'" +
            ", timeTo='" + getTimeTo() + "'" +
            ", validFrom='" + getValidFrom() + "'" +
            ", validTo='" + getValidTo() + "'" +
            ", status='" + getStatus() + "'" +
            ", version=" + getVersion() +
            ", category=" + getCategory() +
            "}";
    }
}
