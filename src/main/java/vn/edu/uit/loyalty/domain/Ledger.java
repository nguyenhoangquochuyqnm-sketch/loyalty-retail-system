package vn.edu.uit.loyalty.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.io.Serial;
import java.io.Serializable;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;
import vn.edu.uit.loyalty.domain.enumeration.LedgerEntryType;

/**
 * A Ledger.
 */
@Entity
@Table(name = "ledger")
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
@Getter
@Setter
@SuppressWarnings("common-java:DuplicatedBlocks")
public class Ledger implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "sequenceGenerator")
    @SequenceGenerator(name = "sequenceGenerator")
    @Column(name = "id")
    private Long id;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "entry_type", nullable = false)
    private LedgerEntryType entryType;

    @NotNull
    @Column(name = "points_delta", nullable = false)
    private Integer pointsDelta;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @NotNull
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @ManyToOne(optional = false)
    @NotNull
    @JsonIgnoreProperties(value = { "member" }, allowSetters = true)
    private Wallet wallet;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonIgnoreProperties(value = { "member", "store", "cashier" }, allowSetters = true)
    private Invoice invoice;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonIgnoreProperties(value = { "reward", "member", "invoice", "cancelledBy" }, allowSetters = true)
    private Voucher voucher;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonIgnoreProperties(value = { "wallet", "invoice", "voucher", "referenceLedger" }, allowSetters = true)
    private Ledger referenceLedger;

    // jhipster-needle-entity-add-field - JHipster will add fields here

    public Ledger id(Long id) {
        this.setId(id);
        return this;
    }

    public Ledger entryType(LedgerEntryType entryType) {
        this.setEntryType(entryType);
        return this;
    }

    public Ledger pointsDelta(Integer pointsDelta) {
        this.setPointsDelta(pointsDelta);
        return this;
    }

    public Ledger expiresAt(Instant expiresAt) {
        this.setExpiresAt(expiresAt);
        return this;
    }

    public Ledger createdAt(Instant createdAt) {
        this.setCreatedAt(createdAt);
        return this;
    }

    public Ledger wallet(Wallet wallet) {
        this.setWallet(wallet);
        return this;
    }

    public Ledger invoice(Invoice invoice) {
        this.setInvoice(invoice);
        return this;
    }

    public Ledger voucher(Voucher voucher) {
        this.setVoucher(voucher);
        return this;
    }

    public Ledger referenceLedger(Ledger ledger) {
        this.setReferenceLedger(ledger);
        return this;
    }

    // jhipster-needle-entity-add-getters-setters - JHipster will add getters and setters here

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Ledger)) {
            return false;
        }
        return getId() != null && getId().equals(((Ledger) o).getId());
    }

    @Override
    public int hashCode() {
        // see https://vladmihalcea.com/how-to-implement-equals-and-hashcode-using-the-jpa-entity-identifier/
        return getClass().hashCode();
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "Ledger{" +
            "id=" + getId() +
            ", entryType='" + getEntryType() + "'" +
            ", pointsDelta=" + getPointsDelta() +
            ", expiresAt='" + getExpiresAt() + "'" +
            ", createdAt='" + getCreatedAt() + "'" +
            "}";
    }
}
