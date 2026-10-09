package vn.edu.uit.loyalty.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;
import vn.edu.uit.loyalty.domain.enumeration.DiscountType;
import vn.edu.uit.loyalty.domain.enumeration.VoucherStatus;

/**
 * A Voucher.
 */
@Entity
@Table(name = "voucher")
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
@Getter
@Setter
@SuppressWarnings("common-java:DuplicatedBlocks")
public class Voucher implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "sequenceGenerator")
    @SequenceGenerator(name = "sequenceGenerator")
    @Column(name = "id")
    private Long id;

    @NotNull
    @Column(name = "code", nullable = false, unique = true)
    private UUID code;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "discount_type", nullable = false)
    private DiscountType discountType;

    @NotNull
    @Column(name = "discount_value", precision = 21, scale = 2, nullable = false)
    private BigDecimal discountValue;

    @Column(name = "min_invoice_amount", precision = 21, scale = 2)
    private BigDecimal minInvoiceAmount;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private VoucherStatus status;

    @NotNull
    @Column(name = "issued_at", nullable = false)
    private Instant issuedAt;

    @NotNull
    @Column(name = "expiry_date", nullable = false)
    private Instant expiryDate;

    @Column(name = "idempotency_key")
    private String idempotencyKey;

    @Column(name = "locked_at")
    private Instant lockedAt;

    @Column(name = "lock_expires_at")
    private Instant lockExpiresAt;

    @Column(name = "used_at")
    private Instant usedAt;

    @ManyToOne(optional = false)
    @NotNull
    private Reward reward;

    @ManyToOne(optional = false)
    @NotNull
    @JsonIgnoreProperties(value = { "user", "tier", "wallet" }, allowSetters = true)
    private Member member;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonIgnoreProperties(value = { "member", "store", "cashier" }, allowSetters = true)
    private Invoice invoice;

    @ManyToOne(fetch = FetchType.LAZY)
    @JsonIgnoreProperties(value = { "store", "member" }, allowSetters = true)
    private UserAccount cancelledBy;

    // jhipster-needle-entity-add-field - JHipster will add fields here

    public Voucher id(Long id) {
        this.setId(id);
        return this;
    }

    public Voucher code(UUID code) {
        this.setCode(code);
        return this;
    }

    public Voucher discountType(DiscountType discountType) {
        this.setDiscountType(discountType);
        return this;
    }

    public Voucher discountValue(BigDecimal discountValue) {
        this.setDiscountValue(discountValue);
        return this;
    }

    public Voucher minInvoiceAmount(BigDecimal minInvoiceAmount) {
        this.setMinInvoiceAmount(minInvoiceAmount);
        return this;
    }

    public Voucher status(VoucherStatus status) {
        this.setStatus(status);
        return this;
    }

    public Voucher issuedAt(Instant issuedAt) {
        this.setIssuedAt(issuedAt);
        return this;
    }

    public Voucher expiryDate(Instant expiryDate) {
        this.setExpiryDate(expiryDate);
        return this;
    }

    public Voucher idempotencyKey(String idempotencyKey) {
        this.setIdempotencyKey(idempotencyKey);
        return this;
    }

    public Voucher lockedAt(Instant lockedAt) {
        this.setLockedAt(lockedAt);
        return this;
    }

    public Voucher lockExpiresAt(Instant lockExpiresAt) {
        this.setLockExpiresAt(lockExpiresAt);
        return this;
    }

    public Voucher usedAt(Instant usedAt) {
        this.setUsedAt(usedAt);
        return this;
    }

    public Voucher reward(Reward reward) {
        this.setReward(reward);
        return this;
    }

    public Voucher member(Member member) {
        this.setMember(member);
        return this;
    }

    public Voucher invoice(Invoice invoice) {
        this.setInvoice(invoice);
        return this;
    }

    public Voucher cancelledBy(UserAccount userAccount) {
        this.setCancelledBy(userAccount);
        return this;
    }

    // jhipster-needle-entity-add-getters-setters - JHipster will add getters and setters here

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Voucher)) {
            return false;
        }
        return getId() != null && getId().equals(((Voucher) o).getId());
    }

    @Override
    public int hashCode() {
        // see https://vladmihalcea.com/how-to-implement-equals-and-hashcode-using-the-jpa-entity-identifier/
        return getClass().hashCode();
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "Voucher{" +
            "id=" + getId() +
            ", code='" + getCode() + "'" +
            ", discountType='" + getDiscountType() + "'" +
            ", discountValue=" + getDiscountValue() +
            ", minInvoiceAmount=" + getMinInvoiceAmount() +
            ", status='" + getStatus() + "'" +
            ", issuedAt='" + getIssuedAt() + "'" +
            ", expiryDate='" + getExpiryDate() + "'" +
            ", idempotencyKey='" + getIdempotencyKey() + "'" +
            ", lockedAt='" + getLockedAt() + "'" +
            ", lockExpiresAt='" + getLockExpiresAt() + "'" +
            ", usedAt='" + getUsedAt() + "'" +
            "}";
    }
}
