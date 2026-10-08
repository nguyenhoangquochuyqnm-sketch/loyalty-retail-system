package vn.edu.uit.loyalty.service.dto;

import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;
import vn.edu.uit.loyalty.domain.enumeration.RuleStatus;

/**
 * A DTO for the {@link vn.edu.uit.loyalty.domain.EarningRule} entity.
 */
@SuppressWarnings("common-java:DuplicatedBlocks")
public class EarningRuleDTO implements Serializable {

    private Long id;

    @NotNull
    private String name;

    @NotNull
    private BigDecimal amountPerPoint;

    private LocalTime timeFrom;

    private LocalTime timeTo;

    private LocalDate validFrom;

    private LocalDate validTo;

    @NotNull
    private RuleStatus status;

    private Long version;

    private ProductCategoryDTO category;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public BigDecimal getAmountPerPoint() {
        return amountPerPoint;
    }

    public void setAmountPerPoint(BigDecimal amountPerPoint) {
        this.amountPerPoint = amountPerPoint;
    }

    public LocalTime getTimeFrom() {
        return timeFrom;
    }

    public void setTimeFrom(LocalTime timeFrom) {
        this.timeFrom = timeFrom;
    }

    public LocalTime getTimeTo() {
        return timeTo;
    }

    public void setTimeTo(LocalTime timeTo) {
        this.timeTo = timeTo;
    }

    public LocalDate getValidFrom() {
        return validFrom;
    }

    public void setValidFrom(LocalDate validFrom) {
        this.validFrom = validFrom;
    }

    public LocalDate getValidTo() {
        return validTo;
    }

    public void setValidTo(LocalDate validTo) {
        this.validTo = validTo;
    }

    public RuleStatus getStatus() {
        return status;
    }

    public void setStatus(RuleStatus status) {
        this.status = status;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }

    public ProductCategoryDTO getCategory() {
        return category;
    }

    public void setCategory(ProductCategoryDTO category) {
        this.category = category;
    }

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
