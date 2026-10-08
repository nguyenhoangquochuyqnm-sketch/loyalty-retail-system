package vn.edu.uit.loyalty.service.dto;

import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.util.Objects;

/**
 * A DTO for the {@link vn.edu.uit.loyalty.domain.LedgerAllocation} entity.
 */
@SuppressWarnings("common-java:DuplicatedBlocks")
public class LedgerAllocationDTO implements Serializable {

    private Long id;

    @NotNull
    private Integer points;

    private LedgerDTO spendLedger;

    private LedgerDTO earnLedger;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Integer getPoints() {
        return points;
    }

    public void setPoints(Integer points) {
        this.points = points;
    }

    public LedgerDTO getSpendLedger() {
        return spendLedger;
    }

    public void setSpendLedger(LedgerDTO spendLedger) {
        this.spendLedger = spendLedger;
    }

    public LedgerDTO getEarnLedger() {
        return earnLedger;
    }

    public void setEarnLedger(LedgerDTO earnLedger) {
        this.earnLedger = earnLedger;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof LedgerAllocationDTO)) {
            return false;
        }

        LedgerAllocationDTO ledgerAllocationDTO = (LedgerAllocationDTO) o;
        if (this.id == null) {
            return false;
        }
        return Objects.equals(this.id, ledgerAllocationDTO.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "LedgerAllocationDTO{" +
            "id=" + getId() +
            ", points=" + getPoints() +
            ", spendLedger=" + getSpendLedger() +
            ", earnLedger=" + getEarnLedger() +
            "}";
    }
}
