package vn.edu.uit.loyalty.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.io.Serial;
import java.io.Serializable;
import java.time.Instant;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;

/**
 * A Member.
 */
@Entity
@Table(name = "member")
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
@SuppressWarnings("common-java:DuplicatedBlocks")
public class Member implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "sequenceGenerator")
    @SequenceGenerator(name = "sequenceGenerator")
    @Column(name = "id")
    private Long id;

    @NotNull
    @Column(name = "qr_code", nullable = false, unique = true)
    private String qrCode;

    @Column(name = "tier_changed_at")
    private Instant tierChangedAt;

    @NotNull
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @JsonIgnoreProperties(value = { "store", "member" }, allowSetters = true)
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @NotNull
    @JoinColumn(unique = true)
    private UserAccount user;

    @ManyToOne(optional = false)
    @NotNull
    private MembershipTier tier;

    @JsonIgnoreProperties(value = { "member" }, allowSetters = true)
    @OneToOne(fetch = FetchType.LAZY, mappedBy = "member")
    private Wallet wallet;

    // jhipster-needle-entity-add-field - JHipster will add fields here

    public Long getId() {
        return this.id;
    }

    public Member id(Long id) {
        this.setId(id);
        return this;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getQrCode() {
        return this.qrCode;
    }

    public Member qrCode(String qrCode) {
        this.setQrCode(qrCode);
        return this;
    }

    public void setQrCode(String qrCode) {
        this.qrCode = qrCode;
    }

    public Instant getTierChangedAt() {
        return this.tierChangedAt;
    }

    public Member tierChangedAt(Instant tierChangedAt) {
        this.setTierChangedAt(tierChangedAt);
        return this;
    }

    public void setTierChangedAt(Instant tierChangedAt) {
        this.tierChangedAt = tierChangedAt;
    }

    public Instant getCreatedAt() {
        return this.createdAt;
    }

    public Member createdAt(Instant createdAt) {
        this.setCreatedAt(createdAt);
        return this;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public UserAccount getUser() {
        return this.user;
    }

    public void setUser(UserAccount userAccount) {
        this.user = userAccount;
    }

    public Member user(UserAccount userAccount) {
        this.setUser(userAccount);
        return this;
    }

    public MembershipTier getTier() {
        return this.tier;
    }

    public void setTier(MembershipTier membershipTier) {
        this.tier = membershipTier;
    }

    public Member tier(MembershipTier membershipTier) {
        this.setTier(membershipTier);
        return this;
    }

    public Wallet getWallet() {
        return this.wallet;
    }

    public void setWallet(Wallet wallet) {
        if (this.wallet != null) {
            this.wallet.setMember(null);
        }
        if (wallet != null) {
            wallet.setMember(this);
        }
        this.wallet = wallet;
    }

    public Member wallet(Wallet wallet) {
        this.setWallet(wallet);
        return this;
    }

    // jhipster-needle-entity-add-getters-setters - JHipster will add getters and setters here

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Member)) {
            return false;
        }
        return getId() != null && getId().equals(((Member) o).getId());
    }

    @Override
    public int hashCode() {
        // see https://vladmihalcea.com/how-to-implement-equals-and-hashcode-using-the-jpa-entity-identifier/
        return getClass().hashCode();
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "Member{" +
            "id=" + getId() +
            ", qrCode='" + getQrCode() + "'" +
            ", tierChangedAt='" + getTierChangedAt() + "'" +
            ", createdAt='" + getCreatedAt() + "'" +
            "}";
    }
}
