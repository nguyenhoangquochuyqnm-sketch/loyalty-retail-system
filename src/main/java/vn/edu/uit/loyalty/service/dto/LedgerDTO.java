package vn.edu.uit.loyalty.service.dto;

import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;
import vn.edu.uit.loyalty.domain.enumeration.LedgerEntryType;

/**
 * A DTO for the {@link vn.edu.uit.loyalty.domain.Ledger} entity.
 */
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

    private InvoiceDTO invoice;

    private VoucherDTO voucher;

    private LedgerDTO referenceLedger;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LedgerEntryType getEntryType() {
        return entryType;
    }

    public void setEntryType(LedgerEntryType entryType) {
        this.entryType = entryType;
    }

    public Integer getPointsDelta() {
        return pointsDelta;
    }

    public void setPointsDelta(Integer pointsDelta) {
        this.pointsDelta = pointsDelta;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public WalletDTO getWallet() {
        return wallet;
    }

    public void setWallet(WalletDTO wallet) {
        this.wallet = wallet;
    }

    public InvoiceDTO getInvoice() {
        return invoice;
    }

    public void setInvoice(InvoiceDTO invoice) {
        this.invoice = invoice;
    }

    public VoucherDTO getVoucher() {
        return voucher;
    }

    public void setVoucher(VoucherDTO voucher) {
        this.voucher = voucher;
    }

    public LedgerDTO getReferenceLedger() {
        return referenceLedger;
    }

    public void setReferenceLedger(LedgerDTO referenceLedger) {
        this.referenceLedger = referenceLedger;
    }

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
