package vn.edu.uit.loyalty.service.dto;

import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.util.Objects;
import lombok.Getter;
import lombok.Setter;

/**
 * A DTO for the {@link vn.edu.uit.loyalty.domain.LedgerAllocation} entity.
 */
@Getter
@Setter
@SuppressWarnings("common-java:DuplicatedBlocks")
public class LedgerAllocationDTO implements Serializable {

    private Long id;

    @NotNull
    private Integer points;

    private LedgerDTO spendLedger;

    private LedgerDTO earnLedger;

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
