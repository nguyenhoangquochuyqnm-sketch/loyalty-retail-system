package vn.edu.uit.loyalty.service.dto;

import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;
import lombok.Getter;
import lombok.Setter;
import vn.edu.uit.loyalty.domain.enumeration.LedgerEntryType;
import vn.edu.uit.loyalty.service.dto.response.InvoiceResponseDTO;

/**
 * A DTO for the {@link vn.edu.uit.loyalty.domain.Ledger} entity.
 */
@Getter
@Setter
@SuppressWarnings("common-java:DuplicatedBlocks")
public class LedgerDTO implements Serializable {

    private Long id;

    @NotNull
    private LedgerEntryType entryType;

    @NotNull
    private Integer pointsDelta;

    private Instant expiresAt;

    @NotNull
    private Instant createdAt;

    @NotNull
    private WalletDTO wallet;

    private InvoiceResponseDTO invoice;

    private VoucherDTO voucher;

    private LedgerDTO referenceLedger;

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof LedgerDTO)) {
            return false;
        }

        LedgerDTO ledgerDTO = (LedgerDTO) o;
        if (this.id == null) {
            return false;
        }
        return Objects.equals(this.id, ledgerDTO.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "LedgerDTO{" +
                "id=" + getId() +
                ", entryType='" + getEntryType() + "'" +
                ", pointsDelta=" + getPointsDelta() +
                ", expiresAt='" + getExpiresAt() + "'" +
                ", createdAt='" + getCreatedAt() + "'" +
                ", wallet=" + getWallet() +
                ", invoice=" + getInvoice() +
                ", voucher=" + getVoucher() +
                ", referenceLedger=" + getReferenceLedger() +
                "}";
    }
}
