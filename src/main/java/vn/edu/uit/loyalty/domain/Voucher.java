package vn.edu.uit.loyalty.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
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

    public Long getId() {
        return this.id;
    }

    public Voucher id(Long id) {
        this.setId(id);
        return this;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public UUID getCode() {
        return this.code;
    }

    public Voucher code(UUID code) {
        this.setCode(code);
        return this;
    }

    public void setCode(UUID code) {
        this.code = code;
    }

    public DiscountType getDiscountType() {
        return this.discountType;
    }

    public Voucher discountType(DiscountType discountType) {
        this.setDiscountType(discountType);
        return this;
    }

    public void setDiscountType(DiscountType discountType) {
        this.discountType = discountType;
    }

    public BigDecimal getDiscountValue() {
        return this.discountValue;
    }

    public Voucher discountValue(BigDecimal discountValue) {
        this.setDiscountValue(discountValue);
        return this;
    }

    public void setDiscountValue(BigDecimal discountValue) {
        this.discountValue = discountValue;
    }

    public BigDecimal getMinInvoiceAmount() {
        return this.minInvoiceAmount;
    }

    public Voucher minInvoiceAmount(BigDecimal minInvoiceAmount) {
        this.setMinInvoiceAmount(minInvoiceAmount);
        return this;
    }

    public void setMinInvoiceAmount(BigDecimal minInvoiceAmount) {
        this.minInvoiceAmount = minInvoiceAmount;
    }

    public VoucherStatus getStatus() {
        return this.status;
    }

    public Voucher status(VoucherStatus status) {
        this.setStatus(status);
        return this;
    }

    public void setStatus(VoucherStatus status) {
        this.status = status;
    }

    public Instant getIssuedAt() {
        return this.issuedAt;
    }

    public Voucher issuedAt(Instant issuedAt) {
        this.setIssuedAt(issuedAt);
        return this;
    }

    public void setIssuedAt(Instant issuedAt) {
        this.issuedAt = issuedAt;
    }

    public Instant getExpiryDate() {
        return this.expiryDate;
    }

    public Voucher expiryDate(Instant expiryDate) {
        this.setExpiryDate(expiryDate);
        return this;
    }

    public void setExpiryDate(Instant expiryDate) {
        this.expiryDate = expiryDate;
    }

    public String getIdempotencyKey() {
        return this.idempotencyKey;
    }

    public Voucher idempotencyKey(String idempotencyKey) {
        this.setIdempotencyKey(idempotencyKey);
        return this;
    }

    public void setIdempotencyKey(String idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
    }

    public Instant getLockedAt() {
        return this.lockedAt;
    }

    public Voucher lockedAt(Instant lockedAt) {
        this.setLockedAt(lockedAt);
        return this;
    }

    public void setLockedAt(Instant lockedAt) {
        this.lockedAt = lockedAt;
    }

    public Instant getLockExpiresAt() {
        return this.lockExpiresAt;
    }

    public Voucher lockExpiresAt(Instant lockExpiresAt) {
        this.setLockExpiresAt(lockExpiresAt);
        return this;
    }

    public void setLockExpiresAt(Instant lockExpiresAt) {
        this.lockExpiresAt = lockExpiresAt;
    }

    public Instant getUsedAt() {
        return this.usedAt;
    }

    public Voucher usedAt(Instant usedAt) {
        this.setUsedAt(usedAt);
        return this;
    }

    public void setUsedAt(Instant usedAt) {
        this.usedAt = usedAt;
    }

    public Reward getReward() {
        return this.reward;
    }

    public void setReward(Reward reward) {
        this.reward = reward;
    }

    public Voucher reward(Reward reward) {
        this.setReward(reward);
        return this;
    }

    public Member getMember() {
        return this.member;
    }

    public void setMember(Member member) {
        this.member = member;
    }

    public Voucher member(Member member) {
        this.setMember(member);
        return this;
    }

    public Invoice getInvoice() {
        return this.invoice;
    }

    public void setInvoice(Invoice invoice) {
        this.invoice = invoice;
    }

    public Voucher invoice(Invoice invoice) {
        this.setInvoice(invoice);
        return this;
    }

    public UserAccount getCancelledBy() {
        return this.cancelledBy;
    }

    public void setCancelledBy(UserAccount userAccount) {
        this.cancelledBy = userAccount;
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
